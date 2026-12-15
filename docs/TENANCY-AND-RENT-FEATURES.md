# Tenant management and rent payments backlog

Logged: 10 December 2026 (Africa/Nairobi).
Status: Requested for future implementation; not implemented or deployed.
Source: User requested logging both tenant/rent management and tenant-to-owner payments with automatic receipts.

## RENT-01 - Owner tenant and rent management

Provide tenant and rent-management tools in the existing Owner workspace, with a corresponding tenant section under the same Hive account model. A separate Owner APK is not part of this request.

Scope:
- Link properties and individual units to tenants and tenancy records.
- Record lease start/end dates, deposits, rent amounts, due dates and billing schedules.
- Track rent charges, paid amounts, partial payments, outstanding balances and arrears by tenancy and rent period.
- Provide owner and tenant payment histories and downloadable statements.
- Deliver rent reminders through configured notification channels.
- Link tenant maintenance requests to their tenancy/unit and expose appropriate status updates.

Acceptance criteria:
- Owners see only properties/tenancies they are authorized to manage; tenants see only their own tenancy records.
- Charges and balances are calculated consistently for each rent period, including partial payments and payment corrections.
- Historical tenancy and payment records remain traceable after a tenancy ends or ownership changes, subject to the defined retention/access policy.
- Reminders show delivery status and are not represented as sent when only saved locally.

Dependencies: authenticated owner/tenant relationships, verified property authority, tenancy schema and access policies, billing ledger, notification delivery and agreed deposit/lease rules.

## RENT-02 - Tenant-to-owner payments and automatic receipts

Allow tenants to initiate rent payment from their Hive accounts to the linked owner's connected payment account, with both sides tracking the same confirmed transaction. Initial implementation should settle through a payment provider into the owner's connected account; an internal withdrawable Hive balance is a separate design decision, not an active capability.

Scope:
- A Rent > Pay rent flow identifies the landlord, property, unit, tenancy, amount and rent period before payment.
- Integrate a suitable payment provider for supported Mobile Money/bank methods after merchant setup and settlement terms are confirmed.
- Track pending, confirmed, failed, reversed and refunded payments explicitly.
- On authoritative payment confirmation, update the shared rent ledger and outstanding balance automatically.
- Generate a uniquely numbered receipt with tenant/owner identification, property/unit, rent period, amount/currency, confirmed date/time, payment reference and remaining balance.
- Make receipts and transaction history available to the tenant and owner; support receipt download/share without exposing unrelated account data.
- Support partial payments, arrears and clear allocation of payments to rent periods.

Acceptance criteria:
- Client success screens alone cannot mark rent paid; authenticated provider confirmation is required.
- Repeated or out-of-order provider notifications cannot duplicate ledger credits or receipts.
- Payment amount, currency, recipient and tenancy are checked against server records.
- Pending/failed payments never produce a paid receipt; reversals/refunds preserve audit history and update balances with linked corrections.
- Both parties see consistent balances and receipt references, with access limited to the relevant tenancy.
- Reconciliation identifies missing/mismatched confirmations and supports operations follow-up.

Dependencies: RENT-01 tenancy/ledger foundations, selected payment provider, merchant/owner onboarding, verified settlement destination, authenticated webhooks, reconciliation, refund/dispute handling and configured receipt delivery.

## Product decisions still open

- Payment provider, supported payment methods, fees and who pays them.
- Owner payout/settlement timing and onboarding requirements.
- Allocation rules for overpayments, arrears, deposits and shared tenancies.
- Reminder channels, timing and receipt format.
- Free versus Owner Portfolio feature boundaries and any future pricing. No paid entitlement is activated by this backlog entry.

## Delivery order and verification

Implement RENT-01 tenancy/access/ledger foundations, then RENT-02 provider integration and receipts, then automated reminders and the broader owner-management tools. Verify cross-account isolation, partial payments, duplicate/out-of-order notifications, failed payments, reversals, reconciliation and matching owner/tenant statements before release. Record actual test and deployment evidence here when implementation starts.

## Subsequent commercial decisions

See [PRICE-01 pricing and premium requirements](PRICING-SERVICE-TRUST-FEATURES.md): UGX 240,000 per property per year for listing, premium direct payments/receipts (price and boundaries unresolved), and a three-month trial. Rental/property management remains a separately requested service. These decisions do not activate payment collection.


## RENT-03 - Hive IDs and paying for another tenant (requested 2026-12-15)

Product direction: Payments is the parent hub; Wallet is its balance section. Rent payments are tenancy-linked payments, not an unallocated wallet transfer.

Each authenticated account already has a unique internal authentication ID. Introduce one permanent public Hive ID per account, independent of customer/tenant, owner/landlord and provider roles. Keep usernames editable and do not use a phone number, email address or internal authentication UUID as the public payment reference. Public IDs need a database uniqueness constraint, server-side generation, collision handling and no account enumeration endpoint. They are identifiers, never authorization credentials. A role switch must keep the same Hive ID.

Give each tenancy a separate, shareable rent reference. Tenant A may pay for Tenant B, and vice versa, using a valid tenancy reference or an approved payment request. Before confirmation show the authorized landlord, masked tenant name, property/unit reference, rent period, amount, currency and any fee. Merely knowing a Hive ID must not expose another person's tenancy, arrears, contact details or payment history. Allow the tenant to share a scoped payment request rather than making tenancy lookup public.

Record separate immutable references for payer account, beneficiary tenant, tenancy, landlord/settlement account, rent charge/period, provider transaction and confirmed ledger allocation. The payer must not replace the tenant on the tenancy record. Only authoritative provider confirmation credits the beneficiary's rent ledger; the payer's ledger records the corresponding debit once. Protect request expiry, wrong-tenancy selection, partial payments, overpayments, duplicate webhooks and retries. Refund to the original payer/payment source under the agreed provider rules, preserving the beneficiary ledger corrections and audit trail.

Receipts should distinguish Paid by from Rent credited to and be scoped appropriately for the payer, beneficiary tenant and authorized landlord. Test both A-to-B and B-to-A, role changes, unrelated account isolation, expired/revoked requests, tampered tenant/landlord references, duplicate confirmations, failures and reversals.

The Rent Payment screen now offers My rent and Pay for another. The latter collects distinct Tenant ID and Landlord ID values together with a rent month and whole UGX amount. Review separates the payer from the tenant and marks all references as unverified. These details stay on the device. Public Hive IDs, authorized tenancy matching, payment requests and live rent collection still depend on RENT-01 and RENT-02.
