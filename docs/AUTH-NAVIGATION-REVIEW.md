# Account guidance and navigation — 27 November 2026

The existing app design is retained. The Pencil concepts are not used for this change.

## Account guidance

- Sign-in and account creation identify Live, Preview, or Local workspace mode.
- Live guidance explains that local demo and Preview accounts are separate and reminds newly registered users to confirm their email.
- Test credentials and role shortcuts are displayed only in Preview.
- Invalid-credential errors explain which account environment is expected. Confirmation, network and other server errors retain their original messages.
- No accounts, passwords, authentication backend configuration or verification requirements were changed.

## Navigation

- The shell owns the main bottom bar: 0Brocker, Property, Services, Payments, in that order.
- Plans, My Listings and My Activity remain under Property as local shortcuts and in the drawer. Cart and My Orders are local Services actions. Wallet and Payment history are local Payments actions.
- Wallet highlights Payments; Plans/Listings/Activity highlight Property; Orders and the Services map highlight Services.
- Shell navigation uses the root account session. Returning from Orders no longer checks a separate, initially signed-out shell observer.

## Validation

- Shared JVM suite: 115 tests, zero failures/errors, one opt-in live fixture skipped.
- Android Preview and live debug variants built successfully.
- Wireless Samsung walkthrough checked Property, Plans, My Listings, Services, Cart and Orders; the final return-path check passed Orders → Payments → Wallet → Home.
- Updated both installed variants with data retained. Live sign-in and sign-up checks confirmed the Live account label and absence of Preview credentials. Phone returned to Preview Home.
- No live credentials, orders, payments or account creation were submitted. Hosted authentication success and iOS were not tested.

Exported APKs: `apk/0Brocker-home-preview.apk` and `apk/0Brocker-v1.0.0-test-debug.apk`.
