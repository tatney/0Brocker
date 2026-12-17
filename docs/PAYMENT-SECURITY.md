# Payment screen access

The top-right wallet icon requires authentication before opening a balance-only dialog with Refresh and Close. Opening or dismissing it locks the previous payment session, and its balance request is not composed until authentication succeeds. Payments remains the destination for payment actions, history and wallet management. Its existing sections are preserved.

Android users set a four-digit payment PIN on first access. The lock belongs to the signed-in account on that device. After PIN setup, eligible devices automatically prompt to establish an account-bound fingerprint key. On subsequent locked visits, the strong biometric prompt opens automatically, with Use PIN as the alternative. Cancellation leaves the PIN form usable without immediately reopening the prompt. Payment security offers Change PIN (requires the old PIN), fingerprint setup and Lock Payments now.

Existing six-digit records remain encrypted and readable. Before accessing protected content, users with those records enter the old six-digit PIN and choose/confirm a new four-digit PIN. Incorrect old PINs cannot replace the record. New PIN creation accepts exactly four ASCII digits. Authenticated PIN changes retain an existing account-bound fingerprint key.

Payments locks when leaving its routes, backgrounding Hive, switching accounts, restarting the process or after five minutes. All payment forms, history and service-payment routes use the same gate. Unlock callbacks are rejected after account changes or locking. Payment view models and form composition are scoped to the account. Protected screens use FLAG_SECURE to prevent screenshots and recent-app previews.

## Storage and recovery

- A per-account Android Keystore AES-256-GCM key encrypts the PIN verifier and retry state in private preferences. No plaintext PIN is persisted. App backup is disabled.
- The verifier uses a random 32-byte salt and PBKDF2-HMAC-SHA256 with 600,000 iterations on Android 26+, or PBKDF2-HMAC-SHA1 with 1,300,000 iterations on Android 24–25. Comparisons use constant-time equality.
- Failed attempts are persisted before verification. Five failures impose a 30-second cooldown, increasing every five failures to a maximum of 30 minutes. Same-boot timing uses elapsed realtime; reboot recovery uses the saved wall-clock deadline.
- Fingerprint unlock requires a cryptographic operation with a separate per-use authentication-bound Keystore key. Biometric enrollment changes invalidate that key; PIN remains available for access and fingerprint setup.
- Missing or damaged encrypted lock data with a surviving key requires recovery. Live recovery verifies the current Hive account password with Supabase before clearing this device's lock. Preview has no server-backed recovery.

This is device-level protection for access to the Payments screen. It does not replace server-side transaction authorization or a merchant integration. Live money movement remains unavailable until that integration is implemented. Reinstalling or clearing all app data removes device-local setup; server authorization must remain independent of it.

## Validation

The JVM tests cover account isolation, background/route locking, callback invalidation, five-minute expiry, PIN validation, cooldown progression and payment route coverage. Android instrumentation exercises encrypted storage, PIN verification after helper recreation, persistent retry limits, separate account records and fail-closed behavior for damaged data. Tests use synthetic PINs and accounts.

The initial build-48 validation on 17 December 2026 completed with 204 JVM passes, one skip and no failures. Android storage tests and preview navigation checks also passed.

The follow-up four-digit/fingerprint update completed with 206 JVM passes, one skip and no failures. Two Android Keystore tests passed, covering encrypted persistence, retry limiting, damaged data, legacy six-digit migration and old-PIN requirements for changes. A third Android UI test used a simulated biometric cancellation to verify automatic prompting, no repeated prompt after cancellation, hidden protected content, PIN fallback and background re-locking. The actual header shortcut was also checked interactively on the preview emulator. Physical fingerprint matching and live password recovery still require device/account verification; the biometric UI test does not claim to test the fingerprint sensor itself.

Reference APIs: [Android biometric authentication](https://developer.android.com/identity/sign-in/biometric-auth) and [Android Keystore](https://developer.android.com/privacy-and-security/keystore).
