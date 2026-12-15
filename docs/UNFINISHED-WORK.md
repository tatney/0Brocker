# Unfinished work

Last reconciled: 4 December 2026. This is the consolidated checklist of known outstanding work from the current implementation and feature notes. It is not a new exhaustive code or production audit. Older feature documents preserve historical evidence; this file distinguishes local work from production rollout. No credentials belong in this log.

## Update: 10 December 2026

Hive account and destination branding is committed and pushed (`09f51e8`). Tour and Destinations backend migrations are deployed and hosted permission checks passed. The invitation webpage is live. See [rollout evidence and remaining field tests](HIVE-DESTINATIONS-ROLLOUT.md). The 4 December checklist below remains historical context; this update does not complete its unrelated chat, privacy, payment, notification or iOS work.

## Current changes

| Work | Current state | Remaining work |
| --- | --- | --- |
| Service keyword search and admin service creation | Live database migration and admin deployment completed on 4 December; production catalogue/admin checks passed | Distribute updated production apps and verify live catalogue edits reach the app |
| Service icon selection and custom uploads | Live database/admin/function deployment completed on 4 December: 17 built-ins plus a reusable PNG/WebP upload library, preview, service-level selection and category defaults. Actual upload/reload/reuse verified; updated offline Preview installed on Samsung phone | Distribute production app and verify live custom-icon synchronization; subsequent uploads then require no app rebuild |
| Initial encrypted chat | Local signed HPKE implementation and tests pass; no forward secrecy | Finish stronger protocol integration, review security, test two accounts/devices, coordinate migration and app release |
| Stronger chat protocol | Native vodozemac adapter handshake/reply/replay test passes | Integrate Android JNI, protected atomic account/session storage, prekey publication/claiming, retry/outbox handling and readable history; test restart, concurrency, tampering, rotation and revocation |
| Encrypted chat/call schema | `20261204000000_encrypted_chat_and_calls.sql` prepared and locally tested; not deployed | Validate in isolated staging and coordinate client rollout. This migration disables old plaintext sends |
| LiveKit server configuration | Dedicated key saved in ignored local configuration and Supabase secrets; voice-token function deployed; read-only hosted authorization/configuration checks pass | Validate an actual authorized two-party call and unauthorized joins against deployed schema |
| Android foreground calls | Local UI/media integration and builds pass; Preview Call tab checked | Test ringing, answer/decline, both audio directions, mute, speaker, reconnect, hang-up and expiry with two devices/accounts |
| Privacy centre and Android permissions | Implemented; Uganda confirmed; Preview build installed and notice checked before sign-in; key-storage/photo-metadata device tests pass | Deploy coordinated client/admin/privacy backend changes and verify live authorization |
| Privacy backend | `20261205000000_privacy_controls.sql` and verification applicant-consent check locally tested | Deploy migration and updated verification-extract function; verify live denial without applicant consent |
| Controller identity | No registered business name available; responsible person/entity not identified | Supply accountable operator name. Do not invent it |
| Privacy email | Explicitly deferred by user | Supply when ready; keep notice draft meanwhile |
| Privacy compliance operations | Draft notice, off-by-default optional processing and rights-request queue implemented | Complete legal bases, retention/deletion schedules, actual request fulfilment, restriction/objection enforcement, processor/transfer review, applicable Uganda PDPO registration and GDPR scope review. No compliance certification claimed |
| Production rollout | Production app left unchanged; Preview contains local changes | Complete staging and coordinated deployment, then production acceptance checks |

## Requested features: tenant management and rent payments - 10 December 2026

| Feature | Current state | Remaining work |
| --- | --- | --- |
| RENT-01: Owner tenant and rent management | Requested; not implemented | Tenancies linked to units, lease/deposit/rent schedules, balances/arrears, statements, reminders and tenant maintenance requests |
| RENT-02: Tenant-to-owner payments and automatic receipts | Requested; not implemented; live payment collection inactive | Connect payment-provider settlement to owner accounts, confirm transactions server-side, update rent ledger and generate traceable receipts for both parties; handle partial payments, failures, reversals and reconciliation |

See [scope, acceptance criteria, dependencies and open decisions](TENANCY-AND-RENT-FEATURES.md). These are future implementation items, not active paid features or a separate Owner APK release.

## Requested features: pricing, service integrity and badges - 10 December 2026

| Feature | Current state | Remaining work |
| --- | --- | --- |
| PRICE-01: Pricing and three-month trials | User decisions logged; inactive | 10% provider commission, UGX 240,000/property/year listings, USD 3/week or 10/month or 60/year search; define premium/trial boundaries and implement billing |
| JOB-01: Completion evidence and commission safeguards | Requested; design proposed | Arrival/quote/completion records, disputed non-service claims, commission settlement, fair provider visibility restrictions and appeals |
| TRUST-01: Earned provider badges | Requested and discussed; not implemented | Separate identity/trade verification from reliability, attribute cancellations fairly, define thresholds, notices, appeals and badge recovery |

See [confirmed decisions, proposed designs and acceptance criteria](PRICING-SERVICE-TRUST-FEATURES.md). These commercial decisions replace conflicting earlier flat-fee proposals; they do not activate charges or imply the suggested details are all approved.

## Requested feature: trusted materials marketplace - 10 December 2026

| Feature | Current state | Remaining work |
| --- | --- | --- |
| MATERIALS-01: Trusted suppliers and in-app materials quotes | Requested; not implemented | Review partners, organise service-related materials catalogues, build itemised job quotes and customer approval; define stock/pricing, ordering, fulfilment and commission boundaries |

See [scope, phased delivery, acceptance criteria and open decisions](TRUSTED-MATERIALS-MARKETPLACE.md). Ordering/payment integrations are proposed later phases; materials commission and partner fees are not agreed.

## Explicitly deferred

- Background incoming-call notifications/ringing and lock-screen answering.
- Extended call network reliability certification and server-enforced hard media expiry/cleanup.
- Privacy contact email, as requested on 3 December.

Do not mark these complete merely because foreground call controls or a draft notice exist.

## Existing release dependencies

These remain open in earlier release notes; they have not been newly verified during this reconciliation.

- Separate staging project: not available in the current setup; the supplied management token cannot list organizations. Confirm provision/plan/access before creating a project with possible billing effects.
- Custom SMTP: user selected it; server/sender configuration and a real confirmation/recovery delivery test remain pending.
- Payment provider/merchant setup and outbound push/email delivery configuration remain pending.
- Full multi-role hosted booking, upload, quote, completion/review and realtime tests remain unverified; empty published catalogues previously limited payload checks.
- Backup restoration drill, including explicit Auth/Storage coverage, remains unverified.
- Scheduled production monitoring and an alert recipient/delivery test remain pending; a manual health check is not ongoing monitoring.
- iOS, web and desktop secure messaging/calls do not yet have equivalent platform implementations; the current native integration targets Android.
- iOS inspection on 3 December confirmed an Xcode project, shared iPhone/simulator targets and a Compose launch wrapper. The wrapper currently initializes the local database and app only; live backend configuration, Keychain-backed sessions/crypto, native calls, location/photo/export/permission adapters and platform privacy copy still need integration. `Info.plist` has no microphone/location usage descriptions; signing team is blank and bundle identifier remains a placeholder. No successful Xcode build, iPhone test or TestFlight release has been verified. Build/signing verification requires a macOS/Xcode environment.
- Service-only admin release excluded unfinished Privacy Requests navigation in an isolated build. The working-tree admin still contains that pending navigation; coordinate its backend before deploying it. Migration history now includes service-icons version `20261206000000` while encryption/privacy versions remain pending: review out-of-order inclusion explicitly for their later rollout.

## Evidence and detailed notes

- [Encrypted chat and calls](ENCRYPTED-CHAT-AND-CALLS.md)
- [Privacy and permissions readiness](PRIVACY-READINESS.md)
- [Service keyword search](SERVICE-SEARCH-KEYWORDS.md)
- [Live service admin/database deployment evidence](SERVICE-CATALOGUE-DEPLOYMENT.md)
- [Custom icon usage, security and deployment evidence](CUSTOM-SERVICE-ICONS.md)
- [Earlier release gaps and external requirements](RELEASE-GAPS-FIX.md)
- [Hosted acceptance](HOSTED-ACCEPTANCE.md)
- [Full app audit](FULL-APP-AUDIT.md)

## Update convention

For each item, record what remains, its dependency, verification evidence and whether deployment actually happened. Keep user-deferred work distinct from blocked or unimplemented work. Change status only when observed evidence supports it. Git records working-tree changes separately; this checklist does not imply those edits are committed or remotely backed up.

## Source checkpoint: 15 December 2026

Current Android Settings/profile, saved destinations, service-map navigation, shared palette and tracked APK build tooling were validated together before committing the pending source.

- `:shared:jvmTest :androidApp:assembleDebug -PpreviewApp=true --offline --console=plain` succeeded; Gradle reused current task outputs. JVM XML results report 171 passed, one skipped, zero failures/errors.
- Account endpoint and database tests: six passed, zero failures.
- Commit preflight checked 112 candidate files: no secret findings or oversized files. `git diff --check` passed.
- This is a source/build checkpoint, not a new distributed APK or fresh device acceptance. The latest recorded live map acceptance is build 24; version counter 25 is Preview.
- Settings/account migrations and account-profile deployment remain pending according to the release records; hosted deployment was not attempted in this checkpoint. Encryption/privacy rollout, real multi-role acceptance, map hosting readiness and production signing remain outstanding.

## Live backend update: 15 December 2026

Deployed privacy-controls dependency `20261205000000` and account migrations `20261210002000` / `20261210003000` to the existing hosted project after a successful rollback-only schema rehearsal. The account-profile function is ACTIVE (version 1); the server-only identity encryption secret is configured. Account deletion now conditionally revokes chat devices when that independent schema exists. The encrypted-chat migration was not deployed.

All seven account/privacy tables have RLS; anonymous and invalid-token function calls return 401. Hosted rollback-only role tests passed profile roundtrip/isolation, denied direct identity access and client deletion, blocked draft marketing opt-in, server cleanup without chat tables and erasure queue creation. Synthetic Auth users were confirmed absent after rollback. No real NIN was submitted or real account deleted.

See [release evidence](SETTINGS-BACKEND-RELEASE.json). This supersedes earlier credential-blocked account deployment status. Device acceptance of live profile/photo/NIN/account closure remains outstanding. Privacy notice and operational fulfilment remain incomplete; verification-extract deployment/consent checks are separate pending work. No new APK was distributed.

## Expanded signup: 15 December 2026

Requested registration fields, matching password validation, private profile seeding and unique usernames are implemented; registration schema is deployed. JVM/backend checks and live-QA build 27 passed. Numeric email confirmation is prepared but blocked: Supabase rejected template changes on the free plan's default sender. Configure custom SMTP or explicitly authorize a plan change, apply six-digit templates/configuration and verify actual delivery before main-app rollout. Phone disconnected before installing the QA build. See [registration status](REGISTRATION.md).


## Brevo SMTP update: 15 December 2026

Brevo SMTP is configured in Supabase using the verified sender and an SMTP key stored only in ignored local configuration and hosted secrets. Six-digit codes, one-hour expiry and code-only Hive confirmation/recovery templates are deployed and verified by configuration readback. Email confirmation remains mandatory. This supersedes the earlier free-plan template blocker. No delivery test email has been sent yet; inbox delivery and complete phone signup/code acceptance remain pending. The Gmail sender carries Brevo's freemail-domain deliverability recommendation. No paid plan was activated.

15 December, build 31: disabled unreleased live calls and gated foreground call polling on onboarding completion. Call-history errors no longer reach unrelated screens. Build installed and launch checked; signed-in onboarding retry remains pending. Call backend rollout remains separate.

15 December, build 34: Edit Profile now shares the signup birth-date selector, has Male/Female choices and editable unique usernames. Menu uses the saved username and opens Settings first, with Profile inside Settings. Settings/login/signup received the coordinated plum/cream/lavender styling. Build installed; phone and backend username checks recorded in ACCOUNT-UI-REFRESH.md.
