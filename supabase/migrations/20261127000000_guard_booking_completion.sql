-- Forward-only completion hardening. Existing records and evidence are retained.
-- Deploy before the matching mobile update. No table rewrite or data backfill.
-- Emergency rollback must be a separate forward migration dropping this trigger
-- and function; doing so restores the old review-bypass vulnerability.
create or replace function public.guard_booking_completion()
returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if old.completion_confirmed_at is null and new.completion_confirmed_at is not null then
  if not exists (
   select 1 from public.marketplace_bookings
   where id=new.booking_id and status in ('ARRIVED','QUOTED','IN_PROGRESS','AWAITING_CONFIRMATION')
  ) then
   raise exception 'Completion requires an active arrived booking; cancelled, disputed or review-pending bookings need reviewer resolution';
  end if;
 end if;
 return new;
end $$;
revoke all on function public.guard_booking_completion() from public;
create trigger guard_booking_completion
before update of completion_confirmed_at on public.booking_workflow
for each row execute function public.guard_booking_completion();
