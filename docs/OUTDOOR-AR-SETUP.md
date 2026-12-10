# Outdoor AR pilot setup

The Android integration supports Google's recommended keyless authorization. Outdoor AR stays disabled until the Cloud project is configured and the pilot build is explicitly enabled. Local build support alone does not verify Cloud authorization, device support or localization accuracy.

## Configured pilot (9 December 2026)

- Google account: `hiveapp.ug@gmail.com`.
- Project: **Hive Destinations AR**, ID `hive-destinations-ar`, number `374793882422`.
- ARCore API: verified **API Enabled** in Google Cloud Console.
- Google Auth branding: **Hive**, support and developer contact `hiveapp.ug@gmail.com`, external testing mode.
- Android OAuth client: **Hive Preview Android debug**, restricted to `com.homeapp.preview` and the SHA-1 below.
- Client ID: `374793882422-517dqahd6p51dirscocu1j4pg0egplmq.apps.googleusercontent.com`. This is a public identifier, not a client secret; Android ARCore keyless authorization does not require embedding it.
- No API key, service-account private key, billing subscription or other paid resource was created.

The earlier empty `hive-ar-pilot` project belongs to the original account and is not used for this pilot. Credential changes may take five minutes to a few hours to propagate. Actual device authorization and field accuracy are still unverified. Production needs its own package/certificate registration.

Keep the default local flag off; opt in for the pilot build with `-PENABLE_ARRIVAL_OUTDOOR_AR=true -PARCORE_AUTH_MODE=keyless`. This prevents normal builds from implying that the production package is authorized.

## Google Cloud steps

1. Create or select a project in https://console.cloud.google.com/projectcreate (suggested display name: Hive AR Pilot).
2. Enable **ARCore API** (`arcore.googleapis.com`) in that project.
3. Open **APIs & Services > Credentials > Create credentials > OAuth client ID**. Select **Android** and name it **Hive Preview Android debug**.
4. Enter package name `com.homeapp.preview` and this SHA-1, verified from the local preview APK:

   `95:EC:BC:43:79:5C:C8:86:A5:EB:9F:FF:64:D4:E8:A3:45:43:E3:92`

5. Complete any Google-required account/project setup yourself. No client secret, service-account JSON file or API key needs to be sent through chat for Android keyless authorization.

Use a separate Android OAuth client for each actual package/signing certificate combination. Production uses `com.homeapp` and its production/Play App Signing certificate, not the debug fingerprint above. Recheck the APK certificate after changing machines or signing keys.

## Enable a pilot build after Cloud setup

Copy `arcore.local.properties.example` to `arcore.local.properties` in the repository root. The latter is ignored by Git. Set:

```properties
ARCORE_AUTH_MODE=keyless
ENABLE_ARRIVAL_OUTDOOR_AR=true
```

Build with:

```powershell
.\gradlew.bat :androidApp:assembleDebug -PpreviewApp=true --no-configuration-cache --console=plain
```

Keyless builds omit API-key metadata and include the Google Play services authentication and location dependencies. Environment variables and Gradle properties override the local file. Legacy API-key mode remains available with `ARCORE_AUTH_MODE=api_key` and a restricted `ARCORE_API_KEY`, configured privately.

## On-site validation

Install the pilot, create an outdoor destination with foreground GPS points and follow it in AR. Accept the device-data acknowledgement and grant camera/precise foreground location permissions. Test in an open, well-lit outdoor location, with mobile data available. Record device support, Cloud authorization success and localization accuracy separately.

The current implementation displays a nearby waypoint beacon, not automatic street routing. It hides beacons until Earth tracking is available, reported horizontal accuracy is at most 8 metres, heading uncertainty is at most 15 degrees and the selected waypoint is within 80 metres. Beacon height is approximate. These thresholds are pilot checks, not a guarantee of gate-level precision. Retain map and written directions when tracking fails; avoid presenting uncertain positioning as precise arrival.

The independent sharing backend was deployed on 10 December 2026; see [rollout evidence](HIVE-DESTINATIONS-ROLLOUT.md). Offline Preview invitations remain same-device only. Cross-device invitations require live-configured clients. Outdoor AR authorization remains a separate setup.

References: [Android authorization](https://developers.google.com/ar/develop/authorization?platform=android), [Geospatial requirements](https://developers.google.com/ar/develop/java/geospatial/enable), [VPS and GPS availability](https://developers.google.com/ar/develop/java/geospatial/check-vps-availability).
