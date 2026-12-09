-- Public hosted tour links only; no remote fetching or executable embeds.
create function public.valid_property_tour_url(p_url text) returns boolean
language sql immutable set search_path=public,pg_temp as $$
 select p_url is null or (length(p_url) between 1 and 2048 and p_url ~ '^https://(my[.]matterport[.]com|kuula[.]co|tours[.]cloudpano[.]com)/[-A-Za-z0-9/?#=&._~%+]+$');
$$;
alter table public.properties add column virtual_tour_url text
 check (public.valid_property_tour_url(virtual_tour_url));

-- Preserve tours supplied with ownership applications when publishing.
create function public.property_tour_from_draft() returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
 select nullif(trim(a.draft->>'virtual_tour_url'),'') into new.virtual_tour_url
 from verification_applications a where a.id=new.verification_application_id;
 if not public.valid_property_tour_url(new.virtual_tour_url) then raise exception 'Unsupported virtual tour link'; end if;
 return new;
end $$;
create trigger property_tour_from_verified_draft before insert on public.properties
 for each row execute function public.property_tour_from_draft();
revoke all on function public.property_tour_from_draft() from public,anon,authenticated;

create function public.set_property_virtual_tour(p_id bigint,p_url text) returns void
language plpgsql security definer set search_path=public,pg_temp as $$
declare v_url text:=nullif(trim(p_url),'');
begin
 if auth.uid() is null then raise exception 'Sign in required'; end if;
 if not public.valid_property_tour_url(v_url) then raise exception 'Unsupported virtual tour link'; end if;
 update properties p set virtual_tour_url=v_url
 where p.id=p_id and exists(select 1 from verification_applications a where a.id=p.verification_application_id and a.applicant_id=auth.uid())
 and verification_active(p.verification_application_id,'property',p.id);
 if not found then raise exception 'Verified owner required'; end if;
 insert into verification_audit(actor_id,application_id,action)
 select auth.uid(),verification_application_id,case when v_url is null then 'virtual_tour_removed' else 'virtual_tour_updated' end from properties where id=p_id;
end $$;
revoke all on function public.set_property_virtual_tour(bigint,text) from public,anon,authenticated;
grant execute on function public.set_property_virtual_tour(bigint,text) to authenticated;

-- Retain the existing guest-safe field list, adding only the public tour link.
create or replace function public.browse_properties() returns setof jsonb language sql stable security definer set search_path=public,pg_temp as $$
 select jsonb_build_object(
 'id',p->'id','title',p->'title','location',p->'location','city',p->'city',
 'listing_type',p->'listing_type','asset_type',p->'asset_type','property_category',p->'property_category',
 'price_ugx',p->'price_ugx','price_label',p->'price_label','rating',p->'rating',
 'bedrooms',p->'bedrooms','emoji',p->'emoji','owner_name',p->'owner_name',
 'ownership_valid_until',p->'ownership_valid_until','map_latitude',p->'map_latitude','map_longitude',p->'map_longitude',
 'virtual_tour_url',p->'virtual_tour_url'
 ) from public.property_catalog() p;
$$;
