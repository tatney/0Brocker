# Expanded registration and email verification

Updated 15 December 2026.

Signup now collects first name, last name, username, date of birth, sex, preferred towns/areas, email, password and confirmation. Email remains the sign-in/verification address. Names are trimmed; usernames are normalized to lowercase, 3–24 letters/numbers/underscores and unique. Birth date is required, valid and not in the future. Sex offers Female, Male, Other and Prefer not to say. Users enter one to five preferred areas separated by commas; these are preferences, not geocoded service addresses. Password requires at least eight characters and matching confirmation.

Registration metadata seeds private personal details and an atomic username claim on account creation. The server validates incoming registration independently, allowlists stored fields, preserves claimed usernames during profile edits and removes the registration metadata/claim on completed account closure. Existing installed apps can still register using the previous payload and finish onboarding. A username availability check is advisory; the database uniqueness constraint is authoritative.

The app confirmation/recovery UI and checked-in Hive email templates are prepared for six-digit codes. Numeric confirmation returns the user to sign-in. This release does not enable username-based sign-in.

## Deployment and blocker

`20261215000000_registration_profiles.sql` is deployed. Hosted transaction tests passed registration capture, profile bootstrap and private details retrieval; synthetic accounts were rolled back and confirmed absent.

Supabase rejected the attempted email configuration update with HTTP 400 `entitlement_required`: free-tier projects using the default sender cannot change email templates. No paid plan was enabled and no SMTP provider was configured. Live email configuration remains the default link template with eight-digit underlying OTP length, so the new six-digit code UI must not be treated as an accepted live verification flow. Complete custom SMTP/sender verification (or an explicitly authorized plan upgrade), deploy the code templates and six-digit configuration, then test actual email delivery and confirmation before replacing the main live app.

Current builds: 26 live (prior to the final offline-persistence fix; not installed) and 27 live-QA (final source; debug-signed). Build 27 is archived in `apk/archive/2026-12-15-build-27-live-qa/`. Wireless ADB disconnected before installation; no updated APK was installed. Main phone app remains the previously observed build 24. Do not distribute build 26 as final.

Validation: 174 JVM tests passed, one skipped, zero failures/errors; seven Node account/registration tests passed; Android live-QA APK built. Phone acceptance for the expanded form, new account submission, real delivery, invalid/expired code handling and resend remain pending. No actual email was sent during these tests.

See [deployment evidence](REGISTRATION-RELEASE.json). Configuration reference: [Supabase email templates](https://supabase.com/docs/guides/auth/auth-email-templates).


## Brevo SMTP update: 15 December 2026

Brevo SMTP is configured in Supabase using the verified sender and an SMTP key stored only in ignored local configuration and hosted secrets. Six-digit codes, one-hour expiry and code-only Hive confirmation/recovery templates are deployed and verified by configuration readback. Email confirmation remains mandatory. This supersedes the earlier free-plan template blocker. No delivery test email has been sent yet; inbox delivery and complete phone signup/code acceptance remain pending. The Gmail sender carries Brevo's freemail-domain deliverability recommendation. No paid plan was activated.

Delivery test, 15 December: one user-authorized email with subject `Hive email delivery test` was accepted by Brevo SMTP over verified TLS. This establishes SMTP acceptance, not inbox delivery or end-to-end Supabase code verification. Inbox receipt confirmation remains pending. See EMAIL-DELIVERY-TEST.json.


Sender update, 15 December: Hive <hiveapp.ug@gmail.com> was visibly Verified in Brevo and configured as the Supabase sender. SMTP configuration readback passed. Delivery from this new sender has not yet been tested.


App SMTP handoff, 15 December: live build 28 was installed over build 24 on Samsung SM-A805F, preserving app data. Package manager confirmed version 1.0.0-live.20261215.28. Signup opens with first/last names, username, birth date, sex and preferred areas visible. Supabase readback confirms Brevo SMTP, six-digit OTP and code email template. Real signup, inbox code receipt and successful verification remain pending user entry.


Build 29, 15 December: added a calendar/date-input selector with year selection and future dates disabled; new signup sex choices are Male/Female in client and deployed server validation. Use current location invokes the existing consent/permission flow, waits for a recent device fix and reverse-geocodes a town/area with Android Geocoder off the UI thread. Only the area name is copied to registration preferences. Manual entry remains available on denied permission, timeout or unavailable geocoding. JVM tests and Android build passed. Build 29 installed on Samsung; date dialog, exact two-choice sex menu and current-location consent prompt verified. Consent was left to the user; successful location resolution remains unverified. No registration or personal details were submitted.


Location fix, build 30: phone inspection confirmed approximate permission granted and device location enabled. The previous signup wait began before consent and rejected cached fixes older than one minute, while Android accepted them up to five minutes. Lookup now waits for consent before its 60-second acquisition deadline, accepts fixes up to five minutes old, reports actual denial/provider errors and subscribes to available permitted providers instead of only network. Regression tests cover delayed consent, two-minute cached fixes and denial reasons; shared JVM tests and Android build passed. Build 30 installed successfully on Samsung, version and launch confirmed. Successful physical device area lookup still needs a retry after consent.

## Call backend isolation: build 31, 15 December 2026

Live calls are disabled by default through `CloudRuntime.voiceCallsEnabled`; enabling requires an explicit coordinated release. Call history makes no RPC while disabled, call start fails locally with an availability message, and the call button is hidden. Call polling also requires a completed onboarding session and foreground state. Call-history errors no longer write to app-wide error state. The global banner is suppressed before onboarding and shows a dismissible generic refresh message afterward; detailed action errors remain local.

Shared JVM tests and Android compilation/build passed, including a regression asserting disabled calls do not access the network or overwrite unrelated errors. Build 31 installed on Samsung; package manager verified version 1.0.0-live.20261215.31 and app launch passed with no backend banner. App reopened at welcome; signed-in onboarding completion has not been re-tested. No chat/call database migration was deployed.

## Profile picture display fix: build 33, 15 December 2026

The reported failed upload had already created both the private stored photo and its owner profile reference. Live auth profile refresh omitted photo/identity presentation fields, so Profile continued showing initials. Cloud refresh now reads owner-only account details and generates a signed photo URL; reopening Profile refreshes photo access. URL-generation failure does not fail login or expose raw private paths. Existing photo data and private Storage policies were preserved.

Shared JVM tests and Android compilation passed, including restoration/removal and signing-failure regression coverage. Build 32 contained the loader but missed the session wiring; it was not accepted as fixed. Build 33 connects the actual session refresh. Package manager confirmed installation of 1.0.0-live.20261215.33. The existing user's uploaded image was visibly rendered in Profile and the drawer on the Samsung phone, including a screenshot inspection, without another upload. No personal photo or signed URL was added to Git. Fresh upload/replacement/removal on the phone was not exercised during this verification.
