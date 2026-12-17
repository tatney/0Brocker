-- Area rollout is opt-in. No geographic area is seeded or activated by this migration.
create table public.launch_settings (
 id boolean primary key default true check(id),
 enabled boolean not null default false,
 scenes_enabled boolean not null default false
);
insert into public.launch_settings(id) values(true);
create table public.launch_areas (
 id uuid primary key default gen_random_uuid(),
 name text not null check(length(trim(name)) between 2 and 100),
 status text not null default 'DRAFT' check(status in('DRAFT','PREPARING','PILOT','LIVE','PAUSED')),
 boundary jsonb not null,
 capabilities jsonb not null default '{}',
 revision integer not null default 1,
 updated_at timestamptz not null default now()
);
create unique index launch_area_name on launch_areas(lower(trim(name)));
create table public.launch_interest (
 user_id uuid not null references auth.users(id) on delete cascade,
 interest_key text not null,
 area_id uuid references launch_areas(id),
 label text not null check(length(trim(label)) between 2 and 100),
 capability text not null,
 subscribed boolean not null default true,
 created_at timestamptz not null default now(),
 primary key(user_id,interest_key,capability)
);
create table public.launch_scene_releases (
 id uuid primary key default gen_random_uuid(),
 area_id uuid not null references launch_areas(id),
 name text not null check(length(trim(name)) between 2 and 100),
 boundary jsonb not null,
 stage text not null default 'INTERNAL' check(stage in('INTERNAL','PILOT','PUBLIC')),
 reviewed boolean not null default false
);
create table public.launch_testers (
 area_id uuid not null references launch_areas(id),
 user_id uuid not null references auth.users(id) on delete cascade,
 expires_at timestamptz not null,
 primary key(area_id,user_id)
);
create table public.launch_audit (
 id bigint generated always as identity primary key,
 actor_id uuid references auth.users(id),
 action text not null, record_id text not null, created_at timestamptz not null default now()
);
-- Private tables are exposed only through bounded RPCs.
alter table launch_settings enable row level security;
alter table launch_areas enable row level security;
alter table launch_interest enable row level security;
alter table launch_scene_releases enable row level security;
alter table launch_testers enable row level security;
alter table launch_audit enable row level security;
revoke all on launch_settings,launch_areas,launch_interest,launch_scene_releases,launch_testers,launch_audit from public,anon,authenticated;

create function public.launch_valid_capability(p text) returns boolean language sql immutable as $$
 select p in('PROPERTIES','CLEANING','PLUMBING','ELECTRICAL','PAINTING','REPAIRS','MOVING','CARPENTRY','AC_REPAIR','PEST_CONTROL','GARDENING','INTERIOR_DESIGN','BEAUTY','AUTOMOTIVE','APPLIANCE','CHEF','WELDING');
$$;
-- Local polygons use [longitude,latitude] vertices, without a repeated closing vertex.
-- Reject crossed edges, repeated vertices, degenerate shapes and antimeridian spans.
create function public.launch_validate_boundary(p jsonb) returns boolean language plpgsql immutable as $$
declare n int; i int; j int; a point; b point; c point; d point; pts point[]; area double precision:=0; minx double precision:=180; maxx double precision:=-180;
begin
 if jsonb_typeof(p)<>'array' then return false; end if;
 n:=jsonb_array_length(p); if n<3 or n>200 then return false; end if;
 for i in 0..n-1 loop
  if jsonb_typeof(p->i)<>'array' or jsonb_array_length(p->i)<>2 or jsonb_typeof(p->i->0)<>'number' or jsonb_typeof(p->i->1)<>'number' then return false; end if;
  a:=point((p->i->>0)::double precision,(p->i->>1)::double precision);
  if not (a[0] between -180 and 180 and a[1] between -85 and 85) then return false; end if;
  minx:=least(minx,a[0]);maxx:=greatest(maxx,a[0]);pts:=array_append(pts,a);
 end loop;
 if maxx-minx>=180 then return false; end if;
 for i in 1..n loop
  a:=pts[i];b:=pts[i%n+1];
  if a ~= b then return false; end if;
  area:=area+a[0]*b[1]-b[0]*a[1];
  for j in i+1..n loop
   if pts[i] ~= pts[j] then return false; end if;
   if j=i+1 or (i=1 and j=n) then continue; end if;
   c:=pts[j];d:=pts[j%n+1];
   if lseg(a,b) ?# lseg(c,d) then return false; end if;
  end loop;
 end loop;
 return abs(area)>1e-10;
exception when others then return false;
end $$;
alter table launch_areas add constraint launch_area_boundary_valid check(launch_validate_boundary(boundary));
alter table launch_scene_releases add constraint launch_scene_boundary_valid check(launch_validate_boundary(boundary));

create function public.launch_contains(p jsonb,p_lat double precision,p_lng double precision) returns boolean language plpgsql immutable as $$
declare i int; j int; n int; x double precision; y double precision; xj double precision; yj double precision; inside boolean:=false;
begin
 if p_lat is null or p_lng is null or not(p_lat between -85 and 85 and p_lng between -180 and 180) then return false; end if;
 n:=jsonb_array_length(p); j:=n-1;
 for i in 0..n-1 loop
  x:=(p->i->>0)::double precision;y:=(p->i->>1)::double precision;
  xj:=(p->j->>0)::double precision;yj:=(p->j->>1)::double precision;
  if abs((p_lng-x)*(yj-y)-(p_lat-y)*(xj-x))<1e-10 and p_lng between least(x,xj) and greatest(x,xj) and p_lat between least(y,yj) and greatest(y,yj) then return true; end if;
  if (y>p_lat)<>(yj>p_lat) then
   if p_lng<(xj-x)*(p_lat-y)/(yj-y)+x then inside:=not inside; end if;
  end if;
  j:=i;
 end loop;
 return inside;
end $$;
create function public.launch_area_status(a public.launch_areas,p_capability text) returns text language sql stable as $$
 select case when a.status in('DRAFT','PREPARING','PAUSED') then a.status
 when a.capabilities->>p_capability='LIVE' and a.status='PILOT' then 'PILOT'
 else coalesce(a.capabilities->>p_capability,'UNAVAILABLE') end;
$$;
create function public.launch_available(p_lat double precision,p_lng double precision,p_capability text) returns boolean
language sql stable security definer set search_path=public,pg_temp as $$
 select not (select enabled from launch_settings where id) or exists(
 select 1 from launch_areas a where launch_area_status(a,p_capability) in('PILOT','LIVE') and launch_contains(a.boundary,p_lat,p_lng));
$$;
create function public.launch_coverage(p_lat double precision default null,p_lng double precision default null,p_capability text default 'PROPERTIES')
returns jsonb language plpgsql stable security definer set search_path=public,pg_temp as $$
declare areas jsonb; settings launch_settings;
begin
 if not launch_valid_capability(p_capability) then raise exception 'Choose a supported service'; end if;
 select * into settings from launch_settings where id;
 select coalesce(jsonb_agg(jsonb_build_object('id',a.id,'name',a.name,'status',launch_area_status(a,p_capability),
 'boundary',a.boundary,'capabilities',a.capabilities,'contains',launch_contains(a.boundary,p_lat,p_lng),
 'subscribed',exists(select 1 from launch_interest i where i.user_id=auth.uid() and i.area_id=a.id and i.capability=p_capability and i.subscribed))
 order by a.name),'[]') into areas from launch_areas a where a.status<>'DRAFT';
 return jsonb_build_object('enabled',settings.enabled,'areas',areas,'allowed',launch_available(p_lat,p_lng,p_capability));
end $$;
create function public.launch_subscribe(p_area uuid,p_label text,p_capability text,p_subscribed boolean) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
declare label text; key text;
begin
 if auth.uid() is null then raise exception 'Sign in to save your area notification preference'; end if;
 if p_subscribed is null or not launch_valid_capability(p_capability) then raise exception 'Choose a supported service'; end if;
 if p_area is not null then select name into label from launch_areas where id=p_area and status<>'DRAFT';
 else label:=trim(regexp_replace(p_label,'\s+',' ','g')); end if;
 if label is null or length(label) not between 2 and 100 then raise exception 'Enter your town or neighbourhood'; end if;
 key:=case when p_area is null then 'label:'||lower(label) else 'area:'||p_area::text end;
 insert into launch_interest(user_id,interest_key,area_id,label,capability,subscribed) values(auth.uid(),key,p_area,label,p_capability,p_subscribed)
 on conflict(user_id,interest_key,capability) do update set subscribed=excluded.subscribed;
 -- Cancellation also covers requests subsequently linked by an administrator.
 if not p_subscribed and p_area is not null then update launch_interest set subscribed=false where user_id=auth.uid() and area_id=p_area and capability=p_capability; end if;
end $$;
create function public.launch_notify_ready() returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not (select enabled from launch_settings where id) then return; end if;
 insert into marketplace_notifications(user_id,kind,message,source_id)
 select distinct i.user_id,'AREA_LAUNCH',replace(initcap(lower(i.capability)),'_',' ')||' is now available in '||a.name||'. Open Hive to explore.',
 a.id::text||':'||i.capability from launch_interest i join launch_areas a on a.id=i.area_id
 where i.subscribed and launch_area_status(a,i.capability)='LIVE'
 on conflict(user_id,kind,source_id) do nothing;
end $$;

create function public.admin_launch_overview() returns jsonb language plpgsql stable security definer set search_path=public,pg_temp as $$
begin
 if not is_admin() then raise exception 'Administrator required'; end if;
 return jsonb_build_object('settings',(select to_jsonb(s) from launch_settings s where id),
 'areas',coalesce((select jsonb_agg(to_jsonb(a) order by a.name) from launch_areas a),'[]'),
 'interests',coalesce((select jsonb_agg(to_jsonb(i)) from (select area_id,label,capability,count(*) subscribers from launch_interest where subscribed group by area_id,label,capability order by count(*) desc limit 500) i),'[]'),
 'scenes',coalesce((select jsonb_agg(to_jsonb(s)) from launch_scene_releases s),'[]'),
 'testers',coalesce((select jsonb_agg(to_jsonb(t)) from launch_testers t),'[]'));
end $$;
create function public.admin_save_launch_area(p_id uuid,p_name text,p_status text,p_boundary jsonb,p_capabilities jsonb,p_revision int default null) returns uuid
language plpgsql security definer set search_path=public,pg_temp as $$
declare k text; v text; result uuid;
begin
 if not is_admin() then raise exception 'Administrator required'; end if;
 if jsonb_typeof(p_capabilities)<>'object' then raise exception 'Invalid services'; end if;
 for k,v in select * from jsonb_each_text(p_capabilities) loop
  if not launch_valid_capability(k) or v is null or v not in('PREPARING','PILOT','LIVE','PAUSED') then raise exception 'Invalid service status'; end if;
 end loop;
 if p_status in('PILOT','LIVE') and not exists(select 1 from jsonb_each_text(p_capabilities) where value in('PILOT','LIVE')) then raise exception 'Enable at least one service before launching'; end if;
 if p_id is null then
  insert into launch_areas(name,status,boundary,capabilities) values(trim(p_name),p_status,p_boundary,p_capabilities) returning id into result;
 else
  update launch_areas set name=trim(p_name),status=p_status,boundary=p_boundary,capabilities=p_capabilities,revision=revision+1,updated_at=now()
  where id=p_id and revision=p_revision returning id into result;
  if result is null then raise exception 'Area changed. Refresh before saving'; end if;
 end if;
 insert into launch_audit(actor_id,action,record_id) values(auth.uid(),'SAVE_AREA',result::text);
 perform launch_notify_ready(); return result;
end $$;
create function public.admin_launch_settings(p_enabled boolean,p_scenes_enabled boolean) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not is_admin() then raise exception 'Administrator required'; end if;
 if p_enabled and not exists(select 1 from launch_areas where status in('PILOT','LIVE')) then raise exception 'Prepare at least one pilot or live area first'; end if;
 update launch_settings set enabled=p_enabled,scenes_enabled=p_scenes_enabled where id;
 insert into launch_audit(actor_id,action,record_id) values(auth.uid(),'SETTINGS',p_enabled::text||':'||p_scenes_enabled::text);
 perform launch_notify_ready();
end $$;
create function public.admin_link_launch_interest(p_label text,p_area uuid) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not is_admin() then raise exception 'Administrator required'; end if;
 if not exists(select 1 from launch_areas where id=p_area and status<>'DRAFT') then raise exception 'Select a published area'; end if;
 update launch_interest set area_id=p_area where area_id is null and label=p_label;
 perform launch_notify_ready();
end $$;

-- Booking enforcement runs on every insert path, including old clients and direct REST.
create function public.enforce_launch_destination() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if tg_op='UPDATE' and new.lat is not distinct from old.lat and new.lng is not distinct from old.lng and new.service_type is not distinct from old.service_type then return new; end if;
 if not launch_available(new.lat,new.lng,new.service_type) then raise exception 'Hive has not launched this service at your destination yet. Check coverage or request an area notification.'; end if;
 return new;
end $$;
create trigger launch_booking_destination before insert or update of lat,lng,service_type on marketplace_bookings for each row execute function enforce_launch_destination();

-- Scene storage stays private. Exact captured extents are separate from service boundaries.
insert into storage.buckets(id,name,public) values('neighbourhood-scenes','neighbourhood-scenes',false);
create function public.launch_scene_access(p_id uuid) returns boolean language sql stable security definer set search_path=public,pg_temp as $$
 select (select scenes_enabled from launch_settings where id) and exists(
 select 1 from launch_scene_releases s where s.id=p_id and
 (is_admin() or (s.stage='INTERNAL' and exists(select 1 from launch_testers t where t.area_id=s.area_id and t.user_id=auth.uid() and t.expires_at>now()))
 or (s.reviewed and s.stage='PILOT' and exists(select 1 from launch_testers t where t.area_id=s.area_id and t.user_id=auth.uid() and t.expires_at>now()))
 or (s.reviewed and s.stage='PUBLIC')));
$$;
create function public.launch_scene_object_access(p_name text) returns boolean language plpgsql stable security definer set search_path=public,pg_temp as $$
begin return launch_scene_access(split_part(p_name,'/',1)::uuid); exception when invalid_text_representation then return false; end $$;
create policy launch_scene_read on storage.objects for select to anon,authenticated using(bucket_id='neighbourhood-scenes' and launch_scene_object_access(name));
create function public.launch_scene_upload_allowed(p_name text) returns boolean language sql stable security definer set search_path=public,pg_temp as $$
 select is_admin() and exists(select 1 from launch_scene_releases s where s.id::text=split_part(p_name,'/',1) and s.stage='INTERNAL');
$$;
create policy launch_scene_admin_upload on storage.objects for insert to authenticated with check(bucket_id='neighbourhood-scenes' and launch_scene_upload_allowed(name));
create function public.admin_save_launch_scene(p_id uuid,p_area uuid,p_name text,p_boundary jsonb,p_stage text,p_reviewed boolean) returns uuid
language plpgsql security definer set search_path=public,pg_temp as $$
declare result uuid;
begin
 if not is_admin() then raise exception 'Administrator required'; end if;
 if p_stage<>'INTERNAL' and (not p_reviewed or not exists(select 1 from storage.objects where bucket_id='neighbourhood-scenes' and name=p_id::text||'/tileset.json')) then raise exception 'Upload the tileset and complete review before releasing'; end if;
 if p_id is null then insert into launch_scene_releases(area_id,name,boundary,stage,reviewed) values(p_area,trim(p_name),p_boundary,p_stage,p_reviewed) returning id into result;
 else update launch_scene_releases set area_id=p_area,name=trim(p_name),boundary=p_boundary,stage=p_stage,reviewed=p_reviewed where id=p_id returning id into result; end if;
 if result is null then raise exception 'Scene not found'; end if;
 insert into launch_audit(actor_id,action,record_id) values(auth.uid(),'SAVE_SCENE',result::text);
 return result;
end $$;
create function public.admin_launch_tester(p_area uuid,p_user uuid,p_expires timestamptz) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not is_admin() then raise exception 'Administrator required'; end if;
 if p_expires is null then delete from launch_testers where area_id=p_area and user_id=p_user;
 else
 if p_expires<=now() or p_expires>now()+interval '90 days' then raise exception 'Tester access must expire within 90 days'; end if;
 insert into launch_testers values(p_area,p_user,p_expires) on conflict(area_id,user_id) do update set expires_at=excluded.expires_at;
 end if;
 insert into launch_audit(actor_id,action,record_id) values(auth.uid(),'TESTER',p_user::text);
end $$;
create function public.launch_scenes(p_area uuid) returns jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select coalesce(jsonb_agg(jsonb_build_object('id',s.id,'name',s.name,'boundary',s.boundary,'stage',s.stage,'manifest',s.id::text||'/tileset.json')),'[]')
 from launch_scene_releases s where s.area_id=p_area and launch_scene_access(s.id);
$$;

-- Explicit grants avoid the default PUBLIC execute privilege.
do $$ declare r record; begin
 for r in select p.oid::regprocedure signature from pg_proc p join pg_namespace n on n.oid=p.pronamespace
 where n.nspname='public' and (p.proname like 'launch_%' or p.proname like 'admin_launch_%' or p.proname in('admin_save_launch_area','admin_save_launch_scene','admin_link_launch_interest','enforce_launch_destination')) loop
 execute format('revoke all on function %s from public,anon,authenticated',r.signature);
 end loop;
end $$;
grant execute on function launch_coverage(double precision,double precision,text),launch_scenes(uuid),launch_scene_object_access(text) to anon,authenticated;
grant execute on function launch_scene_upload_allowed(text) to authenticated;
grant execute on function launch_subscribe(uuid,text,text,boolean),admin_launch_overview(),admin_save_launch_area(uuid,text,text,jsonb,jsonb,int),admin_launch_settings(boolean,boolean),admin_link_launch_interest(text,uuid),admin_save_launch_scene(uuid,uuid,text,jsonb,text,boolean),admin_launch_tester(uuid,uuid,timestamptz) to authenticated;


-- Read precise opt-in coordinates only inside the server; public pins remain rounded.
create function public.launch_property_in_area(p_application uuid,p_area uuid) returns boolean
language plpgsql stable security definer set search_path=public,pg_temp as $$
declare d jsonb; a launch_areas; x double precision; y double precision;
begin
 select draft into d from verification_applications where id=p_application;
 select * into a from launch_areas where id=p_area;
 x:=(d->>'map_latitude')::double precision;y:=(d->>'map_longitude')::double precision;
 return coalesce(launch_area_status(a,'PROPERTIES') in('PILOT','LIVE') and launch_contains(a.boundary,x,y),false);
exception when invalid_text_representation or numeric_value_out_of_range then return false;
end $$;
create function public.launch_property_visible(p_application uuid) returns boolean
language sql stable security definer set search_path=public,pg_temp as $$
 select not(select enabled from launch_settings where id) or exists(select 1 from launch_areas a where launch_property_in_area(p_application,a.id));
$$;
create function public.launch_provider_visible(p_category text,p_lat double precision,p_lng double precision) returns boolean
language sql stable security definer set search_path=public,pg_temp as $$
 select not(select enabled from launch_settings where id) or
 case when p_lat is not null and p_lng is not null then launch_available(p_lat,p_lng,p_category)
 else exists(select 1 from launch_areas a where launch_area_status(a,p_category) in('PILOT','LIVE')) end;
$$;
create or replace function public.provider_catalog(p_lat double precision default null,p_lng double precision default null) returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select (to_jsonb(p)-'lat'-'lng') || jsonb_build_object('lat',round(p.lat::numeric,2),'lng',round(p.lng::numeric,2),'match_lat',p_lat,'match_lng',p_lng,'distance_km',case when p_lat is not null and p_lng is not null then verification_distance_km(p_lat,p_lng,p.lat,p.lng) end,'arrival_minutes',case when p_lat is not null and p_lng is not null then greatest(5,ceil(verification_distance_km(p_lat,p_lng,p.lat,p.lng)*2)::integer) end,'technician_identity',a.applicant_id,'qualification_valid_until',extract(epoch from least(now()+interval '30 seconds',a.expires_on::timestamptz,(select min(e.expires_at) from verification_evidence e where e.application_id=a.id and e.verified))), 'jobs_completed',(select count(*) from marketplace_bookings b join booking_workflow w on w.booking_id=b.id where b.provider_id=p.id and w.completion_confirmed_at is not null), 'rating',coalesce(r.score,0),'reviews_count',r.n)
 from service_providers p join verification_applications a on a.id=p.verification_application_id
 cross join lateral(select avg(v.overall) score,count(*) n from reviews v join booking_workflow w on w.booking_id=v.booking_id join marketplace_bookings b on b.id=v.booking_id where v.provider_id=p.id and v.is_verified_booking and w.completion_confirmed_at is not null and b.service_type=p.category) r
 where public.launch_provider_visible(p.category,p_lat,p_lng) and p.status='AVAILABLE' and verification_active(a.id,'provider',p.id,p.category) and provider_fee_eligible(p.id) and (p_lat is null or p_lng is null or verification_distance_km(p_lat,p_lng,p.lat,p.lng)<=p.coverage_radius_km)
 order by case when p_lat is not null and p_lng is not null then verification_distance_km(p_lat,p_lng,p.lat,p.lng) else 0 end,p.id;
$$;
create or replace function public.property_catalog() returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select to_jsonb(p)||jsonb_build_object('owner_id',coalesce(u.id,0),'owner_name',coalesce(u.full_name,''),'ownership_valid_until',extract(epoch from least(now()+interval '30 seconds',(select min(e.expires_at) from verification_evidence e where e.application_id=a.id and e.verified))))
 from properties p join verification_applications a on a.id=p.verification_application_id left join users u on u.auth_user_id=a.applicant_id
 where public.launch_property_visible(p.verification_application_id) and verification_active(a.id,'property',p.id);
$$;


-- Area browsing is independent from the device's physical position.
create function public.launch_area_properties(p_area uuid) returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select row from browse_properties() row join properties p on p.id=(row->>'id')::bigint
 where launch_property_in_area(p.verification_application_id,p_area);
$$;
create function public.launch_area_providers(p_area uuid) returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select row from (select row from browse_providers() row where auth.uid() is null union all select row from provider_catalog() row where auth.uid() is not null) catalogue
 join service_providers p on p.id=(row->>'id')::bigint join launch_areas a on a.id=p_area
 where launch_area_status(a,p.category) in('PILOT','LIVE') and (
 launch_contains(a.boundary,p.lat,p.lng) or exists(select 1 from jsonb_array_elements(a.boundary) vertex
 where verification_distance_km(p.lat,p.lng,(vertex->>1)::double precision,(vertex->>0)::double precision)<=p.coverage_radius_km));
$$;
revoke all on function launch_property_in_area(uuid,uuid),launch_property_visible(uuid),launch_provider_visible(text,double precision,double precision),launch_area_properties(uuid),launch_area_providers(uuid) from public,anon,authenticated;
grant execute on function launch_area_properties(uuid),launch_area_providers(uuid) to anon,authenticated;
-- Keep direct REST reads consistent with discovery; owner-management RPCs remain available.
create policy launch_property_read on properties as restrictive for select to anon,authenticated
using(is_admin() or launch_property_visible(verification_application_id));
create policy launch_provider_read on service_providers as restrictive for select to anon,authenticated
using(is_admin() or launch_provider_visible(category,null,null));
grant execute on function launch_property_visible(uuid),launch_provider_visible(text,double precision,double precision) to anon,authenticated;
