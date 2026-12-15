# Payments UI correction - 2026-12-15

The user requested restoration of the Payments layout and feature catalogue from build 36. Build 38's replacement Payments hub was an incorrect scope change and is superseded by this correction.

Restored the original Payments storefront, transfer tiles, expense and utility sections, benefits, reviews and FAQs. Restored the original Wallet/Hive Cash and rewards screens, header/menu wallet shortcuts, and blue payment section theme. These seven implementations match commit f405127 (only a trailing blank line was normalized); no feature tile has been removed or reclassified.

Retained the requested Add money, Send money and Payment history subpage improvements, exact whole-UGX validation, and guards preventing simulated transactions in live mode. Existing feature-availability dialogs remain in place. Restoring a feature entry does not connect its payment provider or activate real money collection.

Validation: build 39 (1.0.0-live.20261215.39) compiled and installed on the connected Samsung SM-A805F with app data preserved. JVM suite: 183 tests, zero failures, one skipped. Source comparison verified all seven restored implementations against f405127. On-phone checks verified the original storefront and Wallet link, Hive Cash, Gift Cards and My Rewards tabs. Local screenshots: .scratch/payments-restored-39. Patch whitespace and secret preflight checks passed.

## Superseded build 38 notes

# Payments interface - 2026-12-15

Payments is the parent hub, with Wallet, Add money, Send money, Payment history and an explicitly unavailable rent entry. Legacy wallet shortcuts open this same parent. Removed unconnected UPI, bank, utility, tuition, QR, request-money and reward-voucher tiles rather than presenting inert controls or routing bills into simulated transfers.

The wallet uses a compact plum balance panel, gold Add money action, warm neutral surfaces and quiet supporting text. Add and Send share a scrollable form with numeric amount entry, wrapping UGX quick amounts and keyboard-safe spacing. History uses wrapping filters and individual lazy transaction items; titles, amounts and dates have separate rows so long labels can wrap. All screens use existing Hive theme tokens, including dark mode.

Live collection is not connected. Live forms explain this and provide a return action; no fake payment success or top-up is offered. Offline preview remains an explicit local simulation. Repository capability controls the UI and ViewModel guard; a missing wallet now gives an actionable error instead of silently returning. No money provider, ledger or deployment setting is changed by this UI release.

Account and tenancy identifier direction is recorded in TENANCY-AND-RENT-FEATURES.md under RENT-03. Internal account UUIDs already exist; stable public Hive IDs and rent-on-behalf collection remain future backend work.

Validation: live build 38 (1.0.0-live.20261215.38) compiled and installed on the connected Samsung SM-A805F with account/app data preserved. JVM suite: 183 tests, zero failures, one skipped (182 passed). Coverage includes live simulated-transfer rejection, preview atomicity/account isolation/insufficient funds, and exact whole-UGX parsing with malformed/overflow inputs rejected.

Physical portrait checks at 1080x2400 confirmed the hub, Add money, Send money, history and All/Credits/Debits filters; numeric keyboard focus, amount validation and quick-amount recovery were exercised. The rent availability dialog opened and dismissed successfully; the device crash buffer was empty. Screenshots are retained locally in .scratch/payments-ui-38. No real payment was submitted. Final screenshots use consistent plum text on warm neutral surfaces.

Limits: this release does not enable live top-ups, transfers, rent collection, public Hive IDs or paying on behalf of another tenant. This pass did not validate tablet/landscape, dark mode, screen-reader behavior, controlled slow/error network reads or preview transfer success rendering. Existing cloud read error handling remains unchanged; this is not a claim of complete accessibility or end-to-end payment certification.

The local design evidence checker reports an incomplete loading-state observation; that broader gate is not marked passed. This does not change the recorded phone-navigation and unit-test results.
