# KYB Flow

A small KYB (know your business) orchestration API in Spring Boot. Submit a business with its GSTIN, CIN and directors. KYB Flow runs the GST, company registry and sanctions checks in parallel, fails over to a backup vendor when one is down or slow, scores the risk with a reason for every point, and sends anything that is not clean to a human review queue.

I built this to learn the KYC and KYB compliance space.

## What it does

- **Parallel checks with vendor failover.** Each check type has an ordered list of vendors. If the first one errors or misses its timeout, the next one takes over, and every attempt is stored on the case. GST, MCA and sanctions run side by side on virtual threads.
- **Real ID rules.** GSTINs are checked with the official mod-36 checksum, the embedded PAN is pulled out and its holder type checked, and the GST state is compared with the state in the CIN.
- **Registry checks.** GST status (active, cancelled, suspended) and legal name. Company status (active, struck off, under liquidation), age, overdue filings and whether the directors you were given are on the register.
- **Sanctions screening.** The company is screened against entity entries and each director against individual entries, using normalised, word-order-free Jaro-Winkler matching. Strong matches are hits, near matches are "possible" and go to a human to clear.
- **Explainable risk score.** Rules, not a model: `+70 SANCTIONS_PERSON_MATCH: Director ... 100% similar`. Low risk with no sanctions noise is auto approved. Everything else goes to review.
- **Review workflow with guard rails.** Only cases in review can be decided. Rejections need a note. Approving over a sanctions match needs a written reason. Every action lands in an append-only audit trail.
- **Reviewer summary.** With `ANTHROPIC_API_KEY` set, Claude writes the summary a reviewer reads first, a suggestion and what to ask the business for, using structured outputs. Without a key, or if the call fails, a rule-based summary is used.
- **Vendor health.** `GET /api/vendors` shows routing order, success rate and average latency per vendor.
- **Dashboard.** Review queue, case detail with every check and attempt, and approve or reject buttons at `/`.

## Run it

Needs Java 21 and Maven.

```bash
mvn spring-boot:run
# open http://localhost:8080
```

It starts with five sample cases. The primary GST and MCA vendors fail on purpose some of the time (see `application.properties`), so you can watch failover happen.

With Claude summaries:

```bash
export ANTHROPIC_API_KEY=your-key
mvn spring-boot:run
```

With Postgres instead of the in-memory database:

```bash
DB_URL=jdbc:postgresql://localhost:5432/kybflow DB_USER=kybflow DB_PASSWORD=secret \
  mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Try it

```bash
curl -s -X POST localhost:8080/api/cases -H 'Content-Type: application/json' -d '{
  "legalName": "Kovai Precision Tools Private Limited",
  "gstin": "33AAGCK7314M1ZD",
  "cin": "U29220TN2019PTC128877",
  "directors": ["Karthik Subramanian", "Ravi Shankar"]
}'
```

That case lands in review with a score of 40: the name on GST does not match, and Ravi Shankar is not on the director list.

| Endpoint | What it does |
|---|---|
| `POST /api/cases` | Open a case and run every check |
| `GET /api/cases?status=IN_REVIEW` | Review queue, riskiest first |
| `GET /api/cases/{id}` | Case detail: checks, attempts, findings, summary, audit trail |
| `POST /api/cases/{id}/decision` | `{"decision":"APPROVE","reviewer":"...","note":"..."}` |
| `POST /api/cases/{id}/rerun` | Run the checks again |
| `GET /api/vendors` | Routing order and vendor health |

## Sanctions data

The bundled list in `src/main/resources/sanctions/sample-list.csv` is made up, so the demo never flags a real person. To screen against the real OFAC SDN list, download `sdn.csv` from the US Treasury and set `kyb.sanctions.ofac-sdn-csv=/path/to/sdn.csv`.

## What is mocked

The GST and MCA registries are JSON files with made-up companies (`src/main/resources/mock`). A production version would call GSTN and MCA21 through licensed data providers, which is exactly where the vendor routing and failover earn their keep.

## Tests

```bash
mvn test
```

ID and name matching rules, the orchestrator's failover and timeout handling, and the full API flow for every sample case.
