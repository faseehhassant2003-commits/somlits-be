# SOMLITS Backend | ID module

**Review reference** - SOMLITS PRD 01, *The id module* (`PRD-01-id-module.docx`, draft v0.1, 25 December 2026). Developer A, Sprint S0.

The ID module issues 14 types of IDs and validates 16. It runs inside `core-app`. For example, when registration approves an owner, it sends the region and a unique approval key. If the connection drops, it can retry with the same key and get the original ID.

**Local verification** — 76 tests passed and the optional performance test was skipped in the recorded Maven `clean verify` run. JaCoCo measured 96.9% line coverage and 90.8% branch coverage for the ID module. The REST endpoints are for internal development only until shared authentication is available.

## What is implemented

### ID formats and counters (PRD sections 3-5)

Each ID type has its own counter. The counter scope determines when a separate sequence starts. For example, owners in regions `07` and `08` have separate sequences. Import authorities share one sequence across countries.

| Kind | Example | Counter scope | PRD reference |
| --- | --- | --- | --- |
| OWNER | `SO-07-0000001-1` | Region | FR-UR-11, 12 |
| KEEPER | `KP-07-0003105-7` | Region | FR-UR-12, 13 |
| PIN (premises) | `0703000018` | Region and district | FR-UR-19 |
| BUSINESS | `SOB-000000001` | National | FR-UR-14 |
| LICENCE | `TRD-07-00001` | Region | FR-UR-14 |
| TABLET | `TAB-0001` | National | FR-UR-15 |
| IMPORT_AUTHORITY | `IA-0001-KE` | National | FR-UR-16 |
| HELPDESK | `HDA-0001` | National | FR-UR-16 |
| SOC | `SOCA-0001` | National | FR-UR-16 |
| HERD | `HRD-07-000001` | Region | Section 5.1 |
| PERMIT | `MP-07-2026-000001` | Region and year | Section 5.1 |
| TRANSFER | `TR-26-000001` | Year | Section 5.1 |
| CONSIGNMENT | `CNS-2026-000001` | Year | Section 5.1 |
| EXPORT_CERT | `SO-KE-2026-000001` | Country and year | Section 5.1 |

OWNER, KEEPER and PIN use a Luhn check digit to catch typing errors. IDs are stored as text to retain leading zeros. Validation checks format and any check digit. It does not confirm that an ID was issued.

ANIMAL IDs come from RFID tags (FR-UR-19). Tablets generate TMP IDs offline (FR-UR-17). The module validates both and rejects requests to issue them.

### Code and database flow (PRD sections 6-10)

| Where to look | Responsibility |
| --- | --- |
| [api](modules/id-svc/src/main/java/so/molfr/somlits/id/api) | Other modules call `IdClient.issue(...)` or `isValid(...)`. `LocalIdClient` connects these calls to the implementation. `IdController` handles HTTP requests and `IdExceptionHandler` maps errors. |
| [application](modules/id-svc/src/main/java/so/molfr/somlits/id/application) | `IssueId` validates requests, handles retries and issues IDs within a transaction. `IssueIdResponse.created` tells the controller whether to return 201 or 200. |
| [domain](modules/id-svc/src/main/java/so/molfr/somlits/id/domain) | `IdKind` holds each format pattern, sequence width, counter type and check digit flag. `IdScope` selects the counter. `IdFormatter` builds and validates IDs using `CheckDigit` where required. `IdStore` defines the database operations. |
| [infra](modules/id-svc/src/main/java/so/molfr/somlits/id/infra) | `JdbcIdStore` runs the PostgreSQL queries using Spring `JdbcClient`. |
| [Flyway migration](modules/id-svc/src/main/resources/db/migration/identity/V1__create_id_tables.sql) | Creates the `identity` schema, counters, issued records and uniqueness constraints. |

1. **Check the request key (US-INT-01).** A matching retry returns the saved number. Changing the kind or relevant region, district or country returns `KEY_REUSED`. The PRD requires retries within 72 hours. The current implementation retains keys beyond this period.
2. **Allocate the next number (FR-UR-18).** PostgreSQL increments `identity.id_sequence` in one statement and locks the counter row until the transaction ends. New yearly IDs use Mogadishu time. A retry after New Year keeps the original ID.
3. **Save the result.** `identity.id_issued` stores the ID, kind, scope, sequence, request key, issuer and time. If two requests use the same key concurrently, the unique key allows one saved record. The other request reads that record. Sequence gaps are allowed.
4. **Handle failure (ID-P1).** If the counter exceeds its width, issuance fails with `SEQUENCE_FULL`. If the caller rolls back, the counter change and issued record roll back together.
5. **Log successful issuance (PRD section 11).** After commit, `IssueId` logs the ID kind, counter scope, issued number and correlation ID. It reuses the current correlation ID or generates one for this issuance. Each new number above 90% of counter capacity triggers a warning. Retries do not produce another issuance log.

## Run and check locally (PRD sections 9 and 12)

Use Java 21 and PostgreSQL. Create `somlits_dev` on `localhost:5432`. Set `DB_USERNAME` and `DB_PASSWORD` in your local IntelliJ run configuration. Keep credentials out of Git. Run [CoreApplication](services/core-app/src/main/java/so/molfr/somlits/CoreApplication.java). Flyway applies the migration on startup.

Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) or see the [OpenAPI contract](contracts/openapi/id-svc.yaml).

1. Send `POST /v1/ids` with header `Idempotency-Key: registration:approval-001` and body `{"kind":"OWNER","region":"07"}`. A new key returns `201`. With an empty counter the response is `{"kind":"OWNER","value":"SO-07-0000001-1"}`.
2. Repeat the request. Expect `200` with the same ID. Change only the region to `08` and expect `422 KEY_REUSED`.
3. Try [GET /v1/ids/validate](http://localhost:8080/v1/ids/validate?kind=OWNER&value=SO-07-0000001-1). Expect `{"valid":true}`.

Errors use RFC 9457 problem details with a `code` field. HTTP 400 covers `MISSING_KEY`, `UNKNOWN_KIND`, `BAD_SCOPE` and `NOT_ISSUABLE`. HTTP 422 covers `KEY_REUSED` and `SEQUENCE_FULL`.

## Test coverage by PRD case (section 13.2)

The 18 PRD cases are covered across several test classes. The run included 75 passing ID module tests and one application startup test. The optional performance test ran separately.

| PRD case | What is checked | Test class |
| --- | --- | --- |
| TC-UR-001-003 | First and second OWNER IDs for region 07, first PIN for region 07 and district 03 | [IssueIdIntegrationTest](modules/id-svc/src/test/java/so/molfr/somlits/id/application/IssueIdIntegrationTest.java) |
| TC-UR-004-005 | Retry returns 200 and the same ID without advancing the counter. Changing the region returns 422. | [IdApiTest](modules/id-svc/src/test/java/so/molfr/somlits/id/api/IdApiTest.java), IssueIdIntegrationTest |
| TC-UR-006-007 | 100 different keys give 100 unique numbers. 20 concurrent calls with one key give one saved ID. | IssueIdIntegrationTest |
| TC-UR-008-013 | Valid OWNER, PIN and KEEPER examples, swapped digits, short ID and incorrect PIN check digit | [IdFormatterTest](modules/id-svc/src/test/java/so/molfr/somlits/id/domain/IdFormatterTest.java) |
| TC-UR-014-015 | Reject ANIMAL issuance and missing or single-digit OWNER regions | [IssueIdTest](modules/id-svc/src/test/java/so/molfr/somlits/id/application/IssueIdTest.java), IdApiTest |
| TC-UR-016 | TABLET counter stays at 9999 when the next request fails | IssueIdIntegrationTest, IdApiTest |
| TC-UR-017 | A permit issued at 22:00 UTC on 31 December 2026 carries the year 2027 | IssueIdTest |
| TC-UR-018 | Caller rollback leaves no issued record or counter change | IssueIdIntegrationTest |

[CheckDigitTest](modules/id-svc/src/test/java/so/molfr/somlits/id/domain/CheckDigitTest.java) and [IdScopeTest](modules/id-svc/src/test/java/so/molfr/somlits/id/domain/IdScopeTest.java) cover the underlying rules. The 12 MockMvc cases in `IdApiTest` use a mocked store. The integration tests use real PostgreSQL in Testcontainers. [CoreApplicationTest](services/core-app/src/test/java/so/molfr/somlits/CoreApplicationTest.java) starts the application with a database container and checks Swagger UI and the contract.

[IdKindTest](modules/id-svc/src/test/java/so/molfr/somlits/id/domain/IdKindTest.java) checks the ID rules and the shared import authority counter. [IssuanceLogTest](modules/id-svc/src/test/java/so/molfr/somlits/id/application/IssuanceLogTest.java) checks logging on commit, rollback and retry, the warning threshold and the fallback correlation ID.

### Coverage (PRD section 13.1)

| Measure | Covered | Result |
| --- | ---: | ---: |
| ID module executable lines | 251/259 | 96.9% |
| ID module branches | 119/131 | 90.8% |
| New or changed executable lines since `39fd198` | 113/115 | 98.3% |

The last row compares the Git diff with JaCoCo line data for this refactor. It exceeds the proposed 80% target for new code.

### Run verification

Start Docker Desktop and run from the project root in PowerShell. The Maven wrapper downloads Maven. The tests use temporary databases.

```powershell
.\mvnw.cmd -B clean verify
```

If Docker rejects the older client API or PostgreSQL rejects `Asia/Calcutta`, the following command worked on the Windows development machine.

```powershell
.\mvnw.cmd -B clean verify "-Dapi.version=1.44" "-Duser.timezone=Asia/Kolkata"
```

After verification, open the ID module coverage report from the project root in PowerShell.

```powershell
Start-Process .\modules\id-svc\target\site\jacoco\index.html
```

### Optional performance test (PRD section 11)

[IdPerformanceTest](modules/id-svc/src/test/java/so/molfr/somlits/id/application/IdPerformanceTest.java) runs 10 warm-up calls in region `08`, then times 100 sequential OWNER requests in region `07` with distinct keys. It measures `IdClient.issue()` through the PostgreSQL commit, excluding HTTP and container startup. The test uses a temporary PostgreSQL 17 database and runs only when enabled.

| Local result | Measurement |
| --- | ---: |
| Calls under 200 ms | 100/100 (target 95/100) |
| Average | 20.96 ms |
| 95th percentile | 65.32 ms |
| Slowest call | 128.39 ms |

All 100 IDs were valid, unique and saved. To repeat the measurement with JaCoCo disabled, run this command from the project root and look for `ID_PERF` in the output.

```powershell
.\mvnw.cmd -B -pl modules/id-svc -am test '-Dtest=IdPerformanceTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-Did.performance=true' '-Djacoco.skip=true' '-Dapi.version=1.44' '-Duser.timezone=Asia/Kolkata'
```
