-- Account settings: private identity data never appears in public profiles.
create table public.account_profile_details (
 user_id uuid primary key references auth.users(id),
 photo_path text not null default '',
 updated_at timestamptz not null default now()
);
create table public.account_identity_private (
 user_id uuid primary key references auth.users(id),
 nin_ciphertext text not null,
 nin_last4 text not null check(nin_last4 ~ '^[A-Z0-9]{4}$'),
 status text not null default 'SUBMITTED' check(status in ('SUBMITTED','VERIFIED','REJECTED')),
 updated_at timestamptz not null default now()
);
create table public.account_deletions (
 user_id uuid primary key references auth.users(id), requested_at timestamptz not null default now(),
 completed_at timestamptz
);
alter table public.account_profile_details enable row level security;
alter table public.account_identity_private enable row level security;
alter table public.account_deletions enable row level security;
revoke all on public.account_profile_details,public.account_identity_private,public.account_deletions from anon,authenticated;
grant all on public.account_profile_details,public.account_identity_private,public.account_deletions to service_role;

create function public.my_account_details() returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or exists(select 1 from account_deletions where user_id=auth.uid()) then raise exception 'Sign in required';end if;
 return jsonb_build_object('photo_path',coalesce((select photo_path from account_profile_details where user_id=auth.uid()),''),'nin_last4',coalesce((select nin_last4 from account_identity_private where user_id=auth.uid()),''),'identity_status',coalesce((select status from account_identity_private where user_id=auth.uid()),'NOT_SUBMITTED'));
end $$;
create function public.update_my_contact(p_name text,p_phone text) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or length(trim(p_name)) not between 2 and 80 or (p_phone<>'' and p_phone !~ '^[+0-9 ()-]{7,24}$') or exists(select 1 from account_deletions where user_id=auth.uid()) then raise exception 'Valid profile required';end if;
 perform ensure_my_profile();update users set full_name=trim(p_name),phone=trim(p_phone) where auth_user_id=auth.uid();
end $$;
create function public.set_my_profile_photo(p_path text) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or exists(select 1 from account_deletions where user_id=auth.uid()) then raise exception 'Sign in required';end if;
 if p_path<>'' and (p_path !~ ('^'||auth.uid()::text||'/[a-f0-9-]{36}[.](jpg|png|webp)$') or not exists(select 1 from storage.objects where bucket_id='profile-photos' and name=p_path)) then raise exception 'Invalid profile photo';end if;
 insert into account_profile_details(user_id,photo_path) values(auth.uid(),p_path) on conflict(user_id) do update set photo_path=excluded.photo_path,updated_at=now();
end $$;
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types) values('profile-photos','profile-photos',false,5242880,array['image/jpeg','image/png','image/webp']);
create policy profile_photo_owner_insert on storage.objects for insert to authenticated with check(bucket_id='profile-photos' and (storage.foldername(name))[1]=auth.uid()::text and not exists(select 1 from public.account_deletions where user_id=auth.uid()));
create policy profile_photo_owner_read on storage.objects for select to authenticated using(bucket_id='profile-photos' and (storage.foldername(name))[1]=auth.uid()::text);
create policy profile_photo_owner_delete on storage.objects for delete to authenticated using(bucket_id='profile-photos' and (storage.foldername(name))[1]=auth.uid()::text);
-- Use a definer helper in Storage policies instead of exposing deletion records.
create function public.my_account_active() returns boolean language sql stable security definer set search_path=public,pg_temp as $$ select auth.uid() is not null and not exists(select 1 from account_deletions where user_id=auth.uid()) $$;
drop policy profile_photo_owner_insert on storage.objects;
create policy profile_photo_owner_insert on storage.objects for insert to authenticated with check(bucket_id='profile-photos' and (storage.foldername(name))[1]=auth.uid()::text and public.my_account_active());

create function public.queue_account_deletion(p_user uuid) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.role()<>'service_role' then raise exception 'Server access required';end if;
 insert into data_subject_requests(user_id,kind,detail) select p_user,'ERASURE','Account owner confirmed deletion. Process personal data and review retained shared records.' where not exists(select 1 from data_subject_requests where user_id=p_user and kind='ERASURE');
end $$;
revoke all on function public.queue_account_deletion(uuid) from public,anon,authenticated;
grant execute on function public.queue_account_deletion(uuid) to service_role;

create function public.finalize_account_deletion(p_user uuid) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.role()<>'service_role' then raise exception 'Server access required';end if;
 insert into account_deletions(user_id) values(p_user) on conflict do nothing;
 update users set full_name='Deleted account',phone='',email=null,avatar_emoji='' where auth_user_id=p_user;
 delete from account_identity_private where user_id=p_user;
 delete from account_profile_details where user_id=p_user;
 delete from arrival_invitations where owner_id=p_user;
 delete from arrival_routes where owner_id=p_user;
 -- Encryption rollout is independent; revoke devices only when that schema exists.
 if to_regclass('public.chat_devices') is not null then
  execute 'update public.chat_devices set active=false where user_id=$1' using p_user;
 end if;
 update privacy_preferences set document_ai_consent=false,marketing_consent=false where user_id=p_user;
 perform queue_account_deletion(p_user);
 update account_deletions set completed_at=now() where user_id=p_user;
end $$;
revoke all on function public.my_account_details(),public.update_my_contact(text,text),public.set_my_profile_photo(text),public.my_account_active() from public;
grant execute on function public.my_account_details(),public.update_my_contact(text,text),public.set_my_profile_photo(text),public.my_account_active() to authenticated;
revoke all on function public.finalize_account_deletion(uuid) from public,anon,authenticated;
grant execute on function public.finalize_account_deletion(uuid) to service_role;
