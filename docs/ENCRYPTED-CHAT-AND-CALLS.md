# Android encrypted messaging and voice calls

Implementation dated 3 December 2026. Local implementation and tests are not a production security certification. LiveKit server secrets and the voice-token function are configured in production. Hosted schema rollout and a real two-device call remain outstanding.

## Messaging

Updated Android devices generate separate Tink 1.21.0 HPKE X25519/HKDF-SHA256/AES-256-GCM encryption and Ed25519 signing keysets. Private keysets are encrypted locally by Android Keystore-backed AES-GCM storage and excluded from Android backup. The server receives public keysets and fingerprints only. Account IDs namespace local keys; a damaged stored key fails closed rather than silently generating its replacement.

Each message is independently HPKE-encrypted to every active enrolled device, including the sender's. The sender signs the entire recipient bundle. The signature and HPKE context bind conversation, sender, purpose and a random nonce. A call's random media key uses the same signed-envelope transport with a call-specific context; the token endpoint and LiveKit do not receive it.

Before sending or reading encrypted messages, users compare device fingerprints through another trusted channel and explicitly mark them verified. The local trust record covers the complete device directory. Enrollment, revocation or replacement changes that record and requires verification again. This protects against unnoticed directory changes after verification; without an out-of-band comparison, initial key distribution still relies on the server. There is no key transparency service.

This is signed, device-addressed HPKE messaging, **not Signal's Double Ratchet**. It does not provide forward secrecy against later compromise of a recipient's persistent private key or post-compromise recovery. Treat this as an initial implementation requiring independent cryptographic review before broad release. Sender/recipient identities, times, message sizes, device enrollment and call metadata remain visible to the backend. Endpoint compromise is outside its protection.

Legacy messages remain explicitly labeled as not end-to-end encrypted; existing server copies are not erased or retroactively encrypted. New cloud messages never fall back to plaintext. Unsupported app platforms can read legacy messages but cannot send secure messages until they have a secure platform implementation. Offline Preview messages remain local sample messages, labeled accordingly.

Newly enrolled devices cannot decrypt messages sent before their enrollment. There is no key recovery, encrypted backup or old-device history transfer. If every enrolled device is lost, that encrypted history is unavailable. Users can revoke devices; revoked identities cannot re-register their old keys. At most five active devices per account are allowed. Undecryptable messages do not advance read receipts.

## Voice calls

The Android client uses LiveKit 2.29.2 with E2EEOptions configured before connecting and explicitly drops frames while the cryptor is not ready. SDK and WebRTC logging are disabled. Calls are one-to-one and microphone-only. Both users must be enrolled and verify the conversation's devices. The caller creates a random 32-byte media key and transmits only its encrypted recipient bundle. Supabase stores call state and ciphertext; LiveKit handles encrypted media. No recording, transcription, phone-number calling or AI agent is configured.

The app must remain open for incoming ringing, answer/decline, mute, speaker, hang-up and reconnect controls. It polls call state every three seconds. Backgrounding disconnects media and stops the ringtone; returning exposes reconnect for an accepted call. Background push notifications, Android foreground call services, lock-screen answering, Bluetooth route certification and iOS/web/desktop calls are not implemented in this release. The Call tab shows recent incoming/outgoing call history with expired rings shown as missed.

Only conversation participants can create/read calls. Only the callee can accept a live ringing call. Rings expire after 60 seconds; accepted calls expire after 30 minutes. Busy and caller-rate checks reject overlapping calls. The token function verifies the Supabase session and participant-specific database visibility before issuing a 60-second, single-room, microphone-only JWT. Tokens never grant recording or room administration. A hang-up updates call state and requests room deletion. Expiry disconnects cooperative clients; server-side scheduled room cleanup remains a follow-up for enforcing a hard media duration against modified clients.

## Configuration and rollout

LiveKit public URL: `wss://obrocker-wybba3nt.livekit.cloud`.

1. Fill only `LIVEKIT_URL`, `LIVEKIT_API_KEY` and `LIVEKIT_API_SECRET` in ignored `.scratch/livekit-secrets.env`. Keep credentials out of chat, source control and APKs. If needed, save a project-owner Supabase management access token separately in ignored `.scratch/supabase-access-token.txt`, or authenticate the CLI as that owner.
2. Run `powershell -File scripts/configure-voice.ps1`. It validates required fields, uploads only the LiveKit environment file and does not echo credentials. Restore the prior process access-token environment on exit.
3. Use an isolated staging project first. Apply all forward migrations, including `20261204000000_encrypted_chat_and_calls.sql`, then deploy `voice-token` with the Supabase CLI. The migration disables legacy plaintext sends, so coordinate app distribution before production rollout. It does not rewrite existing chat records.
4. Install updated Android builds for two separate participant accounts. Both open the conversation to register keys and verify fingerprints using a trusted channel. Test encrypted text in both directions, app restart, new/revoked devices, signature failure, key loss and legacy labels. Inspect staging storage to confirm only ciphertext and generic conversation previews for new messages.
5. Test calls on different Wi-Fi/mobile networks: ringing, decline, answer, both directions, mute, audio routing, reconnect, background pause, hang-up and expiry. Verify no microphone remains active after leaving the app. Verify third-party room joins and nonparticipant tokens are rejected.
6. Only then roll out production migration, Edge Function and updated apps together. Keep a forward-fix plan; never restore plaintext sending as an automatic error fallback.

## Current evidence and blockers

Real Tink JVM tests passed recipient-only decryption, sender-signature tampering, context/purpose separation, call-key confidentiality and verification invalidation. Isolated PostgreSQL tests passed participant isolation, active-device enrollment, revoked-key rejection, duplicate-message idempotency, legacy-send rejection and call transitions. The token function type-check and mocked authorization test passed guest/outsider rejection, ringing/expired-call rejection, accepted-call token claims, 60-second expiration, microphone-only publishing, body-size bounds and ended-room cleanup.

Android Preview build passed. Shared suite: 148 tests, 147 passed, one opt-in realtime test skipped. All 31 admin/backend tests passed. A native instrumentation test passed on the Samsung SM-A805F running Android 11: actual Keystore-encrypted device keys remained usable across crypto-engine recreation and decrypted a recipient's message; only its temporary test keys were created and removed. Device revocation also ends account calls in the database and the app requests LiveKit room cleanup. Existing local QA tests do not prove live two-party delivery or media encryption on a real network. No hosted migration has been applied and no real user message or call has been submitted by this implementation.

Final Preview and regular debug APK builds passed. Preview was installed on the phone; the regular installed app was left unchanged pending the backend rollout. The merged voice-only manifest excludes the calling SDK's camera permission and screen-capture service. Preview's Call tab smoke check passed after using its offline test-customer shortcut, showing the live-calling requirements and empty history. Evidence: `.scratch/voice-call-history.png`. Instrumentation returned Preview to its welcome flow; no production-app data was changed. No sample credential was deliberately saved to the device password manager.

The user-authorized dedicated LiveKit key is stored only in ignored local configuration and Supabase server secrets. The deployed token function is configured. No secret belongs in the APK or source control. The available management token cannot list organizations, and no isolated staging project is currently available. The encrypted-chat migration disables old plaintext sends and must not be pushed blindly to production.

The Apache-2.0 vodozemac Olm adapter under `native/secure-chat` is an unfinished protocol upgrade. Its native test passed a bidirectional handshake/reply, state advancement and replay rejection using the pinned library's stable session configuration. It is not wired into Android, key distribution or durable session storage. The existing Android implementation still has the forward-secrecy limitations described above. Background ringing, lock-screen integration and server-enforced hard media expiry remain deferred at the user's request.

Read-only hosted voice health checks passed: LiveKit accepted the dedicated server credentials, anonymous authorization was denied, the existing QA customer session could check configuration, and an unknown call could not receive a join token. These checks created no room or call and do not replace two-party media testing.

Privacy and Android permission controls are documented separately in `PRIVACY-READINESS.md`. Physical-device tests passed for Keystore-backed key persistence and image metadata removal. The privacy schema and applicant-consent enforcement change are local pending coordinated deployment.
