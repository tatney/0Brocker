create function public.set_my_username(p_username text) returns void language plpgsql security definer set search_path=public,pg_temp as $$
declare handle text=lower(trim(p_username));
begin
 if not public.my_account_active() then raise exception 'Sign in required';end if;
 if handle is null or handle !~ '^[a-z0-9_]{3,24}$' then raise exception 'Username requires 3-24 letters, numbers or underscores';end if;
 perform pg_advisory_xact_lock(hashtext(auth.uid()::text));
 insert into account_usernames(username,user_id) values(handle,auth.uid()) on conflict(user_id) do update set username=excluded.username;
 update account_personal_details set details=jsonb_set(details,'{username}',to_jsonb(handle)),updated_at=now() where user_id=auth.uid();
exception when unique_violation then raise exception 'This username is already taken';
end $$;
revoke all on function public.set_my_username(text) from public;
grant execute on function public.set_my_username(text) to authenticated;
create or replace function public.save_my_personal_details(p_details jsonb) returns void language plpgsql security definer set search_path=public,pg_temp as $$
declare place jsonb;
begin
 if not public.my_account_active() or jsonb_typeof(p_details)<>'object' or length(p_details::text)>20000 then raise exception 'Invalid personal details';end if;
 if length(trim(coalesce(p_details->>'firstName',''))) not between 1 and 40 or length(trim(coalesce(p_details->>'lastName',''))) not between 1 and 40 then raise exception 'First and last name required';end if;
 if coalesce(p_details->>'gender','') not in ('Male','Female') then raise exception 'Invalid gender selection';end if;
 if coalesce(p_details->>'dateOfBirth','')<>'' and ((p_details->>'dateOfBirth')::date>current_date or (p_details->>'dateOfBirth')::date<'1900-01-01'::date) then raise exception 'Invalid birth date';end if;
 if length(coalesce(p_details->>'emailAddress',''))>254 then raise exception 'Invalid contact email';end if;
 if jsonb_typeof(p_details->'places')<>'array' or jsonb_array_length(p_details->'places')>10 then raise exception 'Invalid places';end if;
 for place in select value from jsonb_array_elements(p_details->'places') loop
  if length(trim(coalesce(place->>'label',''))) not between 1 and 40 or length(trim(coalesce(place->>'address',''))) not between 5 and 200 or coalesce((place->>'latitude')::numeric,999) not between -90 and 90 or coalesce((place->>'longitude')::numeric,999) not between -180 and 180 then raise exception 'Invalid saved address';end if;
 end loop;
 insert into account_personal_details values(auth.uid(),p_details,now()) on conflict(user_id) do update set details=excluded.details,updated_at=now();
end $$;
