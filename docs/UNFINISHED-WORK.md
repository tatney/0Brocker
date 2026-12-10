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
