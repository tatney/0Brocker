# Hive build 52 deployment

Published on 17 December 2026 from source `2b6b94f` on `feature/v1-owner-marketplace`.

- [Download build 52](https://0brocker-admin.vercel.app/download)
- [GitHub testing release](https://github.com/tatney/0Brocker/releases/tag/hive-live-build-52)
- [Admin](https://0brocker-admin.vercel.app)
- [Deployment/checksum evidence](BUILD-52-DEPLOYMENT.json)

The public APK was downloaded and its complete SHA-256 matched the archived and phone-installed build. All 18 admin browser tests passed; hosted desktop/mobile login, security headers and absence of unauthenticated private database requests were verified. The staged deployment preserved the existing admin runtime bundle while adding the current download manifest and redirect. The hardening migrations and server functions were already deployed and live discovery checks passed again.

This is a debug-signed live testing release. Merchant money movement and the remaining [production-readiness gates](PRODUCTION-HARDENING-2026-12-17.md) are not implied complete. The scheduled health workflow is on the feature branch, so default-branch merge and repository configuration remain necessary for scheduled operation.

For web recovery, re-promote previous Vercel deployment `dpl_HJGkjz1bXfJDjawaCpcE73EMbY7F`; the current deployment is `dpl_6p6q8rsjYJumUdJvG5MPodgMZW62`. Preserve additive database schema and use reviewed forward fixes. Do not uninstall the phone app or clear user data to force a rollback; publish a compatible correction with a higher Android version code.
