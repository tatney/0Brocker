# Property and side-panel colour correction

Date: 10 December 2026.
Build: 15 Preview (1.0.0-preview.20261210.15).
APK: apk/archive/2026-12-10-build-15-preview/Hive-preview-2026-12-10-build-15.apk.
SHA-256: 608a9a5aeeefb734481f2b22c37ffa2c2eb15d9b13b28c6626b0fac7a45c7a45.

## Cause and correction

Property still routed to the plum Hive theme and its storefront used explicit HiveBrand accents. The drawer was rendered outside the active section theme and also used explicit plum tokens. Changing Services alone therefore did not recolour either screen.

Property section routes now use ServicesBrandTheme. Storefront/search, listing cards, maps, activity accents and embedded tour controls use blue-violet tokens. The side panel has its own ServicesBrandTheme and the landing Services gradient (#2D2063, #3B2B85, #4C36A6), independent of the currently selected tab. Soft backgrounds, borders and foreground accents respond to dark mode and contrast preferences. Filled controls keep white text on dark blue. Hamburger, messages and wallet actions are retained.

## Verification

JVM compilation and Android Preview build passed. No business-logic changes or new tests were required for this colour correction. Build 14 was installed wirelessly and Property, drawer and activity were inspected on the Samsung in light/dark themes. This identified remaining shared foreground overrides and low-contrast selected section text; build 15 corrects these using Services ink and Material onPrimary. Build 15 installed successfully by wireless ADB on Samsung SM_A805F; package manager confirmed versionCode 15 / versionName 1.0.0-preview.20261210.15. Final Property/drawer captures were inspected in dark and explicit light modes, including the corrected section switch and pill contrast. Restored Use device setting and returned to Property. Screenshots are under .scratch/settings-qa/build15-*.png.
