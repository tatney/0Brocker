-- Opt-in approximate public property pins; no coordinates are inferred/backfilled.
alter table public.properties add column map_latitude double precision;
alter table public.properties add column map_longitude double precision;
alter table public.properties add constraint property_map_coordinates_valid check (
 (map_latitude is null and map_longitude is null) or
 (map_latitude is not null and map_longitude is not null and map_latitude between -90 and 90 and map_longitude between -180 and 180)
);
create function public.property_map_from_draft() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
declare d jsonb; x double precision; y double precision;
begin
 select draft into d from verification_applications where id=new.verification_application_id;
 x:=(d->>'map_latitude')::double precision; y:=(d->>'map_longitude')::double precision;
 if x is not null or y is not null then
  if x is null or y is null or not (x between -90 and 90 and y between -180 and 180) then raise exception 'Invalid map coordinates'; end if;
  new.map_latitude:=round(x::numeric,2); new.map_longitude:=round(y::numeric,2);
 end if;
 return new;
end $$;
create trigger property_map_from_verified_draft before insert on public.properties for each row execute function public.property_map_from_draft();
revoke all on function public.property_map_from_draft() from public,anon,authenticated;
create or replace function public.browse_properties() returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select jsonb_build_object(
 'id',p->'id','title',p->'title','location',p->'location','city',p->'city',
 'listing_type',p->'listing_type','asset_type',p->'asset_type','property_category',p->'property_category',
 'price_ugx',p->'price_ugx','price_label',p->'price_label','rating',p->'rating',
 'bedrooms',p->'bedrooms','emoji',p->'emoji','owner_name',p->'owner_name',
 'ownership_valid_until',p->'ownership_valid_until','map_latitude',p->'map_latitude','map_longitude',p->'map_longitude'
 ) from public.property_catalog() p;
$$;

-- One current technician fix per booking, never a route history. RPC reads expire
-- after two minutes and terminate with the travel stage. Raw rows are private.
create table public.booking_locations (
 booking_id bigint primary key references public.marketplace_bookings(id) on delete cascade,
 lat double precision not null check(lat between -90 and 90),
 lng double precision not null check(lng between -180 and 180),
 updated_at timestamptz not null default now()
);
alter table public.booking_locations enable row level security;
revoke all on public.booking_locations from public,anon,authenticated;
create function public.share_booking_location(p_booking bigint,p_lat double precision,p_lng double precision)
returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or not exists(select 1 from marketplace_bookings b join service_providers p on p.id=b.provider_id join verification_applications a on a.id=p.verification_application_id where b.id=p_booking and a.applicant_id=auth.uid() and b.status in ('ASSIGNED','EN_ROUTE')) then raise exception 'Assigned travelling technician required'; end if;
 if p_lat is null or p_lng is null or not(p_lat between -90 and 90 and p_lng between -180 and 180) then raise exception 'Valid location required'; end if;
 insert into booking_locations(booking_id,lat,lng,updated_at) values(p_booking,p_lat,p_lng,now()) on conflict(booking_id) do update set lat=excluded.lat,lng=excluded.lng,updated_at=excluded.updated_at;
end $$;
create function public.stop_booking_location(p_booking bigint) returns void language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if auth.uid() is null or not exists(select 1 from marketplace_bookings b join service_providers p on p.id=b.provider_id join verification_applications a on a.id=p.verification_application_id where b.id=p_booking and a.applicant_id=auth.uid()) then raise exception 'Assigned technician required'; end if;
 delete from booking_locations where booking_id=p_booking;
end $$;
create function public.booking_location(p_booking bigint) returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select jsonb_build_object('lat',l.lat,'lng',l.lng,'updated_at',l.updated_at)
 from booking_locations l join marketplace_bookings b on b.id=l.booking_id
 join service_providers p on p.id=b.provider_id join verification_applications a on a.id=p.verification_application_id
 where b.id=p_booking and auth.uid() is not null and (b.customer_id=auth.uid() or a.applicant_id=auth.uid())
 and b.status in ('ASSIGNED','EN_ROUTE') and l.updated_at>now()-interval '2 minutes';
$$;
create function public.clear_finished_booking_location() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if new.status not in ('ASSIGNED','EN_ROUTE') then delete from booking_locations where booking_id=new.id; end if; return new;
end $$;
create trigger clear_finished_booking_location after update of status on public.marketplace_bookings for each row execute function public.clear_finished_booking_location();
revoke all on function public.clear_finished_booking_location(),public.share_booking_location(bigint,double precision,double precision),public.stop_booking_location(bigint),public.booking_location(bigint) from public,anon,authenticated;
grant execute on function public.share_booking_location(bigint,double precision,double precision),public.stop_booking_location(bigint),public.booking_location(bigint) to authenticated;
