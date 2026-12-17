-- Privacy choices and rights requests. This does not certify legal compliance or erase records automatically.
create table public.privacy_preferences (
 user_id uuid primary key references auth.users(id) on delete cascade,
 document_ai_consent boolean not null default false,
 marketing_consent boolean not null default false,
 notice_version text not null default '2026-12-03-draft',
 updated_at timestamptz not null default now()
);
create table public.privacy_consent_events (
 id bigint generated always as identity primary key,
 user_id uuid not null references auth.users(id) on delete cascade,
 purpose text not null check(purpose in('DOCUMENT_AI','MARKETING')),
 granted boolean not null,
 notice_version text not null,
 created_at timestamptz not null default now()
);
create table public.data_subject_requests (
 id uuid primary key default gen_random_uuid(),
 user_id uuid not null references auth.users(id),
 kind text not null check(kind in('ACCESS','PORTABILITY','ERASURE','RECTIFICATION','RESTRICTION','OBJECTION')),
 detail text not null default '' check(length(detail)<=1000),
 status text not null default 'RECEIVED' check(status in('RECEIVED','IN_REVIEW','NEEDS_INFORMATION','COMPLETED','REJECTED')),
 response text not null default '' check(length(response)<=3000),
 created_at timestamptz not null default now(),
 due_at timestamptz not null default now()+interval '1 month',
 updated_at timestamptz not null default now()
);
alter table public.privacy_preferences enable row level security;
alter table public.privacy_consent_events enable row level security;
alter table public.data_subject_requests enable row level security;
revoke all on public.privacy_preferences,public.privacy_consent_events,public.data_subject_requests from anon,authenticated;
grant select on public.privacy_preferences,public.privacy_consent_events,public.data_subject_requests to authenticated;
create policy privacy_preferences_own on public.privacy_preferences for select to authenticated using(user_id=auth.uid());
create policy privacy_events_own on public.privacy_consent_events for select to authenticated using(user_id=auth.uid());
create policy privacy_requests_own_or_reviewer on public.data_subject_requests for select to authenticated using(user_id=auth.uid() or public.is_admin());

create function public.set_privacy_choice(p_purpose text,p_granted boolean,p_notice_version text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
declare previous boolean;
begin
 if auth.uid() is null then raise exception 'Sign in required';end if;
 if p_purpose is null or p_purpose not in('DOCUMENT_AI','MARKETING') or p_granted is null or p_notice_version is distinct from '2026-12-03-draft' then raise exception 'Valid purpose and current notice required';end if;
 -- A draft notice cannot establish valid opt-in consent. Withdrawals remain available.
 if p_granted then raise exception 'Optional processing is unavailable until the operator publishes a complete privacy notice';end if;
 insert into privacy_preferences(user_id) values(auth.uid()) on conflict do nothing;
 select case when p_purpose='DOCUMENT_AI' then document_ai_consent else marketing_consent end into previous from privacy_preferences where user_id=auth.uid() for update;
 update privacy_preferences set document_ai_consent=case when p_purpose='DOCUMENT_AI' then p_granted else document_ai_consent end,
 marketing_consent=case when p_purpose='MARKETING' then p_granted else marketing_consent end,notice_version=p_notice_version,updated_at=now() where user_id=auth.uid();
 insert into privacy_consent_events(user_id,purpose,granted,notice_version) values(auth.uid(),p_purpose,p_granted,p_notice_version);
end $$;

create function public.submit_privacy_request(p_kind text,p_detail text default '') returns uuid
language plpgsql security definer set search_path=public,pg_temp as $$
declare existing uuid;
begin
 if auth.uid() is null then raise exception 'Sign in required';end if;
 if p_kind not in('ACCESS','PORTABILITY','ERASURE','RECTIFICATION','RESTRICTION','OBJECTION') or p_kind is null or length(coalesce(p_detail,''))>1000 then raise exception 'Valid request required';end if;
 perform pg_advisory_xact_lock(hashtext(auth.uid()::text));
 select id into existing from data_subject_requests where user_id=auth.uid() and kind=p_kind and status in('RECEIVED','IN_REVIEW','NEEDS_INFORMATION') limit 1;
 if existing is not null then return existing;end if;
 if (select count(*) from data_subject_requests where user_id=auth.uid() and created_at>now()-interval '1 day')>=10 then raise exception 'Please wait before making another request';end if;
 insert into data_subject_requests(user_id,kind,detail) values(auth.uid(),p_kind,trim(coalesce(p_detail,''))) returning id into existing;
 return existing;
end $$;

create function public.review_privacy_request(p_id uuid,p_status text,p_response text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not public.is_admin() then raise exception 'Privacy reviewer required';end if;
 if p_status is null or p_status not in('IN_REVIEW','NEEDS_INFORMATION') or length(trim(coalesce(p_response,''))) not between 5 and 3000 then raise exception 'Review status and a response are required';end if;
 -- Completion/rejection requires the separately governed fulfilment process; a queue action cannot pretend to erase an account.
 update data_subject_requests set status=p_status,response=trim(p_response),updated_at=now() where id=p_id and status in('RECEIVED','IN_REVIEW','NEEDS_INFORMATION');
 if not found then raise exception 'Request is unavailable or closed';end if;
end $$;

create function public.verification_ai_consent(p_application uuid) returns boolean
language plpgsql stable security definer set search_path=public,pg_temp as $$
declare applicant uuid;
begin
 select applicant_id into applicant from verification_applications where id=p_application;
 if applicant is null or (applicant<>auth.uid() and not public.is_admin()) then raise exception 'Application access denied';end if;
 return coalesce((select document_ai_consent from privacy_preferences where user_id=applicant),false);
end $$;

create function public.export_my_personal_data() returns jsonb
language plpgsql stable security definer set search_path=public,pg_temp as $$
declare result jsonb; dataset jsonb; item record; n bigint;
begin
 if auth.uid() is null then raise exception 'Sign in required';end if;
 result=jsonb_build_object('generated_at',now(),'notice_version','2026-12-03-draft',
 'scope','Self-service copy of your own records. For a complete access response, submit an ACCESS request. Encrypted messages stay encrypted. Private keys and authentication tokens are excluded.');
 for item in select * from (values
 ('users','auth_user_id'),('privacy_preferences','user_id'),('privacy_consent_events','user_id'),
 ('data_subject_requests','user_id'),('workspace_records','user_id'),('marketplace_preferences','user_id'),
 ('marketplace_bookings','customer_id'),('verification_applications','applicant_id'),('messages','sender_id'),('chat_devices','user_id')
 ) as exports(table_name,owner_column) loop
  if to_regclass('public.'||item.table_name) is null then continue;end if;
  execute format('select count(*) from public.%I where %I=$1',item.table_name,item.owner_column) into n using auth.uid();
  if n>10000 then raise exception 'Large export requires an ACCESS request for secure operator delivery';end if;
  execute format('select coalesce(jsonb_agg(to_jsonb(t)),''[]''::jsonb) from public.%I t where %I=$1',item.table_name,item.owner_column) into dataset using auth.uid();
  result=result||jsonb_build_object(item.table_name,dataset);
 end loop;
 if octet_length(result::text)>5*1024*1024 then raise exception 'Large export requires an ACCESS request for secure operator delivery';end if;
 return result;
end $$;
revoke all on function set_privacy_choice(text,boolean,text),submit_privacy_request(text,text),review_privacy_request(uuid,text,text),verification_ai_consent(uuid),export_my_personal_data() from public,anon,authenticated;
grant execute on function set_privacy_choice(text,boolean,text),submit_privacy_request(text,text),review_privacy_request(uuid,text,text),verification_ai_consent(uuid),export_my_personal_data() to authenticated;
