-- Anonymous discovery exposes published catalog fields only. Account RPCs retain their grants.
create or replace function public.browse_properties() returns setof jsonb
language sql stable security definer set search_path=public,pg_temp as $$
 select jsonb_build_object(
  'id',p->'id','title',p->'title','location',p->'location','city',p->'city',
  'listing_type',p->'listing_type','asset_type',p->'asset_type','property_category',p->'property_category',
  'price_ugx',p->'price_ugx','price_label',p->'price_label','rating',p->'rating',
  'bedrooms',p->'bedrooms','emoji',p->'emoji','owner_name',p->'owner_name',
  'ownership_valid_until',p->'ownership_valid_until'
 ) from public.property_catalog() p;
$$;
create or replace function public.browse_providers(p_lat double precision default null,p_lng double precision default null)
returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select jsonb_build_object(
  'id',p->'id','name',p->'name','emoji',p->'emoji','category',p->'category',
  'rating',p->'rating','reviews_count',p->'reviews_count','jobs_completed',p->'jobs_completed',
  'experience_years',p->'experience_years','headline',p->'headline','lat',p->'lat','lng',p->'lng',
  'status',p->'status','price_from',p->'price_from','is_verified',p->'is_verified',
  'coverage_radius_km',p->'coverage_radius_km','distance_km',p->'distance_km','arrival_minutes',p->'arrival_minutes',
  'qualification_valid_until',p->'qualification_valid_until'
 ) from public.provider_catalog(p_lat,p_lng) p;
$$;
revoke all on function public.browse_properties(),public.browse_providers(double precision,double precision) from public;
grant execute on function public.browse_properties(),public.browse_providers(double precision,double precision) to anon,authenticated;
