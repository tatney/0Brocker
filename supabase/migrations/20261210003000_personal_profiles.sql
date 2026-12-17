create table public.account_personal_details(user_id uuid primary key references auth.users(id),details jsonb not null,updated_at timestamptz not null default now());
alter table public.account_personal_details enable row level security;
revoke all on public.account_personal_details from anon,authenticated;
grant all on public.account_personal_details to service_role;
create function public.get_my_personal_details() returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not public.my_account_active() then raise exception 'Sign in required';end if;
 return coalesce((select details from account_personal_details where user_id=auth.uid()),'{}'::jsonb);
end $$;
create function public.save_my_personal_details(p_details jsonb) returns void language plpgsql security definer set search_path=public,pg_temp as $$
declare place jsonb;
begin
 if not public.my_account_active() or jsonb_typeof(p_details)<>'object' or length(p_details::text)>20000 then raise exception 'Invalid personal details';end if;
 if length(trim(coalesce(p_details->>'firstName',''))) not between 1 and 40 or length(trim(coalesce(p_details->>'lastName',''))) not between 1 and 40 then raise exception 'First and last name required';end if;
 if coalesce(p_details->>'gender','') not in ('Female','Male','Other','Prefer not to say') then raise exception 'Invalid gender selection';end if;
 if coalesce(p_details->>'dateOfBirth','')<>'' and ((p_details->>'dateOfBirth')::date>current_date or (p_details->>'dateOfBirth')::date<'1900-01-01'::date) then raise exception 'Invalid birth date';end if;
 if length(coalesce(p_details->>'emailAddress',''))>254 then raise exception 'Invalid contact email';end if;
 if jsonb_typeof(p_details->'places')<>'array' or jsonb_array_length(p_details->'places')>10 then raise exception 'Invalid places';end if;
 for place in select value from jsonb_array_elements(p_details->'places') loop
  if length(trim(coalesce(place->>'label',''))) not between 1 and 40 or length(trim(coalesce(place->>'address',''))) not between 5 and 200 or coalesce((place->>'latitude')::numeric,999) not between -90 and 90 or coalesce((place->>'longitude')::numeric,999) not between -180 and 180 then raise exception 'Invalid saved address';end if;
 end loop;
 insert into account_personal_details values(auth.uid(),p_details,now()) on conflict(user_id) do update set details=excluded.details,updated_at=now();
end $$;
revoke all on function public.get_my_personal_details(),public.save_my_personal_details(jsonb) from public;
grant execute on function public.get_my_personal_details(),public.save_my_personal_details(jsonb) to authenticated;
create function public.remove_closed_account_personal_details() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$ begin if new.completed_at is not null then delete from account_personal_details where user_id=new.user_id;end if;return new;end $$;
create trigger clean_closed_personal_details after update on public.account_deletions for each row execute function public.remove_closed_account_personal_details();
