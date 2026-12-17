# Live service catalogue and icon release

Deployed and verified on **4 December 2026** following the user's instruction to proceed with live admin/database deployment.

## Live release

- Admin: https://0brocker-admin.vercel.app/#/services
- Supabase project: `snvplaeaoxmuimtpxxpn`.
- Applied migrations: `20261203000000_service_search_catalogue.sql` and `20261206000000_service_icons.sql`.
- Vercel deployment: `dpl_7ikrEhaq9ihyqVfr6XzyAUJ3T2wR`.
- Deployment URL: https://0brocker-admin-1xncwjmzm-tatneyfrank61-gmailcoms-projects.vercel.app
- Promoted bundle: `index-cHTwFEWH.js`.

The existing 16 service definitions are available in the live admin. Administrators can create/edit names, categories, search keywords and a service-specific icon, including resetting to a category default. The public active catalogue includes nullable `icon_key`. Existing clients can ignore that additive field.

## Release scope

An isolated release folder under ignored `.scratch/service-icons-release-20261204` contained the production migration history plus only the two pending service migrations. The dry run named exactly those two, and the final remote history confirmed both applied. Encrypted-chat and privacy migrations remain unapplied.

The admin release copied current admin source/assets and retained the existing API and download assets. Its `App.jsx` excluded the unfinished Privacy Requests import/navigation. The main working-tree admin still contains that unfinished navigation; do not blindly deploy it before coordinating its backend. No privacy or encryption rollout is implied by this release.

The updated Android Preview was already installed and visually checked on the phone. It remains an offline sample workspace and does not synchronize live admin changes. A production Android build/distribution and real app synchronization check remain separate work.

## Verification evidence

- All 33 admin/backend regression tests passed.
- Service browser tests passed create, reload, change icon, reset to category default and deactivate in sample mode.
- Production build passed; candidate HTTP checks through authenticated Vercel CLI confirmed the exact tested bundle and a working test-session API.
- After promotion, public catalogue HTTP access returned active service definitions, the icon field and electrical keyword mappings.
- Anonymous direct-table access was rejected.
- Existing live administrator sign-in succeeded; seeded services, 17 icon choices, preview rendering and edit/cancel/default behavior were verified in the actual production browser.
- The deployed navigation excluded unfinished Privacy Requests.
- No service/user record was created, edited or deleted by the live smoke check. Save/persistence and authorization mutation coverage came from the database/browser regression tests.
- Screenshot: ignored `.scratch/service-icons-live-admin.png`. Read-only checker: ignored `.scratch/service-icons-release-check.mjs`.

## Recovery and future migrations

Previous admin deployment: `dpl_GjGBm86mF2iYpQDos4vnPo9ifxf6`, URL https://0brocker-admin-9u4q54yaq-tatneyfrank61-gmailcoms-projects.vercel.app . Re-promote that deployment if an admin rollback is required. Preserve the additive catalogue schema and records; use a reviewed forward migration for corrections rather than deleting production data or rewriting migration history.

The applied service-icons migration has a higher version than the still-pending encryption/privacy migrations. A later coordinated rollout must explicitly review out-of-order pending migrations and use the appropriate CLI inclusion option after review. Never use a blanket push just to bypass that warning.

No credentials are recorded here. Source versioning is recorded in Git history; deployment alone does not create a commit or remote source backup.

## Subsequent custom-upload release

Later on 4 December, custom uploads were deployed in `dpl_3TiKQqYWFNATiVZ4otApkp8oVx3p`, superseding this admin bundle. The third additive service migration `20261207000000_custom_service_icons.sql` and `service-icon-upload` function are live. See [the current custom-icon release](CUSTOM-SERVICE-ICONS.md) for verification and recovery details.
