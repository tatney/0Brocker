# Hive Arrival � Android AR pilot

Destinations is available from the Home screen and menu. It is independent of property listings: any signed-in user can create a destination. Visitors can follow an invitation without an account.

## Included

- Named private destinations, written access/landmark instructions, and up to 40 foreground GPS approach points.
- Actual ARCore camera rendering and world-locked indoor floor arrows, not a compass overlay presented as precision AR.
- Indoor route recording against a destination-specific, feature-rich starting image. Export the image, print the complete square exactly 20 cm wide, and keep it fixed at the start. Both creator and visitor scan the same image. Points are placed on detected horizontal floor surfaces, labelled, and capped at 100 metres from the reference.
- Map fallback and manual point progression. The map connects the creator-supplied GPS points; it is not automatic turn-by-turn road routing or a surveyed accessibility route.
- Invitations expiring after 1 hour, 24 hours or 7 days; revoke-all and destination deletion. Editing a route updates future invitation reads.
- A private landing page that requires Hive to view directions, with a package-bound Android app link and a copyable invitation code. No address or instructions are exposed in the landing HTML. The token is carried in the URL fragment to avoid sending it in the page request.

## Outdoor AR pilot configured for Preview

The user authorized outdoor AR testing and accepted the Google terms. The Hive account now owns project `hive-destinations-ar`, with ARCore API verified enabled and an Android OAuth client registered for the Preview package/debug signing certificate. Keyless authorization uses no embedded API key. See [outdoor AR setup](OUTDOOR-AR-SETUP.md) for the verified configuration and pilot build settings. Default builds remain opt-in; production authorization and real device localization still need validation. No billing subscription was started. Outdoor map and written guidance work without Cloud authorization.

If enabled later, validate ARCore API access, device support and VPS/localization coverage at each pilot location. Beacons remain hidden when horizontal accuracy is worse than 8 m, yaw uncertainty is worse than 15 degrees, or tracking is unavailable. Current beacon height is approximate and is not terrain-resolved. Outdoor AR has not been field certified.

## Platform and privacy

AR recording/viewing, location capture and marker export currently require Android. ARCore is optional, so unsupported phones can still use the app and the map/written route. Camera permission is requested only for AR; precise location is requested only for point capture or configured outdoor AR. Camera frames are not recorded by Hive. The application stops camera sessions/location capture when backgrounded. Geospatial use, when enabled, requires the Google data-processing acknowledgement.

Private route payloads are never added to the property catalogue. Hosted routes and invitation rows are owner-scoped by RLS; only a valid, high-entropy invitation token permits an anonymous route read. Tokens are stored as hashes on the backend. Revocation/expiry stops future reads; it cannot erase directions already read or copied by a visitor. Preview tokens are stored locally and work only on the same device.

## Rollout status and remaining work

- The destination migration was deployed on 10 December 2026 after isolated database tests and a rollback-only hosted compatibility rehearsal. Hosted role-isolation and invitation expiry/revocation checks passed. See [rollout evidence](HIVE-DESTINATIONS-ROLLOUT.md). A two-device field test remains pending.
- Deploy admin/public/arrival.html, arrival.js, arrival.css and arrival-config.json to the configured HTTPS host. Current invitation URLs use the existing 0brocker-admin.vercel.app host; no Hive domain was purchased or configured. The landing page and matching plum/gold CSS are deployed; mobile link checks passed.
- Once the live Android app is published, set androidStoreUrl in arrival-config.json. The private-testing page intentionally does not point at a nonexistent Play listing. There is no automatic deferred-install handoff: reopen the original link or paste the code after installation.
- Add verified HTTPS App Links/signing association for public launch. The current Android package-bound intent links avoid generic custom-scheme app selection on the landing page.
- Print/test a marker and physically walk a recorded route with a second device, including floor/lighting changes, tracking loss, reopening, expiry and revocation. Bench and shader tests are not field-navigation validation.
- Complete iOS AR/platform integration separately. No iOS AR implementation or store readiness is claimed.
- Billing and Regular/Premium entitlement gates are not implemented by this feature; no fees are charged.

## Validation

Common tests cover route serialization/defaults, coordinate/size bounds, distance math and invite parsing. Isolated PostgreSQL tests cover anonymous isolation, owner separation, opaque-token access, expiry, revocation, editing and deletion. Browser tests cover app-required links and repeated/malformed invitations. Android instrumentation tests cover actual GLES camera/route shader compilation, deterministic markers and ARCore image-database acceptance when services/permission are available. Record actual device results separately from compilation.


Device evidence: the Samsung SM-A805F passed all three ArrivalArSmokeTest cases: real GLES camera/route shader compilation, repeatable destination-specific markers, and ARCore accepting the generated 20 cm starting image. The app-required invitation opened Hive Arrival without signing in. Shared route tests and isolated backend invitation tests passed. Actual camera-based route recording, a physical walkthrough, and a second-device arrival remain field checks.


## Destinations interface and distance clarification

The visible feature is now called **Destinations**, with the description **Guide visitors from a certain point to your precise location**. Existing route identifiers and invitation URLs remain compatible. The page separates saved places from invitation entry; expiry selection appears only when sharing. Creation uses grouped steps and a persistent Save action.

Outdoor map routes currently have no fixed kilometre cap, with up to 40 recorded GPS points. A recipient can open a destination from any distance; this does not mean the app supplies automatic long-distance road navigation. Indoor AR has a true 100 m radius from its starting marker, up to 40 points; the client, recorder and deployed backend enforce the same radius. This is a pilot range limit, not a guaranteed accuracy figure. Longer indoor routes would need additional reference markers/relocalization, which is not implemented.

Current data use is destination storage, rendering the host-recorded path, AR alignment and invitation authorization. There is no background visitor tracking or new aggregate-analytics collection. Reusing a place for bookings or collecting aggregated product metrics are future product options, not implemented behavior.

## Guided destination creation

Creation and editing now use four screens: Place details, Outdoor approach, Indoor AR, and Test and save. Each screen includes examples, progress, Back/Continue actions and instructions for its task. Outdoor and indoor recording can each be skipped, but saving requires at least one valid route point. Exit asks before discarding changes; Android Back returns through the setup steps. Busy capture/save actions cannot be accidentally abandoned with Back.

The outdoor step explains how to stand still, save named GPS points in walking order and finish at the arrival location. Capture rejects stale, inaccurate, non-finite and out-of-range fixes. The indoor step explains exporting and printing the 20 cm marker, fixing/scanning it, aiming at a detected floor and saving named points.

The final step opens the actual visitor map/AR experience without discarding the unsaved destination. Hosts can confirm a physical walkthrough or save and test later. Sharing includes a Test route action and requires the host to confirm that they walked and checked the directions before creating an invitation. This is a host acknowledgement, not automatic verification of positioning or safe access. The acknowledgement is held only for this screen session, and edits require checking the changed route again. Existing invitation expiry/revocation and private route data formats are unchanged.
