create table public.arrival_routes (
 id uuid primary key,
 owner_id uuid not null references auth.users(id),
 payload jsonb not null,
 updated_at timestamptz not null default now()
);
create table public.arrival_invitations (
 id uuid primary key default gen_random_uuid(),
 route_id uuid not null references public.arrival_routes(id) on delete cascade,
 owner_id uuid not null references auth.users(id),
 token_hash text not null unique,
 expires_at timestamptz not null,
 revoked boolean not null default false,
 created_at timestamptz not null default now()
);
alter table public.arrival_routes enable row level security;
alter table public.arrival_invitations enable row level security;
revoke all on public.arrival_routes,public.arrival_invitations from public,anon,authenticated;
grant select on public.arrival_routes,public.arrival_invitations to authenticated;
create policy arrival_routes_own on public.arrival_routes for select to authenticated using(owner_id=auth.uid());
create policy arrival_invitations_own on public.arrival_invitations for select to authenticated using(owner_id=auth.uid());
create index arrival_routes_owner on public.arrival_routes(owner_id);

create function public.validate_arrival_route(p_id uuid,p_payload jsonb) returns void language plpgsql set search_path=public,pg_temp as $$
declare item jsonb; n integer;
begin
 if p_id is null or jsonb_typeof(p_payload) is distinct from 'object' or octet_length(p_payload::text)>30000 or p_payload->>'id' is distinct from p_id::text then raise exception 'Invalid destination'; end if;
 if length(trim(coalesce(p_payload->>'title',''))) not between 1 and 80 or length(coalesce(p_payload->>'instructions',''))>2000 or coalesce(p_payload->>'markerVersion','1')<>'1' then raise exception 'Invalid route details'; end if;
 if jsonb_typeof(p_payload->'waypoints') is distinct from 'array' or jsonb_typeof(p_payload->'indoor') is distinct from 'array' then raise exception 'Route points must be arrays'; end if;
 n:=jsonb_array_length(p_payload->'waypoints')+jsonb_array_length(p_payload->'indoor');
 if n=0 or jsonb_array_length(p_payload->'waypoints')>40 or jsonb_array_length(p_payload->'indoor')>40 then raise exception 'Add up to forty points per route section'; end if;
 for item in select value from jsonb_array_elements(p_payload->'waypoints') loop
  if length(trim(coalesce(item->>'label',''))) not between 1 and 100 or jsonb_typeof(item->'latitude') is distinct from 'number' or jsonb_typeof(item->'longitude') is distinct from 'number' then raise exception 'Invalid outdoor waypoint'; end if;
  if not ((item->>'latitude')::numeric between -90 and 90 and (item->>'longitude')::numeric between -180 and 180) then raise exception 'Invalid outdoor coordinates'; end if;
 end loop;
 for item in select value from jsonb_array_elements(p_payload->'indoor') loop
  if length(trim(coalesce(item->>'label',''))) not between 1 and 100 or jsonb_typeof(item->'x') is distinct from 'number' or jsonb_typeof(item->'y') is distinct from 'number' or jsonb_typeof(item->'z') is distinct from 'number' then raise exception 'Invalid indoor waypoint'; end if;
  if not (power((item->>'x')::numeric,2)+power((item->>'y')::numeric,2)+power((item->>'z')::numeric,2)<=10000) then raise exception 'Indoor route is too far from the starting marker'; end if;
 end loop;
end $$;
revoke all on function public.validate_arrival_route(uuid,jsonb) from public,anon,authenticated;

create function public.save_arrival_route(p_id uuid,p_payload jsonb) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null then raise exception 'Sign in required'; end if;
 perform validate_arrival_route(p_id,p_payload);
 if exists(select 1 from arrival_routes where id=p_id and owner_id<>auth.uid()) then raise exception 'Destination access denied'; end if;
 if not exists(select 1 from arrival_routes where id=p_id) and (select count(*) from arrival_routes where owner_id=auth.uid())>=50 then raise exception 'Destination limit reached'; end if;
 insert into arrival_routes(id,owner_id,payload) values(p_id,auth.uid(),p_payload)
 on conflict(id) do update set payload=excluded.payload,updated_at=now() where arrival_routes.owner_id=auth.uid();
 if not found then raise exception 'Destination access denied'; end if;
end $$;
create function public.my_arrival_routes() returns setof public.arrival_routes language sql stable security definer set search_path=public,pg_temp as $$
 select * from arrival_routes where owner_id=auth.uid() order by updated_at desc;
$$;
create function public.create_arrival_invitation(p_route uuid,p_hours integer) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare v_code text; v_expiry timestamptz;
begin
 if auth.uid() is null or not exists(select 1 from arrival_routes where id=p_route and owner_id=auth.uid()) then raise exception 'Destination access denied'; end if;
 if p_hours is null or p_hours not in (1,24,168) then raise exception 'Choose an expiry of 1 hour, 24 hours or 7 days'; end if;
 if (select count(*) from arrival_invitations where owner_id=auth.uid() and created_at>now()-interval '1 day')>=100 then raise exception 'Daily invitation limit reached'; end if;
 v_code:=replace(gen_random_uuid()::text||gen_random_uuid()::text,'-','');v_expiry:=now()+make_interval(hours=>p_hours);
 insert into arrival_invitations(route_id,owner_id,token_hash,expires_at) values(p_route,auth.uid(),encode(sha256(convert_to(v_code,'UTF8')),'hex'),v_expiry);
 return jsonb_build_object('code',v_code,'expires_at',floor(extract(epoch from v_expiry)));
end $$;
create function public.open_arrival_invitation(p_code text) returns jsonb language plpgsql stable security definer set search_path=public,pg_temp as $$
declare result jsonb;
begin
 if p_code is null or p_code !~ '^[a-f0-9]{64}$' then return null; end if;
 select r.payload into result from arrival_invitations i join arrival_routes r on r.id=i.route_id
 where i.token_hash=encode(sha256(convert_to(p_code,'UTF8')),'hex') and not i.revoked and i.expires_at>now();
 return result;
end $$;
create function public.revoke_arrival_invitations(p_route uuid) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or not exists(select 1 from arrival_routes where id=p_route and owner_id=auth.uid()) then raise exception 'Destination access denied'; end if;
 update arrival_invitations set revoked=true where route_id=p_route and owner_id=auth.uid();
end $$;
create function public.delete_arrival_route(p_route uuid) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 delete from arrival_routes where id=p_route and owner_id=auth.uid();if not found then raise exception 'Destination access denied'; end if;
end $$;
revoke all on function public.save_arrival_route(uuid,jsonb),public.my_arrival_routes(),public.create_arrival_invitation(uuid,integer),public.open_arrival_invitation(text),public.revoke_arrival_invitations(uuid),public.delete_arrival_route(uuid) from public,anon,authenticated;
grant execute on function public.save_arrival_route(uuid,jsonb),public.my_arrival_routes(),public.create_arrival_invitation(uuid,integer),public.revoke_arrival_invitations(uuid),public.delete_arrival_route(uuid) to authenticated;
grant execute on function public.open_arrival_invitation(text) to anon,authenticated;
