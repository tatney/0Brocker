# Pricing, service completion and provider trust backlog

Logged: 10 December 2026 (Africa/Nairobi).
Status: Requirements recorded for future implementation. No billing, trial or badge changes are activated by this document.

This records the user's pricing decisions and the subsequent service-integrity/badge discussion. Confirmed commercial decisions supersede conflicting earlier proposals in MARKETPLACE-DECISIONS.md and existing UI copy (including the proposed flat attended-request fee). Historical notes remain historical; current code is not assumed to implement these decisions.

## PRICE-01 - Confirmed commercial requirements

- Hive charges providers 10% of money earned from Hive jobs, replacing the earlier proposed flat attended-request fee. The commission basis still needs definition (labour, materials, diagnostic fees, refunds, taxes and processing fees).
- Providers do not become visible for new work until the previous job is cleared. Define clearance and fair exceptions before implementation; do not confuse this with revoking identity verification.
- Listing costs UGX 240,000 per property per year, not per owner portfolio. Define treatment of units within a property, renewal dates and listing withdrawal.
- House-search access costs USD 3/week, USD 10/month or USD 60/year. Brokers use Hive to search and may earn from their own external clients; they do not list properties. Annual search access does not confer ownership or listing privileges.
- Direct payments and automatic receipt generation are premium features; premium price and precise audience/entitlements remain open.
- Rental/property management is a separate service requested by the owner, not automatically included in listing or premium fees.
- Customers/searchers, providers and owners receive a free three-month trial. All other features are free except the explicitly paid access, fees and premium features above.

Open commercial decisions:
- When each trial starts; whether it is per person or per role; which charges and premium features it waives; whether provider commission is waived during trial.
- Renewal consent, cancellation, expiry behavior, existing-record access, currency display and billing-channel requirements.
- Premium coverage: recommendation under discussion is to keep core service payment/commission settlement and basic service receipts in the standard booking flow, while premium covers rent collection and advanced tools. The user has not explicitly adopted this change; do not silently override their stated premium rule.
- USD 60 annual search access is available as a search option, not proof that someone is or is not a broker. Explicit role disclosure is a proposed safeguard.

## JOB-01 - Prevent false non-service claims and commission avoidance

User-requested outcome: make in-app booking and truthful completion valuable to customers and providers, and mitigate jobs falsely marked not provided to evade charges.

Proposed implementation design, subject to final operational rules:
- Record assigned provider, appointment, scope, itemised quote and customer approval; record approved price changes.
- Use a short, single-use, booking-bound arrival code acknowledged by the customer. Arrival is not proof of completion or satisfactory work.
- Preserve in-app messages and relevant consented work evidence. Location/photos alone cannot establish completion or honesty.
- Provider requests completion; customer confirms or chooses a specific issue. A post-arrival non-service claim opens a dispute rather than deleting the job or automatically wiping fees.
- Distinguish no-show, no work, incomplete work, workmanship and billing complaints. Allow both sides to submit evidence and appeal reviewed decisions.
- Define response deadlines and reminders; unresolved silence goes to review, not automatic positive feedback or assumed satisfactory completion.
- Use server-confirmed payments and automatic commission deduction where supported. Cash needs explicit tracking and commission reconciliation, with acknowledged residual collusion/under-reporting risk.
- Apply the confirmed provider visibility restriction through explicit states: working, awaiting completion, unsettled commission, disputed and cleared. Preserve access to existing jobs, messages, evidence and appeals while new requests are paused.
- Define fair handling for customer-delayed confirmation, emergencies, unsafe work, mutually agreed rescheduling, refunds and partial completion.
- Give customers a clear approved price, provider/job history, complaints route, payment records and easy rebooking. Only offer funded/operationally supported protection or workmanship commitments.
- Give providers a clear commission/net-earnings breakdown, genuine job reviews, repeat bookings and a fair route to resolve customer disputes.

Acceptance criteria:
- Client-side edits cannot erase a completed or disputed booking or waive commission.
- Arrival, work completion, payment confirmation and commission settlement remain distinct audited events.
- Duplicate payment notifications cannot duplicate commission or receipts; refunds/corrections preserve the original history.
- Visibility changes are server-enforced, explained to the provider and reversible after clearance/review.
- Customer silence or an unreviewed accusation cannot create a dishonest rating or an indefinite unexplained block.

## TRUST-01 - Earned provider badges and reliability

User requested badges as valuable signs of authenticity/reliability, with frequent provider-responsible cancellations affecting badge eligibility. User agreed with separating verification from performance and avoiding an unsupported guarantee of honesty.

Proposed badge names and meanings:
- Identity Verified: independent identity evidence is current.
- Trade Verified: independently checked, current service-specific qualifications.
- Reliable Provider: measured attendance and completion of accepted Hive bookings.
- Trusted Track Record: sufficient genuine completed bookings, accurate billing and resolved complaint history; exact criteria remain to be agreed.

Rules to implement:
- Performance-related cancellations affect reliability/track record, not identity or trade evidence. Identity/trade badges can change when their own evidence expires, is revoked or fails verification.
- Attribute responsibility: provider no-show, customer cancellation, mutually agreed reschedule, protected safety refusal and disputed event are distinct.
- Disputed cancellations require review before punitive scoring. Do not penalize providers for customer-caused cancellations.
- Use a recent performance window and minimum booking sample; display separately defined attendance/completion metrics and counts.
- Badges cannot be bought, self-issued or awarded from payment alone. Only eligible, auditable bookings contribute; prevent fake jobs, duplicate reviews and coordinated manipulation.
- Explain badge criteria to users. Show providers their status, at-risk notice, relevant events, appeal path and recovery requirements.
- A new provider with insufficient history is not labelled unreliable; never describe a badge as proof or guarantee of honesty.

Acceptance criteria:
- Badge computation is server-controlled with evidence provenance, policy version and auditable grant/removal history.
- Tests cover expiry/revocation, cancellation responsibility, disputed events, small samples, recovery and attempted client manipulation.
- Identity checks remain independently verified; sample Preview badges cannot be mistaken for live authoritative checks.

## Dependencies and implementation order

1. Agree outstanding commercial, clearance, dispute and badge thresholds; map subscription/entitlement rules.
2. Build authoritative booking events, review operations and qualified-provider verification integrations.
3. Integrate payment confirmation, commission ledger, settlement/refunds and billing entitlements.
4. Enforce availability/visibility and implement explainable badges, notifications and appeals.
5. Verify isolated staging scenarios and cross-account access before activating fees or badges in production.

Related: [Tenant and rent features](TENANCY-AND-RENT-FEATURES.md). Rental premium boundaries must be reconciled with PRICE-01 before implementation. No delivery date is committed.
