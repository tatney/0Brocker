# Release gap implementation — 27 November 2026

Status as of 30 November 2026: location backend deployed, updated live APK built, custom SMTP setup pending; not a production sign-off.

## Implemented locally

- Sign-in exposes Forgot password and email confirmation/resend. Supabase recovery accepts a one-time email code or the original copied verification link and uses a temporary recovery session; it never replaces the current app session. Links must match the configured project, HTTPS, verification path and expected purpose. The app consumes the hash without following redirects or accepting access tokens from a URL. The temporary session is revoked after password update. Confirmation returns the user to sign-in. Offline Preview does not pretend to send mail.
- Recovery and signup email templates contain the one-time code. `scripts/configure-auth-email.mjs --apply` deploys only those templates and subjects when `SUPABASE_ACCESS_TOKEN` and `SUPABASE_PROJECT_REF` are supplied. No emails are sent by that deployment script.
- Property posting can explicitly attach the device's current position while at the property. Publication rounds public pins to two decimal places; absent coordinates remain absent. Guest and signed-in maps consume the published pins, preserving list fallback.
- Assigned technicians can opt into location sharing from their job view. Only the assigned technician writes it; only that technician and the booking customer can read it. The server expires fixes after two minutes, rejects invalid coordinates, and clears the fix at arrival or any other non-travel stage. Only one current fix is retained, not a route history. App backgrounding stops native updates; leaving the sharing view revokes the fix. Approximate platform permission limits accuracy.
- `scripts/production-health.mjs` checks public discovery availability, timing and private-field exclusions without logging records or credentials. A manual GitHub Actions workflow is included; configure its named secrets before use. No scheduled monitor or alert recipient is configured yet.

## Validation and deployment state

The shared tests and Preview Android build pass after adding recovery regressions: 132 cases, 131 passed, one opt-in live realtime case skipped, no failures/errors. Those tests verify the temporary recovery token boundary, failed-code rejection and confirmation behavior. No real recovery email has been sent or delivered in this work. The public endpoint health check also passed; its empty catalogue responses do not prove populated payload privacy or full booking functionality.

The backend regression exercises tracking authorization, anonymous/private access, stop-sharing, NaN rejection, expiry and clearing at arrival. Its initial run passed those checks, then caught a missing guest-property coordinate field. That public allowlist was corrected. The user approved the rerun on 30 November: all 29 backend/admin tests passed. Shared validation remains 131 passed and one skipped; the live Android APK build also passed. No new APK from this implementation has been installed on the phone.

The user supplied working project access on 30 November. `20261129000000_location_sharing.sql` deployed successfully, and the subsequent dry run confirmed the remote database is up to date. The email-template PATCH was rejected with `entitlement_required`: free-tier projects using the default email provider cannot customize templates without custom SMTP or a plan upgrade. No billing change was made and no email was sent. The user chose custom SMTP; server and sender details/credential configuration remain pending.

The verification-link fallback and its project/purpose/HTTPS rejection tests then passed. Final shared suite: 133 cases, 132 passed, one opt-in live realtime case skipped. Live Android build passed and is exported to `apk/0Brocker-v1.0.0-test-debug.apk`. The phone is neither connected nor discoverable through ADB/mDNS, so this APK has not been installed on it.

Post-deployment hosted acceptance: 33 passed, two skipped. Added hosted checks confirm location RPC availability for all three QA roles, anonymous denial, rejection of an unassigned provider write against a nonexistent booking and denial of raw-table reads. No real location or booking was created by these hosted checks.

Hosted checks repeated on 30 November: 27 passed, two catalogue payload checks skipped due to empty published catalogues. Both public discovery health checks passed. The temporary QA reminder was deleted by the acceptance runner.

Deployed forward migration: `20261129000000_location_sharing.sql`. It adds nullable property pins and an isolated booking-fix table/RPCs; no backfill, account approval, booking creation or payment occurs. Rollback should disable app sharing first and preserve the additive columns/table. Use another forward migration for corrections; do not edit a deployed migration.

## External requirements still open

Hosted inspection found only the existing 0Brocker project, custom SMTP absent, confirmation required, and site URL set to localhost. The new code-based flow avoids that redirect for confirmation/recovery, but reliable delivery still needs production SMTP and an actual delivery test. Built-in mail is not certified for a public launch.

Payment provider/merchant configuration and permission to provision a separate staging project are pending user choices. Do not create a billable project or approve synthetic identities in production. Outbound push/email notification delivery needs its service credentials and sender configuration. Backup restoration, qualified multi-party live booking/upload/review, and realtime delivery remain unverified.

## Required staging and restore checks

1. Provision or identify the separate staging project, apply all forward migrations, and configure its SMTP/storage/realtime. Build the app with staging URL/public key; verify it is not the production project.
2. Create synthetic customer, owner, technician and reviewer accounts only in staging. Record independently simulated evidence in that isolated environment and publish the owner/provider fixtures there.
3. Exercise discovery, pin privacy, booking, private photos, provider acceptance, opt-in location, arrival, quote acceptance/decline, completion, review, cancellation/dispute and duplicate submission. Check delivery from a second device, expiry, network loss, logout and restart.
4. Export staging schema, roles and data to protected backup storage. Restore them into a separate disposable database using the supported Supabase/PostgreSQL restore procedure, then repeat role isolation and catalogue/booking integrity checks. Never run a restore over production for this drill. Record recovery duration and any excluded objects (Auth and Storage require explicit coverage).
5. Set the production health workflow secrets, run it, and configure a scheduled monitor and alert recipient. Confirm a controlled failed check actually reaches the operator before claiming monitoring is active.
