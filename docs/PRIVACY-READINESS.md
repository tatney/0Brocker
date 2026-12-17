# Privacy and permissions readiness

Updated 3 December 2026. This records implemented controls and remaining work; it does not certify legal compliance.

## Operator information

The user confirmed **Uganda** as the operating country. No registered business name is available. The responsible individual's or entity's identity is pending. The user deferred the privacy contact email. Do not invent either field, substitute a vendor's contact, or publish a complete-notice/compliance claim.

An individual can be a data controller. Uganda's Data Protection and Privacy Act and PDPO registration requirements must be considered in addition to GDPR where it applies. Registration, legal basis, international transfers and retention are operator decisions; adding an app screen does not complete them.

## Implemented locally

- Privacy centre accessible before sign-in and from Profile. Uganda is displayed; operator identity/contact remain explicitly pending.
- Separate user-triggered microphone and approximate-location explanations, Android runtime permission handling and links to system settings. Backgrounding stops microphone transport and location updates. Camera, contacts, phone logs, broad file access and background location are not requested.
- Android image selection uses the system picker. Re-encoding removes embedded GPS, device and other EXIF metadata while retaining orientation. Exports use the user-selected document destination without broad storage access.
- Optional document AI and marketing default off. Draft notices cannot grant consent. Withdrawals are recorded; reviewers cannot substitute their own checkbox for the applicant's permission before sending evidence to OpenAI.
- Owner-scoped data export and rights-request queue, with row-level access controls. Access, portability, rectification, erasure, restriction and objection can be requested. A request does not perform erasure or immediately restrict all processing. Admin review cannot falsely mark a request fulfilled.
- One-calendar-month response dates are tracked as a GDPR workflow target. Applicable Ugandan deadlines and any permitted extensions need operator review.

These controls are local until the privacy migration and updated clients/functions are deployed. Existing installations do not gain them automatically.

## Verification

PostgreSQL regression coverage checks anonymous denial, owner isolation, export isolation, draft consent rejection, withdrawal audit records, request idempotency and reviewer authorization (including null input rejection). The five privacy/verification-extract tests passed. Android instrumentation on a Samsung SM-A805F (Android 11) passed protected-key persistence and removal of GPS/device image metadata. Admin production build and the shared JVM suite passed. The updated Uganda-notice Android Preview build also passed.

The updated Preview APK was installed on the connected test phone. Opening **Sign in → Privacy** displayed the Uganda draft notice before authentication. Evidence: ignored `.scratch/privacy-uganda-device.png`. No production-app data was changed or privacy request submitted during this smoke check.

## Required before public release

1. Supply the accountable operator's identity and privacy email. Complete the purpose-by-purpose notice, legal bases, public/private data descriptions, recipients, complaints route and retention periods.
2. Complete applicable Uganda PDPO registration and assess GDPR territorial scope, including any representative requirement.
3. Review processor contracts and actual hosting regions for Supabase, LiveKit, maps/routing and optional AI. Establish lawful transfer safeguards for data leaving Uganda and, where applicable, the EEA.
4. Implement and verify actual rights-request fulfilment: identity verification, secure complete exports, deletion/anonymisation across database and storage, restriction/objection enforcement, justified retention exceptions and backup expiry. The current queue alone does not fulfil these rights.
5. Set and operate retention/deletion schedules, breach handling, access reviews and a processing inventory. Assess whether a DPIA or DPO is required for the intended processing.
6. Deploy additive privacy changes in a coordinated release and test live authorization. Independently review the encryption implementation; finish the ratchet upgrade and two-party testing before broad release.

## Primary references

- Uganda PDPO registration guidance: https://pdpo.go.ug/media/2022/01/20102021105143-Registration_Classification_and_Guidance_Notes.pdf
- Uganda regulations: https://pdpo.go.ug/media/2022/03/Data_Protection_and_Privacy_Regulations-2021.pdf
- Uganda regulator and complaint services: https://pdpo.go.ug/services/
- GDPR lawful processing: https://www.edpb.europa.eu/sme/be-compliant/process-personal-data-lawfully_en
- Data-subject rights: https://www.edpb.europa.eu/sme/be-compliant/respect-individuals-rights_en
- Android runtime permissions: https://developer.android.com/training/permissions/requesting
