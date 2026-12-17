-- Area discovery must include providers whose radius reaches the middle of a long edge,
-- even when it reaches none of the boundary's vertices. Booking still checks exact distance.
create function public.launch_provider_reaches(p_boundary jsonb,p_lat double precision,p_lng double precision,p_radius double precision) returns boolean
language plpgsql immutable as $$
declare n int; i int; a jsonb; b jsonb; scale double precision; nearest point; segment lseg; lat double precision; lng double precision;
begin
 if p_lat is null or p_lng is null or p_radius is null or p_radius<0 then return false; end if;
 if launch_contains(p_boundary,p_lat,p_lng) then return true; end if;
 scale:=greatest(0.001,cos(radians(p_lat)));n:=jsonb_array_length(p_boundary);
 for i in 0..n-1 loop
  a:=p_boundary->i;b:=p_boundary->((i+1)%n);
  segment:=lseg(point(((a->>0)::double precision-p_lng)*scale,(a->>1)::double precision-p_lat),point(((b->>0)::double precision-p_lng)*scale,(b->>1)::double precision-p_lat));
  nearest:=point(0,0) ## segment;
  lat:=p_lat+nearest[1];lng:=p_lng+nearest[0]/scale;
  if verification_distance_km(p_lat,p_lng,lat,lng)<=p_radius then return true; end if;
 end loop;
 return false;
end $$;
revoke all on function launch_provider_reaches(jsonb,double precision,double precision,double precision) from public,anon,authenticated;
create or replace function public.launch_area_providers(p_area uuid) returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select row from (select row from browse_providers() row where auth.uid() is null union all select row from provider_catalog() row where auth.uid() is not null) catalogue
 join service_providers p on p.id=(row->>'id')::bigint join launch_areas a on a.id=p_area
 where launch_area_status(a,p.category) in('PILOT','LIVE') and launch_provider_reaches(a.boundary,p.lat,p.lng,p.coverage_radius_km);
$$;
