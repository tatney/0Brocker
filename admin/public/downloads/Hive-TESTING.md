# Hive live testing build 52

Download the current APK at https://0brocker-admin.vercel.app/download . Version and checksum are recorded in [Hive-LATEST.json](Hive-LATEST.json).

This Android testing build uses the live Hive backend. It is debug-signed and requires Android 7.0 or newer. Install it as an update to the existing Hive testing app. A signature mismatch needs investigation; do not uninstall or clear data to force installation.

Build 52 adds request budgets, paged property/provider searches and retry backoff. It includes the recent profile, area rollout and fingerprint/PIN payment-screen changes. Real merchant money movement remains unavailable. Broad rollout still requires staging capacity/recovery tests, production signing and operational readiness checks.

The older V1 documents and APK describe a historical offline testing release. Use this guide and the current manifest for build 52.
