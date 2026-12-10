# Hive tours and Destinations rollout

Backend deployed on 10 December 2026 to Supabase project `snvplaeaoxmuimtpxxpn`. The account-screen and plum/gold branding changes were pushed in commit `09f51e8` on `feature/v1-owner-marketplace`.

## Deployment scope

Applied exactly these migrations, recording their SQL and versions in `supabase_migrations.schema_migrations` in the same transaction:

- `20261209000000_property_virtual_tours.sql`
- `20261209001000_property_tour_uploads.sql`
- `20261210000000_hive_arrival.sql`

The pending encrypted-chat and privacy migrations were excluded. Existing service migrations remain applied. There was no existing staging project or database branch; isolated PostgreSQL regression tests ran first, followed by a compatibility rehearsal on the hosted schema inside a transaction that rolled back. The successful deployment then used a separate transaction, an advisory lock, dependency guards, and lock/statement timeouts. A failure before commit would roll back the entire change.

After commit, retain the additive schema and private media; recover from a defect with a reviewed forward fix rather than dropping user data. No Supabase plan change or new paid project was created.

## Verified

- Shared JVM tests, Android APK build and Kotlin web compilation passed.
- Isolated database tests passed destination validation, owner/visitor isolation, invitation expiry/revocation, verified publication and tour upload/attachment rules.
- Hosted role tests passed owner/stranger/guest isolation, upload reservation and confirmation, valid invitation reads, invalid-token rejection, revocation and expiry. All synthetic Auth users, routes, invitations, asset reservations and storage metadata were rolled back; their absence was checked afterwards.
- Public HTTP checks returned 200 for the invitation RPC and public catalogue, and 401 for anonymous private-table reads and authenticated-only operations.
- The `property-tours` bucket is private, with PNG/JPEG/GLB MIME restrictions and a 30 MB bucket limit. The asset confirmation function separately enforces 10 MB panoramas.
- Existing property/provider catalogue health checks passed. There were zero published properties and two verification applications before and after this release, so a real published listing/tour remains a separate acceptance check.
- Mobile browser tests passed panorama room switching, zoom/reset, GLB rendering, native manifest injection, CSP and external model-resource rejection.
- Invitation page and plum/gold CSS are live at `https://0brocker-admin.vercel.app/arrival.html`. Package-bound Android links and invalid-code handling passed.
- Samsung SM-A805F login/signup UI checks passed screen switching, password Show/Hide, keyboard layout and Android Back. Test input was removed; no hosted account or email was created by this UI check.
- Device testing exposed an account-action callback that retained the signed-out state after login. Navigation now reads the current sign-in state through `rememberUpdatedState`. The rebuilt APK was installed and the logout/sign-in/immediate-destination-creation regression passed.
- The phone passed all four destination setup screens, empty-route save prevention, Android Back, Keep editing and Discard changes. The synthetic draft was discarded without saving a destination.
- All three `ArrivalArSmokeTest` cases passed on the phone: actual GLES camera/route shader compilation, deterministic destination-specific markers, and ARCore acceptance of the generated 20 cm starting image. These checks do not involve a physical route walkthrough.

## Remaining device acceptance

The installed `com.homeapp.preview` app is an offline test workspace. Its local invitations remain same-device only even though the hosted backend is now deployed. Cross-device testing requires live-configured clients and real sessions.

One physical phone is available. A second-device invitation walkthrough, actual camera-based route recording, a printed 20 cm marker, tracking-loss recovery, and outdoor Cloud authorization/localization accuracy still need field verification. The user explicitly deferred the physical walk test on 10 December. Passing SQL or shader checks does not establish navigation accuracy. Production outdoor AR authorization is separate from the configured Preview/debug OAuth client.

No Play Store listing or verified HTTPS App Links association was added. The invitation page still requires the installed app and intentionally has no nonexistent store link.
