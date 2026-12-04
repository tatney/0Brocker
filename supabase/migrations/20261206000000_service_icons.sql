-- Additive service-level icon selection; category icons and provider records are unchanged.
alter table public.service_definitions add column icon_key text
 check (icon_key is null or icon_key in (
 'brush-alt','wrench','water','bolt','paint-tool','setting','truck','drill','snowflake',
 'bug','trees','bed-double','user','car-wash','plug','restaurant','constructor'));
-- service_search_catalog returns the table row type, so the new nullable field
-- is included automatically. Existing clients can ignore it; RLS is unchanged.
