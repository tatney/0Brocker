# Hosted acceptance — 27 November 2026

## Fixed and deployed

Guest property discovery failed its initial hosted check because the discovery RPCs had not been deployed. Reviewed the pending admin-visibility and guest-discovery migrations against the existing local database tests, then deployed them. The follow-up audit fix deployed property-publication metadata, private conversation unread tracking and explicit anonymous RPC permission removal. On 30 November, the opt-in property-map and private booking-location migration also deployed; the subsequent dry run confirmed the remote database is up to date with all thirteen migrations.

## Live evidence

`node scripts/hosted-acceptance.mjs` uses existing isolated QA accounts and public backend configuration. It does not print passwords, sessions or personal records. Latest run on 30 November: **33 passed, 2 skipped, zero failures**.

- Customer, owner and provider password sign-in and profile bootstrap.
- Admin password sign-in with a trusted `app_metadata.role` claim.
- Both guest discovery endpoints respond successfully.
- Anonymous users cannot read workspace records.
- Customer, owner and provider can call the private unread-conversation RPC and receive only their conversations with valid unread counts. Anonymous execution is denied. These QA accounts have no full conversation fixture; cursor behavior is covered by the database regression.
- All three QA roles can call the booking-location read RPC against a nonexistent booking and receive no rows. Guests cannot execute it, an unassigned provider cannot share a fix, and customers cannot read the raw location table. Actual location expiry and participant visibility are covered in the isolated database test; no live location fixture was created.
- Owner can create a temporary private reminder; customer cannot read it; admin can read it but cannot modify it. The owner's data remains unchanged, and the temporary reminder is deleted in a finally block.
- Customer refresh-token exchange succeeds.
- Customer cannot read owner/provider pending QA verification applications.
- Pending QA owner/provider applications cannot publish properties or activate providers.

The existing admin-browser acceptance check also passed hosted admin sign-in, the Bookings page and the realtime-connected indicator. This proves subscription connection, not delivery of a changed booking.

## Explicit limits

Both live catalogues returned no published records. The two payload-privacy checks were marked skipped rather than treating empty results as proof; those field filters are covered in the local PostgreSQL tests.

No provider was falsely verified, property published, message sent to a real user, service dispatched or payment submitted. End-to-end booking transitions, private-photo upload/isolation and realtime event delivery still require a separate staging project with qualified synthetic fixtures. Production backups, restore drills, outbound notification delivery and abuse-limit configuration have not been certified by this pass.

This is partial hosted acceptance, not a production-readiness sign-off. Machine-readable results are in ignored `.scratch/hosted-acceptance-current.json`; browser-check metadata is in ignored `.scratch/live-admin-browser.json`.
