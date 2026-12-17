# Payment screen access

The top-right wallet icon opens a balance-only dialog with Refresh and Close. Payments remains the destination for payment actions, history and wallet management. Its existing sections are preserved.

Android users set a six-digit payment PIN on first access. The lock belongs to the signed-in account on that device. Eligible devices can optionally enable an enrolled fingerprint through Android's strong biometric prompt. PIN remains the fallback. Payment security on the Payments page offers Change PIN, fingerprint enable/disable and Lock Payments now.

Payments locks when leaving its routes, backgrounding Hive, switching accounts, restarting the process or after five minutes. All payment forms, history and service-payment routes use the same gate. Unlock callbacks are rejected after account changes or locking. Payment view models and form composition are scoped to the account. Protected screens use FLAG_SECURE to prevent screenshots and recent-app previews.

## Storage and recovery

- A per-account Android Keystore AES-256-GCM key encrypts the PIN verifier and retry state in private preferences. No plaintext PIN is persisted. App backup is disabled.
- The verifier uses a random 32-byte salt and PBKDF2-HMAC-SHA256 with 600,000 iterations on Android 26+, or PBKDF2-HMAC-SHA1 with 1,300,000 iterations on Android 24–25. Comparisons use constant-time equality.
- Failed attempts are persisted before verification. Five failures impose a 30-second cooldown, increasing every five failures to a maximum of 30 minutes. Same-boot timing uses elapsed realtime; reboot recovery uses the saved wall-clock deadline.
- Fingerprint unlock requires a cryptographic operation with a separate per-use authentication-bound Keystore key. Biometric enrollment changes invalidate that key. Changing the PIN disables fingerprint until enabled again.
- Missing or damaged encrypted lock data with a surviving key requires recovery. Live recovery verifies the current Hive account password with Supabase before clearing this device's lock. Preview has no server-backed recovery.

This is device-level protection for access to the Payments screen. It does not replace server-side transaction authorization or a merchant integration. Live money movement remains unavailable until that integration is implemented. Reinstalling or clearing all app data removes device-local setup; server authorization must remain independent of it.

## Validation

The JVM tests cover account isolation, background/route locking, callback invalidation, five-minute expiry, PIN validation, cooldown progression and payment route coverage. Android instrumentation exercises encrypted storage, PIN verification after helper recreation, persistent retry limits, separate account records and fail-closed behavior for damaged data. Tests use synthetic PINs and accounts.

On 17 December 2026, the JVM suite completed with 204 passes, one skip and no failures. The Android instrumentation test passed on an API 37 emulator. Interactive preview checks confirmed the balance-only dialog, first-time PIN setup, preserved Payments sections, wrong-PIN rejection, successful unlock, locking after switching tabs and locking after backgrounding. Physical fingerprint enrollment/unlock and live password recovery were not exercised; no physical phone was connected.

Reference APIs: [Android biometric authentication](https://developer.android.com/identity/sign-in/biometric-auth) and [Android Keystore](https://developer.android.com/privacy-and-security/keystore).
