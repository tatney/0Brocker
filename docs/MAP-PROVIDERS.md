# Map providers and service icon setup

OpenStreetMap is the default basemap. Mapbox is an optional alternate basemap; it requires a public `pk.` access token. Valhalla provides driving routes and travel estimates, not raster tiles or live technician tracking.

## Public configuration

Android reads these environment variables or Gradle properties. The existing local settings loader also reads them from the ignored `admin/.env.local` file. Non-`VITE_` names are not exposed in the admin frontend.

- `MAPBOX_PUBLIC_TOKEN`: optional public Mapbox token. Secret `sk.` tokens are rejected.
- `MAPBOX_STYLE`: optional `owner/style` identifier; default `mapbox/streets-v12`.
- `VALHALLA_BASE_URL`: HTTPS Valhalla endpoint; default development endpoint `https://valhalla1.openstreetmap.de`.

Other platforms can configure `MapProviders.configure(MapProviderConfig(...))` before constructing the app. The common implementation defaults to OpenStreetMap and the development Valhalla endpoint.

For production, provision a Valhalla deployment or an appropriate hosted agreement and configure its endpoint. The public FOSSGIS demo is best effort; its operators ask published applications to identify themselves and contact them before public deployment. Requests include `X-Client-Id: 0brocker-mobile`. No third-party account, paid subscription or production hosting is created by this integration.

## Behavior

The map selector keeps the same projected camera when changing basemaps. Panning, pinch zoom, user recentering and map/list switching retain the viewport. Result filtering and provider selection do not automatically snap a user-controlled map back to a location.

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