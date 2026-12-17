# Production hardening, 17 December 2026

Follow-up to the [readiness review](PRODUCTION-READINESS-2026-12-17.md). This is not a capacity certification or public-launch approval. Payments layout and disabled live money movement are unchanged.

## Deployed

Both additive migrations were rehearsed against the hosted schema in a rolled-back transaction, then applied with migration history. Existing catalogue RPCs remain available. Account-profile, service-icon-upload and verification-extract were deployed with their quota dependencies.

| Operation | Budget |
| --- | --- |
| Concurrent API transactions | 8 per authenticated account; 24 shared anonymous slots; 48 total |
| Successful read/write API transactions | 180 per account/minute; guests share 600/minute |
| New discovery pages | 120 per account/minute; guests share 600/minute; default 30 rows, maximum 100 |
| Icon uploads | 10 reservations per admin/minute, including reused icons |
| Identity submissions | 10 per account/minute |
| Account deletion attempts | 3 per account/minute before password verification |
| Document extraction | 3 per account/minute, 20 per account/rolling day, 200 project-wide/rolling day |

Atomic PostgreSQL reservations replace the icon upload count-then-insert race. Edge reservations commit before expensive work; failures do not refund them. Extraction checks access/applicant consent, blocks concurrent work for 90 seconds and repeats of the most recent application/document/model request for five minutes. Limits return 429 with Retry-After. Protection failure stops external processing. Statement timeouts remain 3 seconds for guests and 8 seconds for authenticated clients.

PostgREST read-only transactions cannot write counters. GET/HEAD and STABLE RPCs receive concurrency protection but not the write-rate budget. Failed database transactions roll back in-transaction counters; separate Edge reservations persist. These guards do not cover Auth, Storage, Realtime or the whole network path. IP limits, failed/read-only request counting and flood protection still need a gateway/WAF. Guest budgets are shared and heavy traffic can affect other guests. Extraction limits bound calls, not currency spending. Private counters are bounded per subject/action; inactive-account retention remains follow-up.

## Client and operational changes

Property discovery and the provider map use filtered pages with debounce, Load more, retry and refresh. Account/query/area changes cancel and discard old responses. Detail calls request a matching item instead of a whole catalogue. Provider pages are snapshots; details and bookings revalidate eligibility. Editing listings during traversal can change page membership; Refresh starts over. Price-guide figures explicitly cover loaded listings.

Legacy cloud subscriptions refresh every 20 seconds instead of eight, retain data on transient failures, back off and respect Retry-After. Realtime remains enabled. The new SQL preserves existing visibility/qualification functions and still materializes their results before paging. Network/client work is reduced; large-catalogue database efficiency remains unproven. Some legacy consumers still load entire catalogues. Query profiling/index work and shared subscription caching remain follow-up.

The health workflow now has a twice-hourly schedule and checks legacy and paged discovery, including private-field exclusions. It becomes scheduled only after reaching the default branch with valid repository secrets. Alert delivery/recipients have not been verified; this is not yet a certified uptime monitor.

`node scripts/staging-load.mjs` provides a bounded concurrent discovery test. It blocks the live Hive project, arbitrary hosts, missing staging confirmation, more than 24 workers or 1,000 requests. Any error/429 or p95 above the target fails. Configure a separate project with representative synthetic data and set `STAGING_PROJECT_REF`, `STAGING_SUPABASE_URL`, `STAGING_ANON_KEY`, and `CONFIRM_STAGING_LOAD` (the same ref). Optional `LOAD_WORKERS`, `LOAD_REQUESTS`, `LOAD_P95_MS` default to 4, 100 and 2000. Run from the repository root. Empty catalogues do not prove capacity; authenticated journeys, spike/soak tests and infrastructure metrics remain necessary.

Release Gradle tasks now require `HIVE_RELEASE_STORE_FILE`, `HIVE_RELEASE_STORE_PASSWORD`, `HIVE_RELEASE_KEY_ALIAS`, `HIVE_RELEASE_KEY_PASSWORD` and live public backend settings. Supply secrets through a protected environment, keep/back up the operator-owned keystore outside the repository, and run `gradlew :androidApp:bundleRelease --no-configuration-cache`. Verify signature/application ID/version. No production key or signed artifact was created here. The existing archive script still produces debug test builds. Do not erase the user's debug installation to change signing identity; plan that transition separately.

Recovery remains a launch gate: restore database/schema/Auth and separately Storage objects into a disposable staging project, verify access and business journeys, and record recovery time/data loss. Never restore a test backup over production. A runbook is not a completed restore drill.

## Evidence

- Backend/admin: 55 passed. Final SQL/quota/load-runner checks: 4 passed after the last SQL change.
- JVM: 209 passed, 1 skipped; Android compilation and archived build 52 succeeded.
- Hosted atomicity check: eight concurrent synthetic reservations, budget three, exactly three accepted/five rejected; synthetic counters removed. Private quota permissions checked.
- Four discovery checks returned 200; public catalogues were empty, so populated privacy behavior is covered by fixtures rather than this live check.
- All three deployed Edge functions returned 401 without authentication. No paid AI call or real account deletion was used for validation.
- Release signing validation failed with the intended missing-credentials message.
- Build 52 includes the area/distance detail-query correction. After the phone was reconnected and installation authorized, it was installed with `adb install -r` on the Samsung SM-A805F. Package version 52 and a successful cold launch were verified; existing app data was preserved. This is launch acceptance, not a full device regression test.

Local evidence: `.scratch/hardening-release.json`, `.scratch/hardening-*.txt`, and the build-52 archive. Secrets are excluded from source control.

Remaining gates: representative staging/load/restore tests, efficient query plans, network abuse protection, active monitoring/tested alerts, production signing, complete multi-role device journeys, and merchant integration/payment reconciliation. SSR is not a native Android requirement.

References: Supabase [API security](https://supabase.com/docs/guides/api/securing-your-api) and PostgREST [transaction modes](https://docs.postgrest.org/en/v13/references/transactions.html).
