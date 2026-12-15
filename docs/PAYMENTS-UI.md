# Payments with integrated wallet features

Payments retains its existing storefront structure and is the single destination for payment and wallet capabilities. There is no separate Wallet screen or menu feature.

The original hero and Contact/UPI/Bank tiles, Your Wallet, Recent Payments, expenses, benefits, utility bills, reviews and FAQs remain in their existing order. Gift Cards & Rewards is inserted after utility bills. Its top shortcuts select and scroll to the appropriate content within the same Payments page.

| Former wallet capability | Location in Payments |
| --- | --- |
| Hive Cash balance | Existing Your Wallet card |
| Add money and Send money | Existing wallet actions and updated subpages |
| Transaction history | Payment history and Recent Payments |
| Gift-card search and category filters | Gift Cards & Rewards > Gift Cards |
| Preview voucher catalogue | Gift Cards tab in preview builds |
| My Rewards | Gift Cards & Rewards > My Rewards |
| Membership rewards | Membership card in Gift Cards & Rewards |

Navigation: the drawer has Payments overview and Payment history under Payments. The header shortcut is labeled Open Payments. Bottom navigation remains Home, Property, Services and Payments. Legacy wallet keys and restored WALLET tab state resolve to Payments. The former RewardsWalletScreen and standalone shell destination were removed. No balance or history data was deleted.

Live collection, transfers, voucher redemption and reward benefits remain unavailable; this merge does not activate a payment provider or change backend balances. Public Hive IDs and paying another tenant's rent remain future backend work described in TENANCY-AND-RENT-FEATURES.md.

Validated in build 40 (1.0.0-live.20261215.40), installed on the connected Samsung SM-A805F preserving account/app data. JVM suite: 183 tests, zero failures, one skipped. Android compilation, patch whitespace and secret preflight checks passed. Phone portrait checks verified the preserved Payments layout, inline Gift Cards and My Rewards, membership dialog open/close, Payments-only menu and header navigation. Local screenshots: .scratch/payments-merged-40.

Scope of visual verification: physical 1080x2400 portrait, live empty/availability states. Dark mode, tablet/landscape, hardware keyboard, screen reader, preview catalogue rendering and real payment execution were not tested in this pass. No new asynchronous catalogue load, new permission request or live mutation is introduced by the added section; existing wallet read/error behavior and payment form guards remain in use.
