# Settings and account management

Settings is available from the drawer's Account & Security section and from Profile.

- Appearance: device/system, light and dark themes, persisted across restarts.
- Accessibility: extra text sizing on top of the system scale, higher text contrast, reduced automatic carousel motion, and a shortcut to Android accessibility settings.
- Profile: edit first name, last name, date of birth, gender, contact email, phone and saved locations; choose/change/remove a private profile picture. Android validates size/type, re-encodes pixels to remove metadata, and stores Preview images inside the app's private files directory.
- Identity: Uganda NIN format validation, explicit consent, masked display, and pending review. Preview stores the full value encrypted with Android Keystore and only the last four characters in SQLite. A NIN is not proof of identity; no automatic government verification or self-issued verified badge is provided.
- Verification: existing credential/property verification centre plus live email confirmation code flow.
- Account deletion: password plus typed DELETE confirmation. Preview removes the selected local account and its account-scoped records; fixture reseeding does not recreate a deleted test account. Other accounts and live data are separate.
- Property navigation uses a three-cube wireframe icon inspired by the supplied reference, distinct from Home.

## Live backend

Migration: supabase/migrations/20261210002000_account_settings.sql.
Endpoint: supabase/functions/account-profile (validates the bearer against Supabase Auth itself).

The private profile-photos bucket allows only owner uploads/reads/deletes. NIN ciphertext is AES-256-GCM bound to the authenticated account, using the server-only ACCOUNT_IDENTITY_KEY secret. Clients cannot read the identity table or set verification status. Independently reviewed identity decisions must be made through trusted operator tooling; this change does not connect to NIRA.

Live account closure reauthenticates the current password, queues an erasure review, removes profile pictures, irreversibly soft-deletes the auth account to preserve shared-record foreign keys, and scrubs contact/identity details and private destination records. Shared bookings, transactions and messages require an operator-reviewed retention/erasure decision. The endpoint reports cleanupPending if account access was removed but database cleanup needs operator follow-up. Never test deletion against a real user's account.

Deployment was attempted on 10 December 2026 but the saved Supabase management token returned 401 Invalid access token. No live migration or function was applied during that attempt. The user is refreshing access. Existing live sign-in remains compatible before the additive migration is deployed; new live account actions require the migration/function.

## Validation

JVM account workflow tests cover persistence, account isolation, malformed inputs, private NIN metadata, password checks, deletion, fixture suppression and migration preservation. Backend tests cover authenticated ownership, encrypted NIN payloads, missing encryption configuration, no destructive calls before password confirmation, private storage and service-only deletion. Android compilation passed. Preview on-device appearance checks are recorded with the build handoff.

References used for implementation: [Android scalable content](https://developer.android.com/develop/ui/compose/accessibility/scalable-content), [NIRA Form 7A](https://www.nira.go.ug/media/2022/04/Getfirst-ID-Form-7A.pdf), [Supabase account deletion](https://supabase.com/docs/reference/javascript/auth-admin-deleteuser).

## Final Preview handoff

Preview build 12 (10 December 2026) includes the final deletion cleanup for owned listings, private booking photo files and unreferenced tour assets. Account ownership tests passed after that change. Core Settings/profile UI was checked on the phone, including theme persistence, switching themes without leaving Settings, largest-text reflow, profile editing, system photo-picker launch/cancellation, and the protected account-deletion dialog. Test preferences were restored to device theme/default text size. No personal identity was submitted or user account deleted during the phone checks. Live deployment still awaits refreshed Supabase access. See SETTINGS-ACCOUNT-RELEASE.json.

## Profile and destination update ? build 13

The Services-blue logo uses a centered white mark. Profile links directly to NIN addition/editing and verification. Contact email is editable independently of the sign-in email. Up to ten named destinations (including Home and Work) can be saved, edited or removed. Each destination stores its address and validated coordinates; coordinates can be captured while at that address or entered explicitly. Save profile commits the location list.

Service requests can choose a saved destination or Use current location. A selected saved destination uses its stored coordinates even when the phone is elsewhere or GPS is unavailable. Invalid saved coordinates cannot silently fall back to the phone position. Tests cover these routing cases, field validation and account-scoped deletion. The full JVM suite passed: 169 passed, one skipped.

Live persistence additionally requires supabase/migrations/20261210003000_personal_profiles.sql, alongside the account-settings migration/function. Both remain pending refreshed Supabase access.

## Live backend update: 15 December 2026

Deployed privacy-controls dependency `20261205000000` and account migrations `20261210002000` / `20261210003000` to the existing hosted project after a successful rollback-only schema rehearsal. The account-profile function is ACTIVE (version 1); the server-only identity encryption secret is configured. Account deletion now conditionally revokes chat devices when that independent schema exists. The encrypted-chat migration was not deployed.

All seven account/privacy tables have RLS; anonymous and invalid-token function calls return 401. Hosted rollback-only role tests passed profile roundtrip/isolation, denied direct identity access and client deletion, blocked draft marketing opt-in, server cleanup without chat tables and erasure queue creation. Synthetic Auth users were confirmed absent after rollback. No real NIN was submitted or real account deleted.

See [release evidence](SETTINGS-BACKEND-RELEASE.json). This supersedes earlier credential-blocked account deployment status. Device acceptance of live profile/photo/NIN/account closure remains outstanding. Privacy notice and operational fulfilment remain incomplete; verification-extract deployment/consent checks are separate pending work. No new APK was distributed.
