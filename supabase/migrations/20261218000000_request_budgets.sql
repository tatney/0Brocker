-- Additive hardening. Recovery: forward migration can disable the pre-request hook;
-- retain the private budget tables so deployment does not erase usage history.
create schema if not exists hive_private;
revoke all on schema hive_private from public;
create table hive_private.request_budgets (
 subject text not null, action text not null, started_at timestamptz not null,
 used integer not null check(used>0), primary key(subject,action)
);
create table hive_private.extraction_leases (
 user_id uuid primary key, application_id uuid not null, digest text not null,
 busy_until timestamptz not null, duplicate_until timestamptz not null
);
revoke all on all tables in schema hive_private from public,anon,authenticated;

-- One bounded row per subject/action. The conditional UPSERT serializes reservations.
create function hive_private.reserve_budget(p_subject text,p_action text,p_limit integer,p_seconds integer)
returns boolean language plpgsql security definer set search_path=pg_catalog,hive_private as $$
declare accepted integer; ts timestamptz:=clock_timestamp();
begin
 if p_limit<1 or p_seconds<1 or length(p_subject)>160 or length(p_action)>80 then raise exception 'Invalid budget'; end if;
 insert into request_budgets(subject,action,started_at,used) values(p_subject,p_action,ts,1)
 on conflict(subject,action) do update set
   used=case when request_budgets.started_at<=ts-make_interval(secs=>p_seconds) then 1 else request_budgets.used+1 end,
   started_at=case when request_budgets.started_at<=ts-make_interval(secs=>p_seconds) then ts else request_budgets.started_at end
 where request_budgets.started_at<=ts-make_interval(secs=>p_seconds) or request_budgets.used<p_limit
 returning used into accepted;
 return accepted is not null;
end $$;
create function hive_private.reject_busy(p_seconds integer,p_message text) returns void
language plpgsql set search_path=pg_catalog as $$
begin
 raise sqlstate 'PGRST' using message=json_build_object('code','HIVE_RATE_LIMIT','message',p_message,'details',null,'hint','Retry after the indicated delay')::text,
 detail=json_build_object('status',429,'headers',json_build_object('Retry-After',p_seconds::text))::text;
end $$;

create function hive_private.guard_request() returns void language plpgsql security definer
set search_path=pg_catalog,hive_private as $$
declare subject text:=coalesce(auth.uid()::text,'guest'); slot integer; acquired boolean:=false;
begin
 if current_setting('role',true) not in ('anon','authenticated') then return; end if;
 if current_setting('hive.guarded',true)='yes' then return; end if;
 -- Transaction advisory locks also work for GET/HEAD and read-only RPCs.
 -- Authenticated accounts have independent slots; anonymous traffic shares a bounded pool.
 for slot in 1..case when subject='guest' then 24 else 8 end loop
  if pg_try_advisory_xact_lock(hashtext('hive-request:'||subject),slot) then acquired:=true;exit;end if;
 end loop;
 if not acquired then perform hive_private.reject_busy(2,'Too many concurrent requests. Please retry shortly.'); end if;
 acquired:=false;
 for slot in 1..48 loop
  if pg_try_advisory_xact_lock(hashtext('hive-global-requests'),slot) then acquired:=true;exit;end if;
 end loop;
 if not acquired then perform hive_private.reject_busy(2,'Hive is busy. Please retry shortly.'); end if;
 -- PostgREST runs GET/HEAD and STABLE RPCs read-only. Do not break those requests.
 -- A gateway/WAF remains necessary for IP limits and failed/read-only attempt counting.
 if current_setting('transaction_read_only')='off' and current_setting('request.method',true) in ('POST','PUT','PATCH','DELETE') then
  if not hive_private.reserve_budget(subject,'api-write',case when subject='guest' then 600 else 180 end,60) then
   perform hive_private.reject_busy(60,'Request limit reached. Please wait a minute.');
  end if;
 end if;
 perform set_config('hive.guarded','yes',true);
end $$;
revoke all on function hive_private.reserve_budget(text,text,integer,integer),hive_private.reject_busy(integer,text),hive_private.guard_request() from public,anon,authenticated;
grant usage on schema hive_private to anon,authenticated;
grant execute on function hive_private.guard_request() to anon,authenticated;

-- Only authenticated server code may choose the quota owner or operation.
create function public.reserve_edge_budget(p_user uuid,p_action text) returns jsonb
language plpgsql security definer set search_path=pg_catalog,hive_private as $$
declare cap integer;
begin
 if p_user is null then raise exception 'Account required'; end if;
 cap:=case p_action when 'icon-upload' then 10 when 'identity-submit' then 10 when 'account-delete' then 3 else 0 end;
 if cap=0 then raise exception 'Unknown operation'; end if;
 return jsonb_build_object('allowed',hive_private.reserve_budget(p_user::text,p_action,cap,60),'retry_after',60);
end $$;
revoke all on function public.reserve_edge_budget(uuid,text) from public,anon,authenticated;
grant execute on function public.reserve_edge_budget(uuid,text) to service_role;

-- This separate committed reservation happens BEFORE calling a paid external service.
-- No service-role credential is required by the extraction function.
create function public.reserve_verification_extraction(p_application uuid,p_digest text) returns jsonb
language plpgsql security definer set search_path=pg_catalog,public,hive_private as $$
declare who uuid:=auth.uid(); current_lease hive_private.extraction_leases; ts timestamptz:=clock_timestamp();
begin
 if who is null or not public.verification_ai_consent(p_application) then raise insufficient_privilege using message='Extraction access denied'; end if;
 if p_digest is null or p_digest !~ '^[a-f0-9]{64}$' then raise exception 'Invalid request digest'; end if;
 perform pg_advisory_xact_lock(hashtext('hive-extraction'),hashtext(who::text));
 select * into current_lease from hive_private.extraction_leases where user_id=who;
 if current_lease.busy_until>ts then return jsonb_build_object('allowed',false,'retry_after',ceil(extract(epoch from current_lease.busy_until-ts))::integer); end if;
 if current_lease.application_id=p_application and current_lease.digest=p_digest and current_lease.duplicate_until>ts then
  return jsonb_build_object('allowed',false,'retry_after',ceil(extract(epoch from current_lease.duplicate_until-ts))::integer);
 end if;
 if not hive_private.reserve_budget(who::text,'extraction-minute',3,60) then return jsonb_build_object('allowed',false,'retry_after',60);end if;
 if not hive_private.reserve_budget(who::text,'extraction-day',20,86400) then return jsonb_build_object('allowed',false,'retry_after',86400);end if;
 if not hive_private.reserve_budget('global','extraction-day',200,86400) then return jsonb_build_object('allowed',false,'retry_after',86400);end if;
 insert into hive_private.extraction_leases values(who,p_application,p_digest,ts+interval '90 seconds',ts+interval '5 minutes')
 on conflict(user_id) do update set application_id=excluded.application_id,digest=excluded.digest,busy_until=excluded.busy_until,duplicate_until=excluded.duplicate_until;
 return jsonb_build_object('allowed',true,'retry_after',0);
end $$;
revoke all on function public.reserve_verification_extraction(uuid,text) from public,anon;
grant execute on function public.reserve_verification_extraction(uuid,text) to authenticated;

-- Existing non-Hive hooks must be reviewed rather than silently replaced.
do $$ declare existing text; begin
 select split_part(v,'=',2) into existing from pg_roles r cross join lateral unnest(r.rolconfig) v
 where r.rolname='authenticator' and v like 'pgrst.db_pre_request=%';
 if existing is not null and existing not in ('','hive_private.guard_request') then raise exception 'Review existing API request hook before deployment';end if;
end $$;
alter role authenticator set pgrst.db_pre_request='hive_private.guard_request';
-- Preserve the hosted project's existing short statement budgets.
alter role anon set statement_timeout='3s';
alter role authenticated set statement_timeout='8s';
notify pgrst,'reload config';
notify pgrst,'reload schema';
