# Payments with integrated wallet features

Payments retains its existing storefront structure and is the single destination for payment and wallet capabilities. There is no separate Wallet screen or menu feature.

The hero now offers to Contact, Pay Provider and to Bank Account. Your Wallet, Recent Payments, expenses, benefits, utility bills, Gift Cards & Rewards, reviews and FAQs remain in their existing order. The top shortcuts select and scroll to the appropriate content within the same Payments page.

| Former wallet capability | Location in Payments |
| --- | --- |
| Hive Cash balance | Existing Your Wallet card |
| Send, Add Money and Withdraw | Your Wallet card |
| Pay Provider | Middle tile in the Payments header |
| My rent and Pay for another | Pay your expenses → Rent Payment, also linked from Property |
| Transaction history | Payment history and Recent Payments |
| Gift-card search and category filters | Gift Cards & Rewards > Gift Cards |
| Preview voucher catalogue | Gift Cards tab in preview builds |
| My Rewards | Gift Cards & Rewards > My Rewards |
| Membership rewards | Membership card in Gift Cards & Rewards |

Navigation: the drawer has Payments overview and Payment history under Payments. The top-right wallet shortcut is labeled View wallet balance and authenticates before opening a balance-only dialog. Bottom navigation remains Home, Property, Services and Payments. The wallet and Payments use automatic fingerprint unlock on eligible Android devices, with a four-digit device PIN fallback; see [Payment security](PAYMENT-SECURITY.md). Legacy wallet keys and restored WALLET tab state resolve to Payments. The former RewardsWalletScreen and standalone shell destination were removed. No balance or history data was deleted.

## Deposits and payment reviews

Live collection, withdrawals, provider transfers, rent settlement and reward redemption are unavailable. Hive has no connected mobile money merchant account. The live wallet stays read-only.

- In the offline preview, Add Money offers two synthetic lines. Withdraw lists only the lines with unspent deposits for the active wallet. Ordinary spending consumes the oldest deposits first. Withdrawals can draw only from the selected line, even when the total balance is higher. Deposit allocation, balance and history change in one local transaction. Upgrading from schema 14 preserves old credits without assigning them to a line.
- In production the server must derive the destination from a confirmed merchant deposit. A typed number, a profile phone, a transaction label and local preview data cannot establish a deposit. The server will need to reserve the unspent amount for that line, handle retries and reconcile the merchant result before posting the withdrawal.
- Pay Provider searches the Home Services catalogue. It excludes the payer's own listings and listings without current qualification. Users can review a whole UGX amount for a selected provider. A service listing is not a verified payout account.
- Rent Payment lets the payer review the month and amount for themselves or another tenant. The second option requires distinct tenant and landlord IDs. The form does not look up anyone's tenancy, send money or issue a receipt. See [the tenancy backlog](TENANCY-AND-RENT-FEATURES.md) for identity and ledger work.

## Android verification on 15 December 2026

Live build 44 was installed in place on the Samsung SM-A805F. Android reported version `1.0.0-live.20261215.44`. The phone was locked, so the interactive checks used the offline preview on a 1080×2400 Android emulator. Android compilation passed. The JVM suite had 193 passes, one skip and zero failures.

Preview builds 42 and 43 were tested with the sample customer. A UGX 10,000 deposit on the first line and UGX 20,000 on the second gave a combined UGX 30,000. The first line rejected UGX 15,000. A UGX 5,000 withdrawal from the second left UGX 15,000 on that line and UGX 25,000 total after an in-place preview update. Build 43 restored the Payments tab after leaving the withdrawal form, provider review and rent review. The rent test used synthetic IDs and UGX 125,000. The screenshots and evidence record are in the local `.scratch/hive-payments-42` directory.

## Earlier validation

Validated in build 40 (1.0.0-live.20261215.40), installed on the connected Samsung SM-A805F preserving account/app data. JVM suite: 183 tests, zero failures, one skipped. Android compilation, patch whitespace and secret preflight checks passed. Phone portrait checks verified the preserved Payments layout, inline Gift Cards and My Rewards, membership dialog open/close, Payments-only menu and header navigation. Local screenshots: .scratch/payments-merged-40.

Scope of visual verification: physical 1080x2400 portrait, live empty/availability states. Dark mode, tablet/landscape, hardware keyboard, screen reader, preview catalogue rendering and real payment execution were not tested in this pass. No new asynchronous catalogue load, new permission request or live mutation is introduced by the added section; existing wallet read/error behavior and payment form guards remain in use.
