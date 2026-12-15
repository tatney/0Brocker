-- Restrict new signup choices; existing profiles are preserved.
create or replace function public.capture_registration_profile() returns trigger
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
 if coalesce(d->>'gender','') not in ('Male','Female') then raise exception 'Select sex';end if;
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
