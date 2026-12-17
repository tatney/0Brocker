# Area rollout and private 3D releases

Implemented December 17, 2026. No real launch area is seeded. The country-centred admin map is only a starting viewport.

## Operations

Open **Admin → Launch areas**. Create an area, enter its name, switch the map to drawing, and click around its streets. Drag vertices to correct the outline; undo, clear, or import a single GeoJSON Polygon without holes. Coordinates use longitude then latitude. The backend rejects crossed, degenerate, repeated, oversized and invalid boundaries. Boundaries include their edges.

Draft areas are private. Preparing areas describe intended coverage without claiming a launch date. Pilot and live areas can accept new bookings only for enabled capabilities. Paused areas accept no new bookings. Each property/service capability has its own preparing, pilot, live or paused status; omitted capabilities are not offered.

**Enable coverage enforcement** only after preparing the first pilot/live area and checking real inventory. Until then, existing discovery behaves as before. Disabling area restrictions restores the previous unrestricted-by-area discovery, rather than pausing all services. Pause individual areas to stop their new requests.

Listings require owner-submitted precise coordinates in their verification draft to be associated with a launch area. Public pins remain rounded. Listings without a suitable submitted coordinate are hidden once enforcement is enabled; update/verify their location before launch. Existing verification and provider-radius eligibility still apply. Destination coordinates, not the customer's current physical position or selected browsing area, determine whether a booking is permitted. A database trigger guards insert paths and destination edits. Existing booking status updates remain possible.

Overlapping boundaries permit a capability if any covering area has it available. Public status prefers live, then pilot, then preparing. Drafts never grant public coverage. Map and catalogue reads fail visibly on connection errors; the booking server remains authoritative. Local preview has no live rollout controls.

## Interest and notifications

Authenticated users explicitly subscribe to an area and capability. They may request an unlisted town by name, and cancel the preference. No device coordinates are saved in interest records. Admin sees aggregated demand and can link an unlisted name to an announced area. The next applicable LIVE transition or linkage generates a durable in-app notification. Global rollout must be enabled. Each account receives at most one notification per area/capability, including repeated saves/relaunches. Pilot does not send a launch alert. Email and push delivery adapters are not included.

## 3D protection

Scene releases have independent capture boundaries and INTERNAL/PILOT/PUBLIC stages. The global 3D switch defaults off. INTERNAL and PILOT access requires admin or an explicitly assigned tester; tester grants expire within 90 days. PILOT/PUBLIC require review plus an uploaded tileset.json manifest. PUBLIC is guest-readable only while the global switch is on. No model manifests or child assets are readable through the private storage bucket without the matching server permission. Direct table reads are denied. Uploads are restricted to admins and internal releases.

Keep files under neighbourhood-scenes/<scene UUID>/, with relative asset references and tileset.json at the folder root. Future viewers must authenticate individual private asset requests. Do not expose service-role keys or use long-lived signed URLs that would outlive revocation.

This change supplies rollout administration and storage access controls. It does **not** supply captured neighbourhood imagery, a photogrammetry processing pipeline, building/unit grouping, or a neighbourhood 3D renderer. No public 3D entry point is exposed by this release. Those remain separate implementation work before the 3D experience can be released.

## Validation

- PostgreSQL/PGlite integration tests exercise actual migrations, role restrictions, invalid/edge polygons, overlapping capability decisions, opt-in/opt-out and deduplication, direct listing RLS, server booking guards, and 3D storage visibility.
- Admin Playwright checks editable polygon import, undo, default draft state, non-mutating preview, and a 390px layout without horizontal overflow. Tile requests are stubbed in automation.
- Android compilation and JVM regressions cover the app integrations. No outdoor GPS or on-device 3D performance claim is made.
- OSM tiles in the admin editor use normal browser caching, visible attribution and the standard tile endpoint; no prefetch/offline downloader. Policy: https://operations.osmfoundation.org/policies/tiles/

## Files

Migrations: supabase/migrations/20261217000000_area_rollout.sql and 20261217001000_area_provider_reach.sql.
Admin: admin/src/pages/LaunchAreas.jsx and components/BoundaryEditor.jsx.
App: shared/src/commonMain/kotlin/com/homeapp/features/coverage/.

## Release record

Both migrations deployed December 17, 2026. Live verification confirmed zero launch areas, coverage enforcement off, scene access off, six private tables with RLS, and anonymous admin RPC denial. Existing catalogue counts were unchanged.

Admin deployed to https://0brocker-admin.vercel.app/#/launch-areas.
Android build 46: apk/archive/2026-12-17-build-46-live/Hive-live-2026-12-17-build-46.apk.
SHA-256: 2e472642d7f5b45ef61d3114746bd150fd048d7be5ebda8248f481cf1a098d73.
No phone was connected during this release; the installer is prepared but not installed.

49 admin tests passed with test concurrency limited to 1 after a parallel run exhausted memory.
Android JVM suite: 200 tests, 199 passed, 1 skipped; Android compilation and APK assembly passed.
Admin boundary editor Playwright test passed on desktop and 390px widths.
