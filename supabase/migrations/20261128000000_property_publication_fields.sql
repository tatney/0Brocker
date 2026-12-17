-- Preserve submitted property classification and configuration at publication.
-- Additive function replacement: no existing listings or verification evidence
-- are changed. Older clients without these fields retain compatible defaults.
create or replace function public.publish_verified_property(p_id uuid)
returns bigint language plpgsql security definer set search_path=public,pg_temp as $$
declare a public.verification_applications; v_id bigint; v_asset text; v_category text; v_bedrooms text;
begin
 select * into a from public.verification_applications where id=p_id for update;
 if not found or a.applicant_id is distinct from auth.uid() or a.kind<>'property' or a.status<>'approved' or not public.verification_ready(a.id) then raise exception 'Only the independently verified owner may publish'; end if;
 if a.record_id is not null then raise exception 'Already published'; end if;
 v_asset:=coalesce(a.draft->>'asset_type','HOUSE');
 v_category:=coalesce(a.draft->>'property_category','RESIDENTIAL');
 v_bedrooms:=coalesce(a.draft->>'bedrooms','—');
 if v_asset not in ('HOUSE','LAND','CAR') or v_category not in ('RESIDENTIAL','COMMERCIAL') or length(trim(v_bedrooms)) not between 1 and 32 then raise exception 'Invalid property classification or configuration'; end if;
 insert into public.verified_property_claims values(a.jurisdiction,a.subject,a.unit_number,a.id);
 insert into public.properties(title,location,city,listing_type,asset_type,property_category,bedrooms,price_ugx,is_verified,verification_application_id)
 values(a.draft->>'title',a.draft->>'location',a.draft->>'city',coalesce(a.draft->>'listing_type','RENT'),v_asset,v_category,v_bedrooms,coalesce((a.draft->>'price_ugx')::bigint,0),false,a.id) returning id into v_id;
 update public.verification_applications set record_id=v_id where id=a.id;
 update public.properties set is_verified=true where id=v_id;
 insert into public.verification_audit(actor_id,application_id,action) values(auth.uid(),a.id,'published');
 return v_id;
end $$;
revoke all on function public.publish_verified_property(uuid) from public;
grant execute on function public.publish_verified_property(uuid) to authenticated;
