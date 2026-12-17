create table public.service_definitions (
 id bigint generated always as identity primary key,
 name text not null unique check (length(trim(name)) between 2 and 80),
 category text not null check(category in ('CLEANING','PLUMBING','ELECTRICAL','PAINTING','REPAIRS','MOVING','CARPENTRY','AC_REPAIR','PEST_CONTROL','GARDENING','INTERIOR_DESIGN','BEAUTY','AUTOMOTIVE','APPLIANCE','CHEF','WELDING')),
 keywords text[] not null check(cardinality(keywords) between 1 and 40 and array_to_string(keywords, ',') <> ''),
 active boolean not null default true
);
alter table public.service_definitions enable row level security;
revoke all on public.service_definitions from anon, authenticated;
grant select, insert, update on public.service_definitions to authenticated;
grant usage on sequence public.service_definitions_id_seq to authenticated;
create policy service_definition_admin on public.service_definitions for all to authenticated
 using ((auth.jwt()->'app_metadata'->>'role') = 'admin')
 with check ((auth.jwt()->'app_metadata'->>'role') = 'admin');
create function public.service_search_catalog() returns setof public.service_definitions
 language sql stable security definer set search_path=public
 as $$select * from public.service_definitions where active order by id$$;
revoke all on function public.service_search_catalog() from public;
grant execute on function public.service_search_catalog() to anon, authenticated;

insert into public.service_definitions(name,category,keywords) values
('Electrical','ELECTRICAL',array['electricity','power','electrician','electricians','wiring','socket','switch','lighting','solar']),
('Plumbing','PLUMBING',array['plumber','plumbers','water','sink','pipe','pipes','leak','leaking','drain','tap','toilet']),
('Cleaning','CLEANING',array['cleaner','cleaners','housekeeping','mopping','dusting','sanitation']),
('Painting','PAINTING',array['painter','paint','repaint','wall paint','decorating']),
('Repairs','REPAIRS',array['handyman','maintenance','fixit']),
('Moving','MOVING',array['movers','relocation','packing','removals']),
('Carpentry','CARPENTRY',array['carpenter','woodwork','furniture','cabinet','shelves']),
('AC repair','AC_REPAIR',array['air conditioning','hvac','cooling','air conditioner']),
('Pest control','PEST_CONTROL',array['fumigation','termite','termites','cockroach','rats','bed bugs']),
('Gardening','GARDENING',array['garden','lawn','landscaping','mowing','hedge']),
('Interior design','INTERIOR_DESIGN',array['interiors','decor','room design']),
('Beauty','BEAUTY',array['barber','salon','hair','spa','nails','makeup']),
('Automotive','AUTOMOTIVE',array['mechanic','car wash','garage','vehicle','detailing']),
('Appliance repair','APPLIANCE',array['fridge','refrigerator','washing machine','oven','cooker']),
('Chef','CHEF',array['cook','catering','meal preparation']),
('Welding','WELDING',array['welder','metalwork','steel','metal gate']);
