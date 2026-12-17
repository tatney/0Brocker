# Stitch UI implementation and visual review

The first pass adapted the existing UI too loosely. The current implementation uses rendered screenshots of the supplied HTML as its visual reference. The source contains 15 page designs.

## Reference-driven corrections

- Bundled the exact Plus Jakarta Sans font used by the designs, with its OFL license in `assets/PlusJakartaSans-OFL.txt`.
- Rebuilt Home: compact percent-logo header, 1 STOP badge, crimson skyline card, dark brown listing/project cards, indigo micro-service panel, lifestyle cards and teal payment banner.
- Rebuilt Services: segmented category navigation, dotted purple gradient, amber campaign treatment, floating search, overlapping 4-by-2 colored icon tiles and horizontal service offers. Removed the unrelated photo-heavy catalogue layout.
- Rebuilt Activity for both cloud and offline workspaces: account row, count tabs, amber activity panel, direct inquiries, image-led property cards and service-order cards. Existing role-specific forms remain available under Workspace tools.
- Rebuilt Property discovery with the compact search/segment/filter composition, owner posting panel and image-led listing cards. Kept the existing budget calculator, rent receipt and price-guide tools accessible below the results.
- Rebuilt Plans with the red header, 2-by-2 role choices, Residential/Commercial selectors, comparison section and fixed bottom action. Existing interest registration remains the only subscription-related operation.
- Rebuilt My Listings with the beige city illustration, overlapping white Rent/Sale panel, help strip, filters and mint empty state.
- Added the separate navy-and-gold rewards wallet layout, Gift Cards/My Rewards/0Bcash tabs, search, category filters and two-column voucher cards in the offline preview.
- Updated Property Details with a large rounded image area, brokerage badge, four-column specification panel, feature chips and contact dock.
- Updated the splash with the supplied dark plum/gold visual direction, lanterns and warm lighting. Session restoration and routing remain intact.
- Reduced navigation density to the source proportions, added section-specific Activity/Plans/Listings navigation, aligned cool page backgrounds and made primary/outlined actions follow their section accent.
- Added a distinct Inbox Messages page with Chat/Call/Feedback tabs, owner/pro filters, query and unread filtering, and safe local sample threads in the offline preview.
- Added separate Property Map and Home Services Map pages with source-style floating search/filter controls, colored selectable pins, result cards, list modes, pan/zoom/recenter and explicit tile-connection feedback.
- Added the persistent festive Welcome page with Explore Home Services and Skip actions. It can also be reopened from Account & Security.
- Added a separate My Activity page for Leads and Meetings & Feedback. It observes saved properties, conversations and viewing records rather than reusing the Workspace screen.
- Rebuilt the account/service drawer with the pink profile header, quick account links, painting feature, expandable service grid and navigation accordions.
- Connected Rent/Sale posting entry points, Commercial/Residential plan selection and a three-column Free/Future Plans comparison.

## Data-dependent differences

Layout, hierarchy, typography, gradients and component proportions follow the references. Content uses actual account data and the app's UGX currency.

- Ownership/verification badges, counts, prices and booking statuses are not copied from the HTML's sample claims.
- The supplied property image is bundled for offline sample listings and visibly labelled "Sample image". Hosted listings without photo data keep a neutral illustration.
- Offline voucher cards are labelled as a sample catalogue. They cannot be purchased or redeemed. The hosted app shows an empty catalogue until voucher inventory exists.
- Future memberships remain inactive. No discount, verification, arrival guarantee or premium checkout is implied by decorative UI.
- The offline Property Map uses explicitly labelled illustrative sample coordinates. Hosted property pins require actual coordinate data; its List view remains available. Service pins use provider coordinates and retain location/eligibility checks. Map tiles require a working connection.
- Native status/navigation bars replace the HTML's simulated phone chrome. The offline-test banner remains visible.

## Validation

The final rebuilt UI passed 102 JVM tests with zero failures/errors and the Android preview build. `git diff --check` passed. The final preview was installed with app data retained. Emulator verification confirmed the complete posting button is visible, Wallet tabs change content, and no preview-app crash was recorded.

Emulator checks exercised Home, Services, Property, Activity tabs, property opening/saving, Plans role and property-type selection, the comparison action, and My Listings navigation. Rendered references and device screenshots are in the ignored `.scratch/stitch-ui` folder (`reference-*.png` and `matched-*.png`).

The preview APK is exported to `apk/0Brocker-home-preview.apk`. Installation uses `adb install -r` on the separate `com.homeapp.preview` package and retains its app data. Hosted account operations and iOS are outside this Android visual check.
## Access to the previously missing pages

| Page | Entry point in 0Brocker Preview |
| --- | --- |
| OBROCKER Inbox | Header Messages, or menu → Inbox |
| Property listings | Property tab, or menu → Property Listings → Browse listings |
| Property map | Property search map button, or menu → Property Listings → Property Map |
| Home Services map | Menu → My Services → Home Services Map |
| Welcome/onboarding | Menu → Account & Security → Welcome & Onboarding; also used for new sessions |
| My Listings & Property Posting | Property → My Listings; Rent/Sale starts the matching listing type |
| My Activity – Leads & Meetings | Property → My Activity, or menu shortcut |
| Tenant & Owner Plans Comparison | Property → Plans, choose role/type, then Show Plans |
| Account & Service Drawer | Header menu button; scroll to additional navigation groups |

The requested pages are distinct implementations with connected routes. The workspace dashboard remains separate from property leads/meetings. The menu can scroll and each navigation group expands to expose its destinations.

The additional Android walkthrough opened Inbox and its sample owner thread, property Map/List, both Activity tabs, My Listings and Sale posting, the drawer, service Map/List, Welcome and Skip, and the plans route. Device captures use `complete-*.png` in `.scratch/stitch-ui`. Preview sample interactions do not send messages, publish listings or purchase plans.
Final-build checks also confirmed Commercial Plans preselection, the comparison table, property-map zoom/recenter, the service Map/List toggle and provider-profile navigation. Service street tiles loaded successfully. The shared tile loader now identifies 0Brocker in its User-Agent header after endpoint diagnostics showed unidentified requests could be blocked. No preview crash was present in the Android crash buffer.

Property-map tile loading remained unavailable in the final emulator capture; its explicit fallback message, sample pins, selected listing card and List view remain usable. Service-map tiles did load. Hosted property-map markers still need actual listing coordinates. Preview was returned to Home after verification.

## Functional audit – 30 October 2026

Implemented corrections:
- Map loading now evaluates only the visible viewport. One failed tile cannot prematurely mark the whole map as failed, and offscreen successes cannot hide a current failure.
- Added manual tile retry, a slow-loading recovery action after 15 seconds, identified request cache keys, and fresh network requests when the user retries.
- Property sample pins retain their locations when filters change; selection moves to a valid result after filtering. These remain labelled illustrative coordinates.
- Corrected map header offsets, clipping and cumulative pinch zoom. Selecting a service provider no longer changes the camera's initial center.
- Removed duplicate padding above service results. Replaced the service map's non-persistent Save Search flag with an actual Clear filters action.
- Property enquiry metadata now flows through the repositories into Inbox and Leads. Owner filters use the listing relationship instead of matching display names; service conversations are excluded from property Contacted results.
- Welcome returns to the existing main screen, and tapping My Orders on the orders page no longer stacks another copy.
- Missing property details show an unavailable state with a return action. Repeated owner-contact taps are guarded, and signed-out contact attempts show an explanation.

Validation: the final Android preview build and all 106 JVM tests passed, with zero failures/errors. Four new tile-state regression cases cover partial failure, viewport changes and retry recovery. The preview owner-enquiry repository test also checks its property relationship.

The emulator property walkthrough passed Map/List filtering, saving a listing, opening an owner enquiry without sending a message, Contacted results and the Inbox owner filter. This used offline Preview data. No hosted message, payment, listing publication or production booking was submitted.

Remaining product work: property records do not yet carry latitude/longitude, so hosted property pins require a coordinated schema, repository and posting-flow change. External map-tile availability is still connection/provider dependent; fallback and recovery controls remain necessary. Real hosted account journeys and iOS have not been verified by this audit.
Final installed-build service checks passed Map/List switching, visible provider rows, Available filtering, Clear filters and provider-profile opening. The final APK was installed with data retained. Both maps can still encounter tile-provider/network failures; this audit does not claim the external tile-loading issue is eliminated.

## Map providers, icon and admin alignment

See `docs/MAP-PROVIDERS.md` for public configuration, provider limits, licensing and deployment steps.

- OpenStreetMap is the working default basemap; the same viewport can switch to Mapbox when a public token is configured. No Mapbox account or token was supplied, so the Mapbox choice is visibly unavailable until configured.
- Valhalla route requests use real provider/user coordinates and return driving estimates and projected road geometry. A public Kampala sample request returned HTTP 200 with a valid 2.329 km route and 120 geometry points.
- Camera changes from user gestures survive result updates, provider selection and Map/List changes. Basemap changes retain the same projection/camera. Route calculation is explicit and cancels stale requests.
- Replaced the animated property radar with a supplied-address panel and navigation to property-map search. Coordinates are never inferred from an address label.
- Bundled official free IconScout Unicons service/navigation SVGs and their license. These are vector icons, selected as the available free option because the user has no licensed 3D pack. Compact service shortcuts now use small glyphs and labels with restrained colour gradients; navigation icons distinguish Property, Listings, Activity, Plans and Orders.
- Admin has Enquiries, Leads & activity, Plan interest and Map coverage pages, overview links, real provider-coordinate maps, app typography and updated accents. New admin visibility is SELECT-only and covered by local PostgreSQL/RLS tests. No production dashboard or database deployment is performed automatically.

The updated admin passed all 26 unit/database checks and all 13 Chromium browser checks, including new-page navigation, hash refresh, return navigation and the existing mobile-width checks.
Final build verification: 109 JVM cases, zero failures/errors, with one explicit live-realtime fixture test skipped because no live test fixture was configured. Android Preview and the admin production bundle built successfully. The final APK includes the IconScout license. The new admin pages also passed an additional mobile-width/navigation check, including actual provider map selection and external-map fallback UI.

The installed preview rendered the compact IconScout service tiles and refined navigation. Emulator interaction confirmed that a panned service-map viewport survives Map/List switching, and the provider menu correctly exposes OpenStreetMap with Mapbox disabled until configured. Visual captures are in the ignored .scratch/stitch-ui/audit-*.png files. The initial test-script selector mismatch was a PowerShell Unicode decoding issue; the app's provider menu itself opened normally.

## Video carousels, Property services and onboarding — 2 November 2026

- Reviewed the supplied `del.mp4`, including its rotating Home headline, horizontal home-service rail, service hero and offer carousel. Home now rotates through property, services and payments headlines while preserving the existing tile layout. Its service rail, the Services hero/offers and the Property plan rails support automatic advance and manual swiping.
- The shared carousel pauses during touch/drag and while its lifecycle is in the background. Each rail has an explicit pause/play control and page count. Autoplay uses the platform accessibility timeout recommendation. It moves only horizontal content, leaving the user's vertical scroll position alone.
- Added the screenshot-inspired Property sections: moving, assisted plans, rental/sale legal enquiries, tenant verification enquiries, tools, overseas-owner support, payment tiles, property management, financial shortcuts, rent-budget calculation, corporate relocation and help. The discovery page initially shows three listings with a View all action, keeping the additional services reachable. Search continues to show all matching results.
- Plan cards open existing plans, moving opens the moving category, payment shortcuts open Payments, tools open the existing working dialogs, and service enquiries offer the existing inbox/contact route. These are entry points into available flows; legal fulfilment, overseas property management and corporate relocation are not newly provisioned backend services. No refund, round-the-clock support or valuation guarantee is claimed.
- Replaced the single festive welcome page with five swipeable introduction screens: company logo/tagline, finding property, home services, payments and workspace management. Back, Continue, Skip and Sign in are connected; completion returns an authenticated user to Home or opens authentication for a signed-out user. Profile setup after account creation remains separate.
- Refined sign-in with a branded gradient header, a grouped form, persistent field labels, password visibility, keyboard submission, keyboard-aware scrolling and a busy indicator. Existing email/password authentication, account creation, validation and Preview account logic are retained. Sample credentials are not shown in cloud-mode account creation.

Validation: the Android Preview build passed. The shared JVM suite reported 109 cases: 108 passed, zero failures/errors and one live-fixture test skipped. Installed `com.homeapp.preview` with data retained. Emulator checks passed all five introduction screens, backward/forward navigation, completion, password visibility, account-creation navigation and Preview sign-in. Property checks opened legal enquiry, receipt, rent-budget and relocation dialogs and visually verified payment/management sections. Both Home carousels stayed unchanged when paused beyond their autoplay interval; manual swiping worked while paused and automatic advance resumed after Play. No Preview application crash was found in the checked crash buffer. The emulator was returned to Home.

Local visual evidence is under `.scratch/stitch-ui/audit-onboarding-*.png`, `audit-refreshed-sign-in.png`, `audit-property-*.png`, `audit-service-hero-carousel.png` and `audit-verified-home-carousels.png`. Tests used offline sample accounts; hosted authentication, payments and service fulfilment were not exercised. The updated APK is `apk/0Brocker-home-preview.apk`.

## Follow-up usability pass — 2 November 2026

- Automatic carousel movement now waits for `settledPage`. Changing `currentPage` at the midpoint of a slide no longer cancels that animation. The manual pause preference is saveable across supported state restoration.
- Observes Compose's platform [MotionDurationScale](https://developer.android.com/reference/kotlin/androidx/compose/ui/MotionDurationScale). When system animations are disabled, autoplay stops, the counter says "Swipe to explore", and manual swiping remains available. A live preference change cancels or restarts the autoplay timer.
- Email fields use the keyboard's Next action to focus the password. Password Done hides the keyboard and runs existing sign-in/sign-up validation. Account creation also shows a busy label. "Create account" appears before Preview-only test account controls.
- Added compact onboarding artwork and typography based on the available page height. At 320 × 640 dp the welcome tagline and description remain visible above the fixed navigation controls; all five pages retain vertical scrolling for larger text or shorter available space.

Validation: the final Android Preview build and JVM checks passed (108 passed, one opt-in live fixture skipped, zero failures/errors). On the 320 × 640 dp emulator, disabling system animation stopped carousel advance beyond an autoplay interval; manual swipe remained functional, and enabling animations resumed automatic advance without restarting the app. Visually checked all five compact introduction screens. Verified email Next focuses the password and password Done displays the existing minimum-length validation without making an authentication request. Account-creation navigation passed. Local captures use `audit-compact-*.png` and `audit-reduced-motion-small-home.png` in `.scratch/stitch-ui`.

The updated Preview APK was installed with app data retained. Preview sign-in passed and the app was returned to Home. Emulator size was restored to 1080 × 2400 and its animation preference returned to the original default. No Preview crash was present in the checked crash buffer.
