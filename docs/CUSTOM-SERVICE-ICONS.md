# Custom service icons

Implemented and deployed on **4 December 2026**.

## Admin workflow

Open https://0brocker-admin.vercel.app/#/services and sign in as a live administrator.

1. In **Upload custom icon**, enter an icon name and choose a PNG or WebP up to 2 MB.
2. Check the preview and click **Upload icon**. This adds it to the shared library and selects it for the current form.
3. Create or edit the service and click **Create service** or **Save service** to apply the icon. Uploading alone does not change an existing service.
4. Choose that image from **Uploaded icons** for any other service. Choose a built-in icon or **Category default** to stop using the uploaded icon on a particular service.

The library retains uploaded icons for reuse. Images are public artwork; do not upload identity documents or private photographs. A custom water-drop icon was added during live verification and is available for reuse. No existing service was reassigned during verification.

## Implementation

- The browser checks the input type/size and converts the image into a transparent, aspect-preserving 128 × 128 PNG. The original file and its filename are not uploaded to Storage.
- `service-icon-upload` authenticates with Supabase Auth and checks the server-controlled administrator role. Browser input cannot grant that role.
- The server independently validates PNG structure, CRCs, dimensions and bounded decompression; rejects malformed/oversized/non-image input; removes ancillary metadata; and recompresses only the validated pixel scanlines.
- Only validated PNGs, at most 128 KB, enter the public `service-icons` bucket. Immutable UUID filenames prevent overwriting another icon. Browser uploads/updates/deletes are denied by a restrictive Storage policy, even if a separate permissive policy exists.
- The server-only asset table is readable by administrators for published library entries. Only published assets can be assigned to a service. A service uses either a built-in icon key or a custom asset ID.
- Identical canonical uploads reuse the asset. Failed uploads are cleaned up; a lost publication response preserves an already published asset. Reservations abandoned for over five minutes can be recovered without deleting a successfully published icon.
- The service catalogue exposes the selected asset ID. New app builds construct a URL from the configured backend and UUID; arbitrary URLs are not stored in service definitions. Loading/error states use a bundled icon fallback.
- Offline Preview stores browser sample changes separately from the live library. The phone Preview remains an offline sample app. Its rendering code was updated and installed, but production app distribution/live synchronization remains pending; after that rollout, subsequent icon additions require no app rebuild.

## Deployment

- Applied migration: `20261207000000_custom_service_icons.sql`.
- Supabase function: `service-icon-upload`, project `snvplaeaoxmuimtpxxpn`.
- Promoted Vercel deployment: `dpl_3TiKQqYWFNATiVZ4otApkp8oVx3p`.
- Deployment URL: https://0brocker-admin-chdo0739e-tatneyfrank61-gmailcoms-projects.vercel.app
- Bundle: `index-D-Q5eZ-a.js`.
- Isolated release: ignored `.scratch/custom-service-icons-release-20261204`.
- Encryption/privacy migrations and unfinished Privacy Requests navigation were excluded, as in the prior service release.

The previous built-in-icon admin deployment is `dpl_7ikrEhaq9ihyqVfr6XzyAUJ3T2wR`. Preserve the additive schema and icon objects if rolling back UI. Older admin builds do not support changing a custom-assigned service directly to a built-in icon; the database rejects conflicting sources rather than losing the assignment. Use a forward fix for that workflow.

## Verification

- Full admin/backend suite: 38 tests passed before the final interrupted-upload regression; that additional regression and all five upload-handler tests then passed.
- Browser checks: three passed, covering original icons, PNG upload/reload/reuse/reset, WebP conversion, and invalid/oversized input.
- Deno function type-check passed.
- Shared suite: 150 cases, 149 passed, one opt-in realtime case skipped. Android Preview build and wireless installation passed.
- Live backend checks passed anonymous/non-admin upload rejection, disguised-SVG rejection before storage, browser CORS preflight, library metadata protection and catalogue schema.
- Live administrator browser verification uploaded the water-drop artwork, decoded the publicly served 128 × 128 PNG, confirmed duplicate reuse and library persistence after reload. It was repeated after the recovery fix. Existing services/users were unchanged.
- Live screenshot: ignored `.scratch/custom-icons-live-admin.png`; public asset result: ignored `.scratch/custom-icon-live-result.json`. The screenshot was visually checked.

Source versioning is recorded in Git history; deployment alone does not create a commit or remote source backup. No credentials are included in this document.
