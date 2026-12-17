# Hive production-readiness review — 17 December 2026

Production audit: 60/100, risky for a broad public launch, with API abuse controls, capacity testing and operational recovery as the leading gaps. This is a qualitative triage score from the evidence below, not a compliance certification or measured capacity rating.

## Scope and evidence

Reviewed checkout `1c03e3a`, Android live build 50, the Supabase migrations/functions, cloud repositories, React/Vite admin, CI definitions, release tooling and existing rollout records. No production settings were changed, no customer data was read, and no production load test was run. Current hosted compute, Auth rate-limit values, WAF settings, backup configuration and GitHub workflow run status were not inspected.

The existing public health script was run at 2026-12-17 18:27 UTC. Both discovery endpoints returned HTTP 200: properties in 905 ms and providers in 260 ms. Both returned zero records. These single requests prove reachability only; they do not establish populated-catalogue performance, payload isolation or capacity.

The preceding build-50 validation recorded 206 JVM passes, one skip and three Android test passes. Those tests were not rerun for this read-only review. The biometric UI test uses a simulated cancellation; it does not certify physical fingerprint matching. CI definitions exist, but current hosted CI success was not verified.

## Findings

| Priority | Area | Evidence and implication | Required proof or fix |
| --- | --- | --- | --- |
| High | Shared API rate limiting | No general application-wide limiter found across the inspected RPC and Edge Function paths. `service-icon-upload/handler.ts` has a recent-upload count check; `hive_arrival.sql` limits destinations and daily invitations. These are isolated controls. | Define per-account/IP/action budgets, enforce them at reachable server endpoints, and test concurrent requests. Protect direct REST/RPC access as well as Edge Functions so clients cannot bypass the controls. |
| High | Limiter concurrency | Icon upload reads the recent count and inserts a reservation in separate requests. Concurrent distinct uploads can all see the count below ten. | Use an atomic server-side quota reservation if this is intended as a strict limit; test parallel requests and recovery. |
| High | Expensive endpoint abuse | `verification-extract/index.ts` authenticates, checks access/consent, bounds text and output tokens, and sets timeouts. No per-user extraction quota, deduplication or concurrency reservation was found before the paid external request. | Add atomic usage budgets and bounded concurrency or queued processing before enabling this endpoint broadly. Verify deployed exposure separately. |
| High | Catalogue growth and refresh traffic | `CloudRepositories.kt` fetches catalogues and filters search/category/detail results locally. `SupabaseGateway.kt` refreshes active `cloudFlow` subscriptions every eight seconds, also merging realtime events. Catalogue SQL has joins and per-row work without application-level cursor/page parameters. | Move search/filtering and pagination server-side; use bounded pages and shared caching/invalidation. Profile query plans and avoid full-catalogue refetching per subscriber. The local API `max_rows=1000` setting is a cap, not a pagination strategy or a verified production value. |
| High | Load and overload behavior | No k6/Locust/Artillery suite or recorded concurrent-user, spike or soak capacity results found. Request sizes and timeouts exist, but they do not prove aggregate overload protection. | Establish expected traffic/data sizes and latency/error targets. Test in staging; measure database CPU, connections, query time, request rate, memory, egress and error rates. Define safe rejection/backoff and recovery behavior. |
| High | Monitoring and response | `.github/workflows/hosted-health.yml` supports only `workflow_dispatch`. Its script checks two public discovery endpoints. No scheduled alert delivery is evidenced in the reviewed workflow. | Schedule monitoring, add important user journeys/dependencies and crash reporting, set recipients, and test actual alert delivery and incident response. External monitoring could exist, but was not verified. |
| High | Recovery and staging | The release records explicitly leave a separate staging environment, full multi-role journeys and a restore drill unverified. Migration files and historical forward-fix guidance exist. | Verify an isolated staging backend. Restore database, Auth and Storage to a disposable environment, measure recovery time/data loss, and rehearse rollback/forward-fix procedures. Do not overwrite production for a drill. |
| High before money movement | Payments | `PAYMENTS-UI.md` states live collection, withdrawals, rent settlement, provider transfers and redemption remain unavailable without a merchant integration. `PAYMENT-SECURITY.md` documents device-only screen protection. | Keep money movement disabled until server authorization, authenticated provider callbacks, idempotency, accounting, reconciliation, reversals and audit trails are implemented and verified. Fingerprint/PIN access is not transaction authorization. |
| High before public distribution | Release artifacts | `scripts/build-apk.mjs` uses `assembleDebug` for the live channel too. The archived build record labels the build type `debug`. CI also assembles debug APKs. | Establish a managed production signing/release process, release artifact checks, secure key handling and update/rollback procedures. A live backend channel is not the same as a production release build. |
| Partial | Authorization and data security | The reviewed functions verify identities server-side; the icon endpoint checks the admin role. Migrations, RLS tests, input validation, bounded uploads and encrypted device PIN storage provide meaningful safeguards. | Maintain a current endpoint/role matrix and run cross-account tests against the deployed schema, including Storage and privileged RPCs. This review did not certify every policy or conduct a penetration test. |
| Partial | Testing and CI | JVM, database/admin, browser and device tests plus CI definitions are present. Existing acceptance records retain gaps in full multi-party hosted journeys and recovery. | Gate releases on the actual release commit, test realistic fixtures and duplicate/offline/concurrent behavior, and retain evidence. Passing feature tests alone does not prove scale or operational readiness. |
| Not required for native app | Server-side rendering | Android uses native Compose UI; admin uses React/Vite. No SSR web application was found in this checkout. | SSR is not an Android launch requirement or an API security control. Evaluate SSR/static generation separately if a public searchable property website is introduced. |

## First implementation sequence

1. Define and enforce atomic API quotas and expensive-operation budgets; test the directly reachable RPC/REST paths and concurrent bypass attempts.
2. Add server-side catalogue search and cursor pagination, reduce duplicate polling, and profile queries with realistic data.
3. Establish staging capacity tests, scheduled alerts, a restore drill and release signing before a broad rollout.

Use measurable acceptance criteria: requests above each configured budget are rejected without extra work; paginated searches remain complete and stable; agreed latency/error targets hold at expected peak load; alerts reach an operator; recovery meets agreed time/data-loss targets; and the distributed artifact is a verified release build. Those targets need a documented expected workload rather than an invented concurrent-user claim.

## Sources checked

- `shared/src/commonMain/kotlin/com/homeapp/data/cloud/CloudRepositories.kt`
- `shared/src/commonMain/kotlin/com/homeapp/data/cloud/SupabaseGateway.kt`
- `supabase/functions/account-profile/handler.ts`
- `supabase/functions/service-icon-upload/handler.ts`
- `supabase/functions/verification-extract/index.ts`
- `supabase/migrations/20261217000000_area_rollout.sql`
- `supabase/migrations/20261210000000_hive_arrival.sql`
- `supabase/config.toml`, `admin/package.json`, `admin/vercel.json`
- `.github/workflows/ci.yml`, `.github/workflows/hosted-health.yml`
- `scripts/production-health.mjs`, `scripts/build-apk.mjs`, `androidApp/build.gradle.kts`
- `docs/HOSTED-ACCEPTANCE.md`, `docs/UNFINISHED-WORK.md`, `docs/RELEASE-GAPS-FIX.md`, `docs/PAYMENTS-UI.md`, `docs/PAYMENT-SECURITY.md`

Supabase documents [Auth endpoint rate limits](https://supabase.com/docs/guides/auth/rate-limits); these do not establish rate limits for Hive's custom business APIs, and deployed values were not read in this review. Its [production checklist](https://supabase.com/docs/guides/deployment/going-into-prod) also calls for indexing, staging load tests and operational readiness. Provider defaults are not evidence that Hive has met those requirements.
