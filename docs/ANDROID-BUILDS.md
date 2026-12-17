# Android build history

Create each distributable build from the project root:

    node scripts/build-apk.mjs preview "Describe the changes"

Use live-qa or live instead of preview for hosted accounts. These builds are debug-signed; this command does not create a production-signed release.

The script reserves an increasing Android versionCode in android-version.properties and assigns a dated versionName using Africa/Nairobi. Failed builds consume their number. The counter covers all channels; application IDs and data remain separate. Android Settings > Apps > Hive shows the installed version.

Successful builds append notes, version, channel, source commit, dirty state and SHA-256 to android-builds.json. APKs and manifests stay in apk/archive/YYYY-MM-DD-build-N-channel/. Existing archives are never overwritten. apk/Hive-preview.apk remains the latest Preview shortcut. Direct Gradle builds reuse the current version and do not create a history entry; use the script for every distributed build.

Archives include source.patch against the recorded commit and copies of non-ignored untracked files present before building. Ignored files, dependencies, credentials and signing keys are excluded. Back up apk/archive separately: APK binaries are excluded from Git. Keep the counter and history in source control with their corresponding changes.

Verify the checksum and channel before restoring an APK. Android normally refuses lower version codes; rebuild an archived source snapshot with a higher number where possible. Older code may be incompatible with newer local database schemas. Never uninstall or clear app data automatically to force a downgrade.

History starts with the first tracked build. Earlier overwritten APKs cannot be assigned reliable release dates or recreated from current files. A date such as 2026-12-12 appears only when a build is actually made on that date.
