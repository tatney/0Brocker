-- Shared icon library. Only the validated server upload endpoint writes assets.
create table public.service_icon_assets (
 id uuid primary key,
 label text not null check(length(trim(label)) between 2 and 60),
 image_hash text not null unique check(image_hash ~ '^[a-f0-9]{64}$'),
 published boolean not null default false,
 created_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now()
);
alter table public.service_icon_assets enable row level security;
revoke all on public.service_icon_assets from anon,authenticated;
grant select on public.service_icon_assets to authenticated;
grant all on public.service_icon_assets to service_role;
create policy service_icon_library_admin on public.service_icon_assets for select to authenticated
 using(published and (auth.jwt()->'app_metadata'->>'role')='admin');

alter table public.service_definitions add column icon_asset_id uuid references public.service_icon_assets(id) on delete restrict;
alter table public.service_definitions add constraint service_icon_one_source check(icon_asset_id is null or icon_key is null);
create function public.check_service_icon_asset() returns trigger
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if new.icon_asset_id is not null and not exists(select 1 from service_icon_assets where id=new.icon_asset_id and published) then
  raise exception 'Choose an available uploaded icon';
 end if;
 return new;
end $$;
revoke all on function public.check_service_icon_asset() from public,anon,authenticated;
create trigger service_icon_available before insert or update of icon_asset_id,icon_key on public.service_definitions
 for each row execute function public.check_service_icon_asset();

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
 values('service-icons','service-icons',true,131072,array['image/png'])
 on conflict(id) do update set public=true,file_size_limit=excluded.file_size_limit,allowed_mime_types=excluded.allowed_mime_types;
-- Restrictive policy also protects this bucket if another permissive policy is added later.
-- Public URL downloads bypass object RLS; clients never upload, overwrite or delete here.
create policy service_icons_server_only on storage.objects as restrictive for all to anon,authenticated
 using(bucket_id<>'service-icons') with check(bucket_id<>'service-icons');
