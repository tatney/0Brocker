# Map providers and service icon setup

OpenStreetMap is the default basemap. The application operator chooses the basemap through deployment configuration; customer maps do not expose provider switching. Mapbox is an optional configured basemap and requires a public `pk.` access token. Valhalla provides driving routes and travel estimates, not raster tiles or live technician tracking.

## Public configuration

Android reads these environment variables or Gradle properties. The existing local settings loader also reads them from the ignored `admin/.env.local` file. Non-`VITE_` names are not exposed in the admin frontend.

- `MAP_BASEMAP_PROVIDER`: operator-controlled build setting, `OPENSTREETMAP` (default) or `MAPBOX`. Changing it requires a new app build; no admin-dashboard switch is implemented. A Mapbox selection without a public token fails validation.
- `MAPBOX_PUBLIC_TOKEN`: optional public Mapbox token. Secret `sk.` tokens are rejected.
- `MAPBOX_STYLE`: optional `owner/style` identifier; default `mapbox/streets-v12`.
- `VALHALLA_BASE_URL`: HTTPS Valhalla endpoint; default development endpoint `https://valhalla1.openstreetmap.de`.

Other platforms can configure `MapProviders.configure(MapProviderConfig(...))` before constructing the app. The common implementation defaults to OpenStreetMap and the development Valhalla endpoint.

For production, provision a Valhalla deployment or an appropriate hosted agreement and configure its endpoint. The public FOSSGIS demo is best effort; its operators ask published applications to identify themselves and contact them before public deployment. Requests include `X-Client-Id: 0brocker-mobile`. No third-party account, paid subscription or production hosting is created by this integration.

## Behavior

Basemap selection comes from platform bootstrap configuration. The customer-facing selector has been removed from shared discovery maps. Panning, pinch zoom, user recentering and map/list switching retain the viewport. Result filtering and provider selection do not automatically snap a user-controlled map back to a location.

Road routes are requested explicitly on a service card. Results are cancelled when the selected provider or location changes. Geometry uses the same camera projection as pins and tiles; distance and time are labelled as driving estimates. Provider qualification, actual-location coverage and booking eligibility remain authoritative.

Property coordinates are not present in the current property data model. Preview pins remain explicitly illustrative; hosted listings without coordinates do not receive invented locations. Property details show the supplied address and a link to property-map search.

Mapbox/OSM attribution stays visible. Only visible tiles are requested and normal responses remain cached. Network/provider failures offer retry and retain List view.

## Icons

The user selected available free options because no licensed 3D pack was available. This implementation uses official IconScout **Unicons vector assets**, not scraped premium 3D previews or generated lookalikes. Original SVGs and their IconScout Simple License are in `assets/unicons`. Compose paths are generated in `IconScoutIcons.kt`; admin SVGs are in `admin/public/icons`.

Service/category and navigation icons use these bundled assets. Service shortcuts use compact colored glyphs and small labels. The official Mapbox attribution logo is retained in `assets/mapbox-attribution-logo.svg` and the Compose icon file.

Sources:
- https://github.com/Iconscout/unicons
- https://raw.githubusercontent.com/Iconscout/unicons/master/LICENSE
- https://docs.mapbox.com/api/maps/static-tiles/
- https://docs.mapbox.com/help/dive-deeper/attribution/
- https://operations.osmfoundation.org/policies/tiles/
- https://valhalla.github.io/valhalla/api/route/api-reference/

## Admin dashboard

New pages cover property-enquiry metadata, workspace leads/meetings, plan interest and provider map coverage. Existing moderation, wallet, booking and verification controls remain in place. The dashboard uses the app's Jakarta typeface and restrained rose, teal, purple and gold accents. Provider maps use real stored coordinates, with samples explicitly labelled in demo mode.

Deploy `supabase/migrations/20261030000000_admin_feature_visibility.sql` through the normal database migration process before expecting admin reads of other users' workspace records. It adds SELECT policies only and does not permit admins to write owner records or impersonate customers. The migration is tested locally; this task does not deploy it or publish the dashboard.
## Services map redesign - 11 December 2026

Reference: user-supplied ride-hailing map screenshots. Services now uses a map-first screen with floating menu and list/recenter controls, compact service-object markers, and a draggable bottom sheet containing service search, category/rating/price filters, selected provider details and booking/route actions. Nearby eligible providers can appear without typing; location, qualification, availability and coverage checks still apply. Preview samples stay explicitly labelled and are never inserted into the live catalogue.

The existing OSM raster basemap is retained. This reproduces the interaction/layout rather than Google cartography; native vector map migration and paid hosting are separate work. Attribution and recenter controls track sheet height to remain above it. Service safety opens guidance and access to existing bookings, not an invented emergency-response service. No Google account, API key or billing was enabled.

Google pricing checked on 11 December 2026: standard Maps SDK listed with unlimited free usage, with billing required for SDK access. Places/search, routes and other SKUs have separate limits/prices. OSM data is open, but public tile servers have usage limits and no SLA; production hosting/routing readiness remains outstanding as documented above. Sources: https://developers.google.com/maps/billing-and-pricing/pricing and https://developers.google.com/maps/documentation/android-sdk/usage-and-billing and https://operations.osmfoundation.org/policies/tiles/.

Validation: JVM suite 170 passed, one skipped; Android live builds 18 and 19 passed. Build 18 was installed on Samsung SM_A805F and checked as a guest: live OSM tiles loaded, collapsed/expanded sheet rendered, service search/clear and map/list switch worked, and attribution stayed visible above the sheet. The empty live catalogue was not populated with samples. Build 19 adds closer street zoom and contrast corrections found during inspection. Final installation check is recorded in SERVICES-MAP-RELEASE.json.

## Service chips and view-switch clarity - build 20

User requested Google Maps-style icon chips directly above service search. Replaced the active All category dropdown with a horizontally scrollable row covering all service categories; selected chip is highlighted and choosing a chip clears a conflicting search query. The top-right provider-list switch now includes the List/Map label alongside its icon; the top-left hamburger remains navigation. Increased collapsed-sheet height to keep the chips and search visible.

Android live build 20 compiled successfully, was installed wirelessly on Samsung SM_A805F, and the chip placement, Cleaning selection and horizontal scrolling were checked. Screenshots: .scratch/settings-qa/build20-service-chips.png, build20-cleaning-selected.png and build20-chips-scrolled.png. This UI-only change did not require new unit tests; the earlier map matching/eligibility suite remains the baseline.

## Single menu, grouped More services and provider results - build 23

User requested one navigation hamburger on the right, an improved menu UI, and a More entry after a few service options. The map now has a single top-right hamburger opening a full-height right-side panel with Explore and Your account sections, icons, selected Services state, close and Return to map controls. The former corner list button is removed.

Quick chips show common services and any selected additional category first. The pinned More chip opens a separate grouped service screen, with section tabs and two-column category buttons. All 16 specific service categories are covered; Show all services clears category filtering. Choosing a category clears a conflicting search and returns to the map. Expand/Collapse controls the map sheet independently of More.

View providers is in the bottom-sheet filters and opens a dedicated results page with visible Map/back controls and Android back handling. Eligibility and live-data rules are unchanged. The map camera remains in its view-model viewport when returning.

Validation: JVM UI compilation passed; Android live builds 21, 22 and 23 passed. Phone checks on Samsung SM_A805F covered the single right menu, larger navigation panel, grouped screen, Home projects tab and Painting selection returning to the map. Build 22 corrected selected group-tab contrast. No new unit tests were added for these UI-only changes; earlier map eligibility tests remain the baseline. Final build 23 installation/result-page checks are recorded in SERVICES-MAP-RELEASE.json.

## Compact service cards and operator-only basemaps - build 24

User requested smaller service cards, More as the final scrolling card after ten service options, and removal of the basemap option below the navigation menu. Both quick chips and grouped category pills now use compact 36dp visible surfaces, 12sp labels and 16dp icons, within minimum 48dp touch areas. The map row contains ten service categories followed by More in the same horizontal scroll container; More is not pinned. Extra categories remain available through More, and the active category is named in the map heading.

The basemap dropdown is removed from the shared map canvas, including Property maps. Attribution remains visible. MapProviders no longer exposes a consumer select action; its selected provider is derived from MapProviderConfig. Android reads MAP_BASEMAP_PROVIDER from the existing operator configuration loader. This provides deployment control, not a new remote administrator dashboard setting, and requires rebuilding to change providers. No live database/admin deployment or paid map subscription is introduced.
