# Service names and search keywords

Added an admin Services page for creating and editing service definitions: name, existing category, comma-separated keywords and active status. Deactivation removes a definition from the public dictionary. The database restricts mutations to trusted admins; guests receive active definitions through a public RPC. Demo changes stay in browser storage.

Service search uses whole words and phrases, case-insensitively. The longest matching phrase wins; equally specific categories can both match. Definitions map to providers by category, not to a claim that every provider performs a particular specialist task. Provider qualification, availability, coverage and rating filters still apply. Unrecognized queries retain provider name/headline search.

Sixteen starter definitions include electricity/power/socket for Electrical, water/sink/pipe/drain for Plumbing and related terms for the other categories. The app refreshes the live dictionary when loading providers. If the request fails, the last dictionary remains available; a fresh install starts with bundled defaults. Preview uses bundled defaults and does not sync browser demo changes.

Deployment requires applying `20261203000000_service_search_catalogue.sql`, deploying the admin bundle and distributing updated apps. The migration adds a separate table and seeds definitions without approving providers or publishing synthetic records. It has not been applied to the hosted project during this change.

Regression coverage includes keyword phrases and word boundaries, configurable definitions, anonymous catalogue reads, admin-only writes and deactivation. Admin browser coverage creates a definition, reloads it, edits it and deactivates it.

Validation on 3 December: shared JVM suite 143 tests, 142 passed and one skipped; Preview APK build passed and was installed wirelessly. Admin production build, catalogue database authorization test and Services browser workflow passed. The hosted migration and admin deployment remain pending.

Phone checks passed: electricity and power returned Electrical providers; water, sink and pipe returned Plumbing providers. No booking was submitted.

## Service icons — 4 December 2026

The admin creation/edit form now includes a service icon picker, a matching vector preview and an icon column. Seventeen bundled choices cover the supported trades plus a water drop. “Category default” stores `null`, so changing category updates the default without overwriting an explicit icon choice. Each definition owns its icon independently; adding a drain service does not change other plumbing services or category/map symbols.

The additive `20261206000000_service_icons.sql` migration adds nullable `icon_key` with an allowlist constraint. Existing admin-only RLS still controls writes. The public `service_search_catalog` row type includes the field; older clients can ignore it. Unknown future keys and missing fields fall back to a bundled category default in the app. Icons use the existing bundled Unicons artwork plus the app's water-drop glyph; arbitrary URLs/SVG uploads are not accepted.

The service home screen's “Browse services” chips display active catalogue names and their respective icons. Selecting one opens its category's professionals, consistent with the catalogue's category-based matching; this does not certify that every professional performs the named specialty. Offline Preview uses bundled defaults and does not sync browser sample edits.

Database checks passed custom-icon publication, existing-null compatibility, invalid-key rejection and non-admin write isolation. The admin browser workflow passed create/reload/edit/reset-to-default/deactivate. Live rollout requires both the service catalogue and service-icons migrations, updated admin deployment and updated apps; neither migration was deployed as part of this local fix.

Final validation: production admin build passed; shared JVM suite had 149 tests, 148 passed and one opt-in realtime test skipped; Android Preview APK build passed. ADB reported no connected device on 4 December, so this new Preview was not installed. The previous phone installation does not yet contain these icon changes.

Follow-up on 4 December: the user reconnected the Samsung SM-A805F over wireless debugging. Updated Preview installed successfully. Opening Services displayed the new “Browse services” row with labelled Electrical, Plumbing, Cleaning and Painting icon chips; the screenshot was visually checked. Evidence: ignored `.scratch/service-icons-device.png`. Preview remains an offline sample workspace; this does not verify hosted custom-icon synchronization or deploy the production catalogue/admin changes.

Later on 4 December, the user authorized live deployment. Both service migrations were applied and the updated admin promoted to https://0brocker-admin.vercel.app/#/services . Production catalogue and administrator browser checks passed. Encryption/privacy deployment remains separate. See [release evidence and recovery details](SERVICE-CATALOGUE-DEPLOYMENT.md). Android Preview remains offline; production app distribution/synchronization is still pending.

## Custom uploads — later on 4 December

Custom PNG/WebP uploads are now implemented and live, extending the original 17 built-in choices. Administrators can upload, preview and reuse icons across services. `20261207000000_custom_service_icons.sql` and the authenticated `service-icon-upload` function provide a validated image library. App rendering supports custom asset IDs with built-in fallbacks; the updated Preview was installed, while production app distribution remains pending. See [custom icon workflow and verification](CUSTOM-SERVICE-ICONS.md).
