# Location quality

Hive uses Google Play services Fused Location Provider for general Android location requests. The existing map renderer is retained. Android network and GPS providers act as a fallback if Play services fails or does not produce a usable result within ten seconds. Updates are foreground only and stop when the activity stops, the user stops sharing, or initial acquisition fails after 45 seconds.

Area searches request approximate access. Property device pins, saved-place device coordinates and the current-location service booking action request precise access. Users may still grant approximate access. Such readings can support area searches, but cannot qualify as an address pin.

Location readings must include finite, positive estimated horizontal accuracy and valid coordinates. Platform callbacks also check monotonic elapsed age and reject readings older than 30 seconds. The shared area model expires at 60 seconds and rejects uncertainty above 5 km. A precise address point requires fine permission, estimated accuracy of at most 25 metres and age of at most 30 seconds. These are application acceptance limits and do not guarantee the correct building or entrance.

The current reading is cleared before a new acquisition and when sharing stops. A fresh, more accurate fix is protected against worse updates for ten seconds. Out-of-order updates are ignored. A foreground timer removes expired readings. Property pin capture and booking submission recheck location quality at the moment of use.

Saved addresses remain available without a new GPS reading. Saved coordinate fields still allow manual corrections. Existing property publication rounding is unchanged. Users should include an entrance or landmark in service directions. A movable map pin has not been added in this change.

Validation covers invalid coordinates, unknown accuracy, age limits, precise permission, approximate area access, weaker updates, reset behavior and consent timing. Actual outdoor GPS accuracy, device permission dialogs and the Play services fallback require device testing.

Build 45 was archived on 17 December 2026. Android compilation passed and the JVM suite reported 197 passes, one skip and no failures. The Samsung wireless debugging endpoint refused connection, so this build was not installed on the phone.
