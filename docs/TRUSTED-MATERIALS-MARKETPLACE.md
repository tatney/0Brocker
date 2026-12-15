# Trusted materials partners and in-app quoting

Logged: 10 December 2026 (Africa/Nairobi).
Feature ID: MATERIALS-01.
Status: Requested for future implementation; no partner catalogue, purchasing or fulfilment integration activated.

## Requested outcome

Add a marketplace of trusted partners supplying materials relevant to Hive's service categories. Providers can select materials from partner catalogues and build an itemised quote inside the app, linked to the customer's service job.

## Proposed scope

- Partner onboarding and operations review of business identity, contact details, supply categories and any applicable product credentials. Define verification evidence, expiry and suspension rules before displaying a trusted badge; partner approval is not a blanket guarantee of product authenticity.
- Catalogue organised by service category, with supplier, product name/SKU, brand, specification, unit/pack size, price/currency, availability, supplier location and delivery/collection options.
- Providers select products, quantities and supplier options within an existing job quote. Keep materials, labour, delivery and applicable taxes/fees separately visible, with an unambiguous total.
- Customer can inspect the materials and supplier breakdown, accept/reject the quote, or request revisions before purchase/work starts.
- Store the accepted quote version and price snapshot. Later catalogue changes cannot silently change the agreed job price. Changed quantities, substitutions or prices require a revised quote and customer approval.
- Show price/stock freshness; where supplier confirmation is required, label a quote as estimated or awaiting confirmation instead of promising availability.
- Link quote line items, subsequent purchase references and supplier receipts/invoices to the job when ordering is implemented. Distinguish a quote from an order, a payment receipt and a supplier invoice.

## Phased delivery

1. Verified partner directory, maintained catalogue and itemised quoting with customer approval.
2. Supplier-confirmed availability, purchase orders, payment and delivery/collection tracking after fulfilment rules and integrations are agreed.
3. Supplier portal or inventory integrations, returns/refund tracking and reconciliation.

Only the marketplace and quoting outcome is user-requested now. These phases and detailed workflows are proposed implementation design, not a promise that automated ordering or delivery already exists.

## Acceptance criteria

- Only approved, active partners appear as trusted; suppliers cannot self-award approval or edit another supplier's catalogue.
- Server validates quantities, units, prices, currency, permissions and quote totals. Account/job isolation prevents unrelated users accessing private quotes.
- Customer sees itemised costs and expressly approves a specific quote version. Duplicate submissions do not create duplicate accepted quotes or orders.
- Out-of-stock products and expired prices cannot be silently represented as confirmed supply.
- Material substitutions and revised prices preserve history and require approval; cancellation/refund corrections do not erase original records.
- Provider commission, supplier proceeds and any Hive partner revenue are separate ledger concepts. The earlier 10% provider commission base remains unresolved; do not automatically charge 10% on materials.
- Partner approval and paid placements, if ever introduced, remain distinct. Do not imply a supplier ranking or badge can be bought.

## Decisions still open

- Partner eligibility/evidence, review ownership and catalogue maintenance responsibilities.
- Which products/services launch first and which currencies/areas are supported.
- Who purchases and receives materials: customer or provider; whether customers may supply their own or use other suppliers.
- Whether ordering happens in Hive or quotation-only initially; stock reservation and quote validity periods.
- Supplier payment/settlement, delivery responsibility, returns, defects, warranties and dispute operations.
- Any partner commission, referral fee or subscription, plus disclosure and invoicing. No new revenue rate is agreed.
- Free versus premium access and trial coverage. Existing premium payment/receipt decisions must be reconciled before checkout implementation.

Dependencies: JOB-01 quote/approval lifecycle, PRICE-01 commission and entitlement decisions, partner review/admin tools, catalogue storage/access policies and supplier operations. Payment/order phases additionally require payment confirmation, reconciliation and fulfilment integrations.

Related: [Pricing, job integrity and trust requirements](PRICING-SERVICE-TRUST-FEATURES.md).
