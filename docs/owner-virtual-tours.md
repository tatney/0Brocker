# Owner virtual tours

Owners can now attach hosted tours, upload panoramic room photos, or upload a self-contained GLB model under **Post a Property > Upload your property tour** and **My Listings > Add / Manage virtual tour**.

## Direct uploads

- Up to eight equirectangular JPEG/PNG room panoramas: exactly 2:1, 1024�8192 pixels wide, at most 10 MB per image. These are captured panoramas, not ordinary listing photos automatically converted to 3D.
- Alternatively, one GLB 2.0 model up to 30 MB, with embedded textures/buffers. Required compression extensions and external model resources are unsupported. Models must be optimized for mobile; the viewer enforces a 3-million-vertex limit and device texture limits.
- Android and web support file selection and uploaded-tour viewing. Desktop/iOS retain hosted-link support and show an availability notice for direct uploads/viewing.
- Room labels and order are editable. Owners can preview files, remove them from the tour, or replace them by removing and selecting another file. Save is disabled during selection/upload and with invalid labels.
- Room panoramas and a model cannot be mixed in one tour. A hosted tour link can remain as an alternative.

The full-screen viewer offers room buttons, Next room, drag/pinch, zoom, reset, retry, and Back. Model viewing supports orbit, zoom and pan; it does not infer rooms or generate a walkthrough from an arbitrary model. Native Back returns to listing details. Web opens a dedicated same-origin page; browser Back returns to the app.

## Persistence and privacy

Hosted uploads use the private property-tours bucket, server-generated random paths, per-owner upload reservations, storage MIME/size limits, confirmed-file checks, owner-only attachment, and existing verified publication rules. Both the hosted link and uploaded media save atomically. Guests can request signed media URLs only while the file is attached to an active published listing. A file detached from all listings becomes private again, although already-issued signed URLs remain valid for up to one hour.

Removing a file detaches it from the tour; it does not physically purge storage. Unattached and cancelled draft uploads are retained privately. Production operations should periodically remove unreferenced files after checking property and verification-draft references.

The Preview app stores file data in a separate local SQLite cache; draft/property JSON stores only small local references. Browser navigation uses IndexedDB to hand large preview manifests to the viewer, and clears the handoff after reading. Hosted clients pass short-lived signed URLs instead. No service-role key is shipped to clients, and no native JavaScript bridge is exposed to tour content.

Device validation checks image signatures/dimensions and GLB headers/JSON. The server checks identity, confirmed object metadata, MIME and size, but does not scan or independently parse uploaded binaries. The viewer rejects unsupported model resources and displays loading errors rather than substituting a demo. Owners are responsible for uploading media of the actual listing.

## Hosted links

Supported HTTPS hosts: my.matterport.com, kuula.co, tours.cloudpano.com. Owners paste a public share URL, preview it, then save. The app validates format, not provider availability or the tour's accuracy.

## Rollout and maintenance

Apply **20261209000000_property_virtual_tours.sql**, then **20261209001000_property_tour_uploads.sql** before releasing the live client. Both migrations were deployed on 10 December 2026. Isolated regression tests, hosted compatibility rehearsal, role-isolation checks and public API checks passed; see [rollout evidence](HIVE-DESTINATIONS-ROLLOUT.md). Actual owner upload/viewing on a published live listing remains an acceptance check. The second migration creates the private bucket and policies. Local migrations 9�11 preserve existing listings and add media metadata and the local cache.

Edit webApp/src/webMain/resources/property-tour.html, then run **node scripts/sync-uploaded-tour.mjs**. This regenerates content-security hashes and the Android document. The Three.js modules are pinned to 0.180.0 and require internet access. The original illustrative demo remains separate.

Validation covers URL restrictions, file sizes/formats/dimensions, external GLB rejection, labelled-media serialization, publication payloads, private-draft and owner isolation, guest publication access, atomic saves, removal/withdrawal, panorama room navigation, GLB rendering, CSP, and native manifest injection.
