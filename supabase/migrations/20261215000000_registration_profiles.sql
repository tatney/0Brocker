-- Registration preferences stay private; username claims are case-insensitive and atomic.
create table public.account_usernames (
 username text primary key check(username ~ '^[a-z0-9_]{3,24}$'),
 user_id uuid not null unique references auth.users(id) on delete cascade
);
alter table public.account_usernames enable row level security;
revoke all on public.account_usernames from anon,authenticated;
grant all on public.account_usernames to service_role;
create function public.registration_username_available(p_username text) returns boolean
language sql stable security definer set search_path=public,pg_temp as $$
 select lower(trim(p_username)) ~ '^[a-z0-9_]{3,24}$' and not exists(select 1 from account_usernames where username=lower(trim(p_username)))
$$;
revoke all on function public.registration_username_available(text) from public;
grant execute on function public.registration_username_available(text) to anon,authenticated;
create function public.capture_registration_profile() returns trigger
language plpgsql security definer set search_path=public,pg_temp as $$
declare d jsonb; area jsonb; handle text; birth date;
begin
 d=new.raw_user_meta_data->'signup_profile';
 -- Older installed apps may still register without the expanded form.
 if d is null then return new;end if;
 if jsonb_typeof(d) is distinct from 'object' or octet_length(d::text)>4000 then raise exception 'Invalid registration profile';end if;
 handle=lower(trim(d->>'username'));
 if handle is null or handle !~ '^[a-z0-9_]{3,24}$' then raise exception 'Invalid username';end if;
 if length(trim(coalesce(d->>'firstName',''))) not between 1 and 40 or length(trim(coalesce(d->>'lastName',''))) not between 1 and 40 or length(trim(d->>'firstName')||' '||trim(d->>'lastName'))>80 then raise exception 'First and last name required';end if;
 if coalesce(d->>'dateOfBirth','') !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' then raise exception 'Date of birth required';end if;
 birth=(d->>'dateOfBirth')::date;
 if birth<'1900-01-01'::date or birth>current_date then raise exception 'Invalid date of birth';end if;
 if coalesce(d->>'gender','') not in ('Female','Male','Other','Prefer not to say') then raise exception 'Select sex';end if;
 if jsonb_typeof(d->'locationPreferences') is distinct from 'array' then raise exception 'Preferred areas required';end if;
 if jsonb_array_length(d->'locationPreferences') not between 1 and 5 then raise exception 'Enter one to five preferred areas';end if;
 for area in select value from jsonb_array_elements(d->'locationPreferences') loop
  if jsonb_typeof(area) is distinct from 'string' or length(trim(area#>>'{}')) not between 2 and 80 then raise exception 'Invalid preferred area';end if;
 end loop;
 insert into account_usernames values(handle,new.id);
 -- Explicit allowlist: metadata cannot inject privilege flags, arbitrary addresses or verification.
 insert into account_personal_details(user_id,details) values(new.id,jsonb_build_object(
 'firstName',trim(d->>'firstName'),'lastName',trim(d->>'lastName'),'username',handle,
 'dateOfBirth',d->>'dateOfBirth','gender',d->>'gender','emailAddress',new.email,
 'locationPreferences',d->'locationPreferences','places','[]'::jsonb));
 return new;
end $$;
revoke all on function public.capture_registration_profile() from public,anon,authenticated;
create trigger capture_hive_registration after insert on auth.users for each row execute function public.capture_registration_profile();
create or replace function public.ensure_my_profile() returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare p public.users;begin
 if auth.uid() is null then raise exception 'Sign in required';end if;
 insert into users(auth_user_id,full_name,phone,email)
 select a.id,coalesce(trim(d.details->>'firstName')||' '||trim(d.details->>'lastName'),''),'',a.email
 from auth.users a left join account_personal_details d on d.user_id=a.id where a.id=auth.uid()
 on conflict(auth_user_id) do nothing;
 select * into p from users where auth_user_id=auth.uid();return to_jsonb(p)-'auth_user_id';
end $$;
-- Profile edits cannot rename an already claimed username or inject invalid preferences.
create function public.validate_registration_preferences() returns trigger
language plpgsql security definer set search_path=public,pg_temp as $$
declare area jsonb; claimed text;
begin
 select username into claimed from account_usernames where user_id=new.user_id;
 if claimed is not null then new.details=jsonb_set(new.details,'{username}',to_jsonb(claimed));end if;
 if new.details ? 'locationPreferences' then
  if jsonb_typeof(new.details->'locationPreferences') is distinct from 'array' then raise exception 'Invalid preferred areas';end if;
  if jsonb_array_length(new.details->'locationPreferences')>5 then raise exception 'Too many preferred areas';end if;
  for area in select value from jsonb_array_elements(new.details->'locationPreferences') loop
   if jsonb_typeof(area) is distinct from 'string' or length(trim(area#>>'{}')) not between 2 and 80 then raise exception 'Invalid preferred area';end if;
  end loop;
 end if;
 return new;
end $$;
revoke all on function public.validate_registration_preferences() from public,anon,authenticated;
create trigger validate_registration_preferences before insert or update on public.account_personal_details for each row execute function public.validate_registration_preferences();
create function public.clean_registration_on_closure() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if new.completed_at is not null then
  delete from account_usernames where user_id=new.user_id;
  update auth.users set raw_user_meta_data=raw_user_meta_data-'signup_profile' where id=new.user_id;
 end if;return new;
end $$;
revoke all on function public.clean_registration_on_closure() from public,anon,authenticated;
create trigger clean_registration_on_closure after update on public.account_deletions for each row execute function public.clean_registration_on_closure();
