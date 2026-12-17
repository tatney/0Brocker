-- Bounded server-side filtering and stable keyset pagination. Existing catalogue
-- RPCs stay available for installed clients; their removal requires a later rollout.
create function public.discovery_page(p_kind text,p_query text default '',p_filters jsonb default '{}',p_cursor jsonb default null,p_limit integer default 30)
returns jsonb language plpgsql security definer set search_path=public,pg_catalog,hive_private as $$
declare answer jsonb; size integer:=coalesce(p_limit,30); area uuid; lat double precision; lng double precision; sort text; term text:=lower(trim(coalesce(p_query,'')));
begin
 if p_kind is null or p_kind not in ('property','provider') or size not between 1 and 100 or length(term)>120 or
  p_filters is null or jsonb_typeof(p_filters)<>'object' or length(p_filters::text)>2000 or
  (p_cursor is not null and (jsonb_typeof(p_cursor)<>'object' or length(p_cursor::text)>160 or not(p_cursor ? 'id' and p_cursor ? 'value'))) then
  raise exception 'Invalid discovery page';
 end if;
 area:=nullif(p_filters->>'area','')::uuid;
 lat:=(p_filters->>'lat')::double precision;lng:=(p_filters->>'lng')::double precision;
 if (lat is null)<>(lng is null) or not coalesce(lat between -90 and 90 and lng between -180 and 180,true) then raise exception 'Invalid coordinates';end if;
 sort:=coalesce(p_filters->>'sort','RECOMMENDED');
 if sort not in ('RECOMMENDED','PRICE_ASC','PRICE_DESC','HIGHEST_RATED','LOWEST_PRICE','NEAREST','FASTEST','ID') then raise exception 'Invalid sort';end if;
 if p_cursor is not null and ((p_cursor->>'id')::bigint<1 or jsonb_typeof(p_cursor->'value')<>'number') then raise exception 'Invalid cursor';end if;
 -- The quota applies even when this RPC is invoked directly. GET cannot execute
 -- the write reservation and therefore cannot bypass its POST-only budget.
 if not hive_private.reserve_budget(coalesce(auth.uid()::text,'guest'),'discovery',case when auth.uid() is null then 600 else 120 end,60) then
  perform hive_private.reject_busy(60,'Too many searches. Please wait a minute.');
 end if;
 with catalogue as materialized (
  select r from (
   select r from property_catalog() r where p_kind='property' and auth.uid() is not null and area is null
   union all select r from browse_properties() r where p_kind='property' and auth.uid() is null and area is null
   union all select r from launch_area_properties(area) r where p_kind='property' and area is not null
   union all select r from provider_catalog(lat,lng) r where p_kind='provider' and auth.uid() is not null and area is null
   union all select r from browse_providers(lat,lng) r where p_kind='provider' and auth.uid() is null and area is null
   union all select r from launch_area_providers(area) r where p_kind='provider' and area is not null
  ) rows
 ), filtered as (
  select r,(r->>'id')::bigint id,case
   when sort='ID' then (r->>'id')::numeric
   when sort in ('PRICE_ASC','LOWEST_PRICE') then coalesce((r->>'price_ugx')::numeric,(r->>'diagnostic_fee')::numeric,(r->>'price_from')::numeric,0)
   when sort='PRICE_DESC' then -coalesce((r->>'price_ugx')::numeric,0)
   when sort in ('NEAREST','FASTEST') and lat is not null then coalesce((r->>'distance_km')::numeric,verification_distance_km(lat,lng,(r->>'lat')::double precision,(r->>'lng')::double precision)::numeric,999999)
   else -coalesce((r->>'rating')::numeric,0) end value
  from catalogue where
   (nullif(p_filters->>'id','') is null or (r->>'id')::bigint=(p_filters->>'id')::bigint) and
   (nullif(p_filters->>'listing_type','') is null or r->>'listing_type'=p_filters->>'listing_type') and
   (nullif(p_filters->>'asset_type','') is null or r->>'asset_type'=p_filters->>'asset_type') and
   (nullif(p_filters->>'category','') is null or upper(coalesce(r->>'property_category',r->>'category'))=upper(p_filters->>'category')) and
   (nullif(p_filters->>'max_price','') is null or (r->>'price_ugx')::bigint<=(p_filters->>'max_price')::bigint) and
   (coalesce((p_filters->>'favorites')::boolean,false)=false or exists(select 1 from property_favorites f where f.user_id=auth.uid() and f.property_id=(r->>'id')::bigint)) and
   (term='' or (p_kind='property' and not exists(select 1 from regexp_split_to_table(term,'\s+') t where position(t in lower(concat_ws(' ',r->>'title',r->>'location',r->>'city')))=0)) or
     (p_kind='provider' and position(term in lower(concat_ws(' ',r->>'name',r->>'headline',r->>'category')))>0) or
     (p_kind='provider' and exists(select 1 from service_definitions d where d.active and d.category=r->>'category' and
       position(term in lower(d.name||' '||array_to_string(d.keywords,' ')))>0)))
 ), windowed as materialized (
  select * from filtered where p_cursor is null or (value,id)>((p_cursor->>'value')::numeric,(p_cursor->>'id')::bigint)
  order by value,id limit size+1
 ), page as materialized (select * from windowed order by value,id limit size)
 select jsonb_build_object('items',coalesce((select jsonb_agg(r order by value,id) from page),'[]'::jsonb),
  'next_cursor',case when (select count(*) from windowed)>size then (select jsonb_build_object('id',id,'value',value) from page order by value desc,id desc limit 1) else null end)
 into answer;
 return answer;
end $$;
revoke all on function public.discovery_page(text,text,jsonb,jsonb,integer) from public;
grant execute on function public.discovery_page(text,text,jsonb,jsonb,integer) to anon,authenticated;
notify pgrst,'reload schema';
