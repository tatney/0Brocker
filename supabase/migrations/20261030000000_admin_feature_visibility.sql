-- Read-only admin visibility for the app's current operational records.
-- Existing participant write rules and message privacy are unchanged.
create policy admin_workspace_record_read on public.workspace_records
for select to authenticated using (public.is_admin());
create policy admin_plan_interest_read on public.marketplace_plan_interest
for select to authenticated using (public.is_admin());
