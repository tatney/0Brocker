# Booking completion guard — 27 November 2026

Previously, a customer could call `confirm_repair` or `confirm_diagnostic` after an arrived booking entered `REVIEW_REQUIRED` following cancellation. This created completion evidence and made the booking eligible for a review without resolving the pending case.

## Change

Apply `supabase/migrations/20261127000000_guard_booking_completion.sql` after the existing migrations. Its database trigger permits initial completion evidence only while the booking is `ARRIVED`, `QUOTED`, `IN_PROGRESS` or `AWAITING_CONFIRMATION`. The existing RPC still enforces customer identity, arrival evidence, one completion and an accepted quote for repair completion. The RPC's booking-row lock serializes cancellation and completion.

This is an additive migration. It does not rewrite earlier migrations, change existing records or infer corrections to historical completion evidence. Reviewer resolution of previously completed/disputed records remains available.

Offline repository rules, the training policy and completion-button eligibility use the same allowed states. Cancellation and dispute evidence remain intact when completion is rejected.

## Validation

All 26 admin/backend tests passed with the new migration. Regression cases reject both completion actions after cancellation, check unchanged completion timestamps and event history, reject a service review, and reject completion after reviewer cancellation. Normal diagnostic completion, repair completion and reviewer handling of a historically completed booking still pass.

Shared JVM tests and the Android Preview build passed. No production booking was modified.

## Deployment status

Applied to the linked live Supabase project on 27 November 2026 using the authorized access provided for this deployment. A dry run identified only `20261127000000_guard_booking_completion.sql`; the push succeeded and a subsequent remote migration-history check confirmed that version is applied.

The unrelated `20261030000000_admin_feature_visibility.sql` and `20261102000000_guest_discovery.sql` migrations were initially excluded from this deployment. They were separately reviewed and deployed during the subsequent hosted acceptance pass; see `HOSTED-ACCEPTANCE.md`. No production booking was created or changed for verification. Credentials are not included in this document or the migration.

The trigger takes a schema lock during installation; there is no table rewrite or data backfill. Schedule against normal deployment lock limits. Emergency rollback must be another forward migration dropping the `guard_booking_completion` trigger on `public.booking_workflow` and then `public.guard_booking_completion()`. That restores the known bypass, so a corrective forward migration is preferred.
