# KYB Flow, notes for AI agents

KYB orchestration API in Spring Boot 3.5 and Java 21. Read the README first for what it does.

## Build and test

- `mvn -q test` runs everything. Tests use the `test` profile: no seed data, no Claude, and every simulated vendor has zero latency and zero failure rate, so results are deterministic.
- `mvn spring-boot:run` starts the app on port 8080 with five sample cases.
- Run the tests before you call a change done. CI runs the same command on every push.

## Layout

- `checks/` the vendor contract (`KybVendor`), `CheckOrchestrator` (parallel runs, routing, timeouts, failover) and `VendorStats`.
- `vendors/` the mock GST, MCA and sanctions vendors. `GstinCheck` and `McaCheck` hold the rules, the vendor beans only add a simulated network.
- `risk/RiskEngine` maps finding codes to points. Every finding code needs an entry in `POINTS`.
- `ai/` reviewer summaries. Claude when `ANTHROPIC_API_KEY` is set, `RuleSummarizer` otherwise or on any failure.
- `service/CaseService` owns the case lifecycle and the decision rules. `web/` is the REST API and seed data.
- `util/` GSTIN, PAN and CIN rules and the name matcher.

## Rules

- A new check type is a new `CheckType`, at least one `KybVendor`, routing in `application.properties`, finding codes in `RiskEngine.POINTS` and a test.
- Never let a sanctions finding auto approve a case. Anything starting `SANCTIONS_` must force review.
- Keep the risk score explainable: every point comes from a finding with a message a reviewer can read.
- Decisions are only allowed on `IN_REVIEW` cases, and the audit trail is append-only. Do not add update or delete paths for `AuditEvent`.
- Sample data uses made-up companies, people and IDs only. Never add real people to the sample sanctions list.
- Never commit API keys, database passwords or `.env` files. Config comes from environment variables.
