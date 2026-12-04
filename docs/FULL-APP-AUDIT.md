# Full app functional audit — 27 November 2026

Further release-gap implementation and its current deployment limits are recorded in [RELEASE-GAPS-FIX.md](RELEASE-GAPS-FIX.md).

**Verdict: partially functional; not ready for an unrestricted public launch.** This is a broad source, automated-test and Android/hosted inspection, not a claim that every control was exercised on every platform. The current UI styling was retained. The original audit findings below are historical; the follow-up fixes and remaining limits are recorded at the end.

## Evidence and limits

- Current shared JVM suite: 117 cases, 116 passed, one explicitly opt-in live realtime case skipped, zero failures/errors. Android Preview build passed.
- Admin/backend suite: all 26 tests passed, including PostgreSQL permissions, storage policies, verification, request idempotency and completion guard regressions.
- Admin Chromium suite: all 13 tests passed. This suite deliberately runs against sample data, not the hosted database.
- Refreshed hosted acceptance: 23 passed, two catalogue payload checks skipped because no published records exist. Customer, owner, provider and admin QA logins, profile bootstrap, token refresh and cross-role record restrictions passed. Its temporary owner reminder was removed.
- Live catalogues currently have zero properties, zero providers, two pending QA verification applications and no verification evidence. No fictional provider was approved and no real booking, payment or message was submitted.
- Wireless Android Preview walkthrough passed Property, Plans, My Listings, Services, Cart opening/dismissal, Orders, Payments, Wallet and return to Home with stable main destinations. Additional checks opened Inbox Messages, My Activity, My Listings and Gift Cards, then returned Home. No Preview crash entry appeared in the checked crash-buffer tail; this is not a crash-free guarantee for untested journeys.
- Three independent source-review scopes covered property/Home/navigation, services/bookings, and accounts/inbox/workspaces/payments/admin. Findings below are **confirmed source-path defects** unless explicitly described as runtime observations. They are not claims that a real customer suffered these failures.
- iOS, web-client journeys, production restore drills, production load, outbound notifications and a qualified provider's complete live booking/upload/realtime-delivery journey were not verified.

## Confirmed defects, in priority order

| ID | Priority | Trigger and actual outcome | Evidence |
|---|---|---|---|
| F01 | High | Live customer submits a review. The review RPC saves it, then the screen calls the cloud repository's deliberately forbidden status-update method. UI reports failure after success; retry meets the unique-review constraint. | `shared/src/commonMain/kotlin/com/homeapp/features/services/review/ReviewViewModel.kt:67–83`; `data/cloud/CloudRepositories.kt:45,59` |
| F02 | High | A property is approved and published. Bedrooms captured in its draft are omitted from the SQL insert. Land selection submits BUY without LAND asset type; publication defaults can produce a HOUSE instead. | `features/property/PostPropertyViewModel.kt:29,97`; `supabase/migrations/20261012000000_verification_workflow.sql:177` |
| F03 | High | Guest browses nearby providers. Public discovery correctly removes private technician identity, but the map's local qualification filter requires that identity. Guest providers are therefore filtered out even with published catalogue data. Do not fix this by exposing private identity. | `supabase/migrations/20261102000000_guest_discovery.sql:12–21`; `data/cloud/CloudRepositories.kt:20`; `features/services/map/NearbyMatching.kt:11`; `VerificationPolicy.eligible` |
| F04 | Medium | User enables Inbox Unread. Cloud conversation mapping sets unread counts to zero, and `unreadTotal()` returns zero, so the filter cannot show actual unread conversations. | `data/cloud/CloudRepositories.kt:79–85`; `features/chat/ChatListScreen.kt:52` |
| F05 | Medium | Send message A, then type B while its request is pending. The successful A callback clears the current draft, erasing B. | `features/chat/ChatThreadViewModel.kt:46–50`; `ChatThreadScreen.kt:113–128` |
| F06 | Medium | Owner types into management-enquiry and business-record forms. Both share `detail`; editing one edits the other, and saving a record clears the enquiry draft. | `features/marketplace/CloudWorkspaceScreen.kt:78,137,145–147` |
| F07 | Medium | Cart/profile opens a booking form without a location fix. Submit requires location, but the form has no permission/location-request action. Recovery requires returning to the map. | `features/services/booking2/RequestServiceViewModel.kt:70`; `RequestServiceScreen.kt:194–203` |
| F08 | Medium | Booking is created but photo upload fails. User edits address, description or schedule and retries. Existing booking ID is reused and only photos are uploaded, silently discarding those edits. Photo-remove controls also remain active while their handler refuses changes. | `features/services/booking2/RequestServiceViewModel.kt:37,77,100`; `RequestServiceScreen.kt:159` |
| F09 | Medium | User taps Schedule Service. It follows the same route as immediate Request Service, with urgency defaulting to NOW. | `navigation/AppNavHost.kt:270–271`; `features/services/booking2/RequestServiceScreen.kt:56` |
| F10 | Medium | Initial provider fetch fails transiently in the request form. A one-shot `first()` accepts the missing-provider result and does not observe recovery. | `features/services/booking2/RequestServiceViewModel.kt:43` |
| F11 | Medium | Select Owners interested in you. Its branch always chooses the empty state and has no connected result source. | `features/property/PropertyActivityScreen.kt:57–63` |
| F12 | Medium | Contact team on legal, management, relocation or tenant-verification cards opens generic Inbox. It creates no enquiry and selects no support recipient; an empty live inbox leaves no next action. | `features/property/PropertyStorefrontScreen.kt:92–97,176,193,207,221`; `features/shell/AppShell.kt:183` |
| F13 | Medium | Property section's upper Home Services switch opens the service map, while the lower Services tab opens the storefront. Same apparent destination has different behavior. | `features/property/PropertyStorefrontScreen.kt:120`; `features/shell/AppShell.kt:190`; `navigation/AppNavHost.kt:136` |
| F14 | Low/Medium | Admin Bookings displays transition buttons for live rows, but their handler only displays an informational warning. Correctly avoids forging customer evidence, but the buttons do not perform their advertised transition. | `admin/src/pages/Bookings.jsx:49,91–104` |

Paths in the table that start with `features`, `data` or `navigation` are relative to `shared/src/commonMain/kotlin/com/homeapp/`. Line numbers describe the audited checkout and may move after fixes.

## Functionality matrix

| Area | Result | Important qualification |
|---|---|---|
| Authentication/profile bootstrap | Hosted QA checks pass | No user-facing password-reset, confirmation-resend or recovery callback flow exists. Live email delivery itself was not tested. |
| Onboarding/profile/logout | Source-wired; earlier device coverage exists | Full new-account registration was not repeated in production. Caller ID/WhatsApp settings are explanatory placeholders. |
| Home/drawer/main navigation | Android navigation exercised | New Projects currently leads to generic property discovery. No Pencil redesign applied. |
| Property search/details/favourites | Repository and handlers connected | Live published data absent. Publication metadata defect F02. |
| Property map | Partial implementation | `PropertyMapScreen.kt:43` explicitly supplies no live pins; real listing coordinates are not connected. List fallback is available. |
| Property posting/verification | Pending application flow works in hosted QA | Actual independent identity/liveness/title/trade evidence integrations remain deferred; approvals must not be invented. |
| My Listings | Active catalogue path connected | Drafts and Inactive tabs use `emptyList()` (`MyListingsScreen.kt:35`). They are placeholders. |
| Property activity | Saved/contacted paths connected | Owners interested is unimplemented (F11). |
| Services/category/map/profile | Preview navigation and source paths checked | Live guest qualification defect F03; no published live providers. Profile credential rows show hardcoded 'not supplied'. |
| Requests/photos/scheduling | Server rules and local tests pass | Form recovery/intent defects F07–F10; qualified live fixture missing. |
| Quotes/arrival/completion/disputes | Server-side actor rules and new completion guard tested | Full live multi-party booking still unverified. |
| Reviews | Backend authorization passes | App success path is broken in live mode (F01). |
| Inbox/messages | Hosted RPCs/local privacy tests and source wiring exist | F04/F05. Calls unconnected. Cloud message updates poll at roughly eight seconds rather than proving instant delivery. |
| Workspaces/records | Hosted owner/customer/admin isolation passed | F06. Reminders are stored notes and invoices are drafts, not scheduled notifications or collections. |
| Plans | Interest registration connected | Paid subscriptions/entitlements deliberately inactive. |
| Payments/wallet/rewards | Preview simulations; live read paths exist | Real payment mutations deliberately unavailable; no purchase/redemption integration. |
| Notifications | Server-backed in-app notifications exist | Outbound push/email/WhatsApp delivery absent; native event delivery not certified. |
| Technician tracking | Explicitly unconnected | `features/services/tracking/LiveTrackingScreen.kt:18` discloses that live GPS is unavailable. |
| Admin dashboard | 13 sample-mode browser tests pass; hosted admin auth passes | Sample transition tests do not prove live booking actions. F14 applies. |

## Recommended fix sequence

1. Fix F01–F03 and add regressions that cross UI/repository/backend boundaries.
2. Fix draft loss/unread tracking and the shared workspace form state (F04–F06).
3. Make booking-form location, retry and scheduling paths recoverable (F07–F10).
4. Remove, clearly label or implement placeholder tabs and dead-end enquiry actions; correct inconsistent navigation/admin actions.
5. Use a separate staging backend with qualified synthetic fixtures to exercise owner publication, discovery, save/contact, dispatch, photos, quote, customer arrival/completion, review, disputes and event delivery. Include network loss, duplicate submission, expiry and app restart.
6. Verify recovery email links, alert delivery, monitoring, abuse controls and backup restoration before a public launch.

Passing tests is useful evidence, but the unverified live journeys and incomplete integrations prevent an 'everything works' conclusion.

## Follow-up fixes — 27 November 2026

| IDs | Resolution |
|---|---|
| F01 | Review submission uses the cloud review RPC without calling the prohibited generic status setter afterward. Preview retains its local status transition. Regression covers both paths and failed saves. |
| F02 | Property drafts submit asset type, category and bedroom configuration. Publication preserves those fields and validates them; Land selects LAND/BUY. Database and draft regressions cover this. |
| F03 | Guest maps use the public qualification snapshot without requiring private technician identity. Booking eligibility remains strict and server-checked. |
| F04 | Server calculates recipient unread counts using private per-user read cursors. Opening a thread acknowledges only received messages. Cursors are monotonic and clamped to existing messages; guests and other users cannot write them. |
| F05 | Sending clears only the submitted draft revision, preserving text typed while the send is pending. |
| F06 | Management enquiries and business records have independent draft state. |
| F07–F10 | Request form provides location sharing/refresh, locks a saved request during remaining-photo retry, carries Schedule intent into the form, and continues observing provider recovery. |
| F11 | Removed the unsupported owner-interest filter; saved and contacted property paths remain available. |
| F12 | Unsupported service enquiries display an explicit unavailability explanation instead of opening a generic inbox with no recipient. This is an honest fallback, not a new support integration. |
| F13 | Upper Home Services switch and bottom Services destination now open the same storefront. |
| F14 | Live admin rows offer evidence review rather than participant-transition buttons. Demo transitions remain available. |

Draft/Inactive listing tabs are also hidden until those operations have a connected source. These changes retain the current visual design.

Validation: 129 shared JVM cases, 128 passed and one opt-in live realtime case skipped; both Preview and live Android APK builds passed. All 29 backend/admin tests and 13 Chromium sample-mode browser tests passed. The chat permission regression additionally recreates Supabase's default anonymous function grants and verifies explicit denial.

Post-deployment hosted acceptance: 27 checks passed, two catalogue payload checks skipped because no published records exist. All three QA roles can access their own conversation RPC; anonymous execution is denied. Both APKs were installed successfully on the wireless Android device. Remote migration history matches the local set.

Updated-device checks passed Property, Plans, My Listings, Services, Orders, Payments, Wallet and return Home without submitting an order or payment. After the final placeholder cleanup, My Listings showed its published-listing summary and no Drafts/Inactive controls. Both final APK installations succeeded.

Deployed forward migrations: `20261128000000_property_publication_fields.sql`, `20261128001000_conversation_read_tracking.sql`, and `20261128002000_private_chat_rpc_permissions.sql`. The last explicitly removes Supabase's possible direct anonymous grants; a hosted check caught this even though anonymous calls already returned no records. Existing listings/evidence were not rewritten, no provider was approved, and no real customer message or booking was created.

Rollback approach: revert the app build first if required. Keep the additive read-cursor table and its private grants; do not drop customer read state. Any publication-function rollback must be a new forward migration restoring the prior function definition after reviewing compatibility with newly submitted drafts. Do not edit deployed migration files or reverse published listing metadata.

Remaining work includes payments, account-recovery links, outbound alerts, live property map coordinates and technician tracking. Qualified end-to-end booking/publication/upload/review and realtime delivery still need an isolated staging fixture. Empty live catalogues prevent claiming those journeys passed.
