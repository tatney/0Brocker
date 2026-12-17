create table public.property_tour_assets (
 id uuid primary key,
 owner_id uuid not null references auth.users(id),
 kind text not null check(kind in ('panorama','model')),
 mime text not null check(mime in ('image/jpeg','image/png','model/gltf-binary')),
 object_path text not null unique,
 uploaded boolean not null default false,
 created_at timestamptz not null default now(),
 check((kind='model' and mime='model/gltf-binary') or (kind='panorama' and mime in ('image/jpeg','image/png')))
);
alter table public.property_tour_assets enable row level security;
revoke all on public.property_tour_assets from public,anon,authenticated;
grant select on public.property_tour_assets to authenticated;
create policy property_tour_assets_owner on public.property_tour_assets for select to authenticated using(owner_id=auth.uid());
alter table public.properties add column tour_media jsonb not null default '[]'::jsonb;

create function public.validate_property_tour_media(p_media jsonb,p_owner uuid) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
declare item jsonb; n integer; model_count integer:=0;
begin
 if jsonb_typeof(p_media) is distinct from 'array' then raise exception 'Tour media must be an array'; end if;
 n:=jsonb_array_length(p_media);
 if n>8 then raise exception 'At most eight room panoramas or one model'; end if;
 if (select count(distinct value->>'id') from jsonb_array_elements(p_media))<>n then raise exception 'Duplicate or missing tour asset'; end if;
 for item in select value from jsonb_array_elements(p_media) loop
  if jsonb_typeof(item) is distinct from 'object' or length(trim(coalesce(item->>'label',''))) not between 1 and 60 or item->>'kind' not in ('panorama','model') then raise exception 'Valid room names and kinds required'; end if;
  if not exists(select 1 from property_tour_assets a where a.id::text=item->>'id' and a.owner_id=p_owner and a.object_path=item->>'path' and a.kind=item->>'kind' and a.uploaded) then raise exception 'Only confirmed uploads owned by the listing owner may be attached'; end if;
  if item->>'kind'='model' then model_count:=model_count+1; end if;
 end loop;
 if model_count>0 and n<>1 then raise exception 'Use either room panoramas or one model'; end if;
end $$;
revoke all on function public.validate_property_tour_media(jsonb,uuid) from public,anon,authenticated;

create function public.prepare_property_tour_asset(p_id uuid,p_kind text,p_mime text) returns text
language plpgsql security definer set search_path=public,pg_temp as $$
declare v_path text;
begin
 if auth.uid() is null then raise exception 'Sign in required'; end if;
 if p_id is null or p_kind is null or p_mime is null or not ((p_kind='model' and p_mime='model/gltf-binary') or (p_kind='panorama' and p_mime in ('image/jpeg','image/png'))) then raise exception 'Supported panorama or GLB required'; end if;
 -- Bound pending media reservations per owner. No caller-supplied storage path.
 if (select count(*) from property_tour_assets where owner_id=auth.uid() and created_at>now()-interval '1 day')>=64 then raise exception 'Daily tour upload limit reached'; end if;
 v_path:=p_id::text||'/'||p_id::text||case p_mime when 'image/jpeg' then '.jpg' when 'image/png' then '.png' else '.glb' end;
 insert into property_tour_assets(id,owner_id,kind,mime,object_path) values(p_id,auth.uid(),p_kind,p_mime,v_path);
 return v_path;
end $$;
create function public.confirm_property_tour_asset(p_path text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not exists(select 1 from storage.objects o join property_tour_assets a on a.object_path=o.name where o.bucket_id='property-tours' and o.name=p_path and a.owner_id=auth.uid() and o.metadata->>'mimetype'=a.mime and (o.metadata->>'size')::bigint between 1 and case when a.kind='panorama' then 10485760 else 31457280 end) then raise exception 'Upload the file before confirming it'; end if;
 update property_tour_assets set uploaded=true where object_path=p_path and owner_id=auth.uid();
 if not found then raise exception 'Tour upload access denied'; end if;
end $$;

create function public.property_media_from_draft() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
declare v_owner uuid;
begin
 select coalesce(a.draft->'tour_media','[]'::jsonb),a.applicant_id into new.tour_media,v_owner from verification_applications a where a.id=new.verification_application_id;
 new.tour_media:=coalesce(new.tour_media,'[]'::jsonb);
 perform validate_property_tour_media(new.tour_media,v_owner);
 return new;
end $$;
create trigger property_media_from_verified_draft before insert on public.properties for each row execute function public.property_media_from_draft();
revoke all on function public.property_media_from_draft() from public,anon,authenticated;

create function public.set_property_tour_media(p_id bigint,p_media jsonb) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or not exists(select 1 from properties p join verification_applications a on a.id=p.verification_application_id where p.id=p_id and a.applicant_id=auth.uid() and verification_active(a.id,'property',p.id)) then raise exception 'Verified owner required'; end if;
 perform validate_property_tour_media(p_media,auth.uid());
 update properties set tour_media=p_media where id=p_id;
 insert into verification_audit(actor_id,application_id,action) select auth.uid(),verification_application_id,'tour_media_updated' from properties where id=p_id;
end $$;
create function public.save_property_tour(p_id bigint,p_url text,p_media jsonb) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 -- Both changes commit or roll back together.
 perform set_property_tour_media(p_id,p_media);
 perform set_property_virtual_tour(p_id,p_url);
end $$;

create function public.can_read_property_tour_asset(p_path text) returns boolean
language sql stable security definer set search_path=public,pg_temp as $$
 select exists(select 1 from property_tour_assets a where a.object_path=p_path and a.uploaded and
 (a.owner_id=auth.uid() or exists(select 1 from properties p where verification_active(p.verification_application_id,'property',p.id) and exists(select 1 from jsonb_array_elements(p.tour_media) item where item->>'path'=a.object_path))));
$$;
revoke all on function public.prepare_property_tour_asset(uuid,text,text),public.confirm_property_tour_asset(text),public.set_property_tour_media(bigint,jsonb),public.save_property_tour(bigint,text,jsonb),public.can_read_property_tour_asset(text) from public,anon,authenticated;
grant execute on function public.prepare_property_tour_asset(uuid,text,text),public.confirm_property_tour_asset(text),public.set_property_tour_media(bigint,jsonb),public.save_property_tour(bigint,text,jsonb) to authenticated;
grant execute on function public.can_read_property_tour_asset(text) to anon,authenticated;

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types) values('property-tours','property-tours',false,31457280,array['image/jpeg','image/png','model/gltf-binary']) on conflict(id) do update set public=false,file_size_limit=excluded.file_size_limit,allowed_mime_types=excluded.allowed_mime_types;
create policy property_tour_upload on storage.objects for insert to authenticated with check(bucket_id='property-tours' and exists(select 1 from public.property_tour_assets a where a.object_path=name and a.owner_id=auth.uid() and not a.uploaded));
create policy property_tour_read on storage.objects for select to anon,authenticated using(bucket_id='property-tours' and public.can_read_property_tour_asset(name));
-- Anon may access only the published objects that pass the policy above.
grant usage on schema storage to anon;
grant select on storage.objects to anon;

create or replace function public.browse_properties() returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select jsonb_build_object(
 'id',p->'id','title',p->'title','location',p->'location','city',p->'city',
 'listing_type',p->'listing_type','asset_type',p->'asset_type','property_category',p->'property_category',
 'price_ugx',p->'price_ugx','price_label',p->'price_label','rating',p->'rating',
 'bedrooms',p->'bedrooms','emoji',p->'emoji','owner_name',p->'owner_name',
 'ownership_valid_until',p->'ownership_valid_until','map_latitude',p->'map_latitude','map_longitude',p->'map_longitude',
 'virtual_tour_url',p->'virtual_tour_url','tour_media',p->'tour_media'
 ) from public.property_catalog() p;
$$;
