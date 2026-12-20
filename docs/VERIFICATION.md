# Verification report

Verified locally on 2026-12-01. This report describes actual execution, not planned coverage. Machine-readable counts and runtime check names are in [evidence/verification-summary.json](evidence/verification-summary.json).

## Results

| Check | Result | Actual evidence |
|---|---|---|
| Java/backend compilation | PASS | Java 21.0.13; Spring Boot 3.5.16; `mvn -f backend/pom.xml verify` exit 0 |
| Backend tests | PASS | 22 tests, 0 failures/errors/skips: DestinationPolicyTest 11, LinkApiIntegrationTest 8, LinkPersistenceTest 2, LegacyMigrationTest 1 |
| Executable jar | PASS | `backend/target/little-link-1.0.0.jar`, started twice by runtime smoke |
| Frontend unit/component tests | PASS | `npm test --prefix frontend`: 16 tests across 3 suites, all passed |
| Frontend production build | PASS | `npm run build --prefix frontend`: Vue bundle, manifest and service worker generated |
| Live frontend/API integration | PASS | 3 tests in `frontend/tests/integration/live-api.spec.js`, actual HTTP, no HTTP mocks |
| Runtime health/API/CORS | PASS | `python3 scripts/smoke.py`, 8 check groups passed |
| Persistence after process restart | PASS | same URL/code/timestamp returned after full Java process restart using the same isolated file DB |
| Legacy migration fixture | PASS | known pre-Flyway table adopted; original row retained; second migration run applies zero migrations |
| Original user database | NOT VERIFIED | left untouched in root `data/`; fixture migration is not a migration of the user's file |
| Maven wrapper | PASS | `backend/mvnw --version` resolves Maven 3.9.11 on installed Java 21 |
| npm lockfile clean install | PASS | `npm ci --prefix frontend --offline --no-audit --no-fund` using populated cache; see execution note below |
| Production npm advisory check | PASS | `npm audit --omit=dev`: 0 advisories reported at verification time; not a guarantee of absence of vulnerabilities |
| Git whitespace/source checks | PASS | `git diff --check`; no tracked secrets/database/node_modules/target artifacts found in checked patterns |
| Remote GitHub Actions | NOT VERIFIED | CI file created, never pushed/triggered |
| Browser rendering/accessibility | NOT VERIFIED | browser access host unavailable; no screenshots fabricated |
| Browser install/offline/update behavior | NOT VERIFIED | generated and HTTP-served assets verified; no actual browser worker activation/installation/offline reload available |

Backend tests use `application-test.yml` and isolated memory databases. Smoke tests use `/tmp/little-link-smoke-…/links`; no real user data is used or removed. The successful smoke evidence directory for this execution is `/tmp/little-link-smoke-rvlw46if/`. These temporary paths are environment-specific; rerunning the script prints fresh evidence locations.

## Requirements verification matrix

| Requirement ID | Acceptance criterion | Implementation status | Verification method | Result | Evidence or limitation |
|---|---|---|---|---|---|
| BR-001 / FR-001 | AC-001: valid URL produces a working short link | IMPLEMENTED | real HTTP integration + runtime + live Vue test | PASS | 201/Location, metadata, exact 302 destination including query/fragment |
| FR-001 | AC-002: persisted links survive restart | IMPLEMENTED | separate Java process restart with same file database | PASS | smoke compares original and persisted metadata and Location |
| FR-002 | AC-003: sequential/concurrent retries preserve one resource; conflicting URL rejected | IMPLEMENTED | six simultaneous HTTP requests + replay/conflict tests | PASS | one 201, five 200, one code; conflicting key 409 |
| RULE-001 / NFR-002 | AC-004: invalid URLs rejected with field feedback | IMPLEMENTED | domain boundaries, REST tests and live Vue validation | PASS | blank, unsupported schemes, credentials, ports, control characters, Unicode expansion and 4096 boundary |
| FR-003 | AC-005: bounded filtered/sorted/projected collection | IMPLEMENTED | database-backed HTTP tests and runtime | PASS | literal `%`/`_`, newest/URL order, bounds, projection, unknown sort and 404 |
| FR-004 / NFR-004 | AC-006: frontend uses actual API and shows workflow feedback | IMPLEMENTED | mounted Vue component + real API | PASS | create, result display, search and redirect; copy-fallback unit test; duplicate-submission guard source-reviewed |
| NFR-004 | AC-006: rendered responsive and accessible interaction | IMPLEMENTED | semantic source/component review; actual browser unavailable | NOT VERIFIED | mobile CSS/ARIA/focus implemented, visual/keyboard/screen-reader audit outstanding |
| FR-005 | AC-007: valid production manifest/icons/worker/shell caching policy | IMPLEMENTED | build and HTTP asset checks | PASS | standalone manifest; actual PNG header dimensions; generated worker precache and navigation allowlist |
| FR-005 | AC-007: browser installation, offline reload and updates | IMPLEMENTED | actual browser required | NOT VERIFIED | install state unit tests pass; does not establish native browser behavior |
| NFR-002 | AC-008: restricted CORS/cache/health/correlation | IMPLEMENTED | REST integration and runtime preflight | PASS | configured origin accepted, other origin 403, no-store, correlation ID, env endpoint 404 |
| NFR-001 | AC-009: interface-based architecture and migrations | IMPLEMENTED | source inspection + JPA/Flyway startup + rollback/uniqueness tests | PASS | controller imports interfaces; no repository access; JPA entity not public DTO |
| NFR-003 | AC-010: reproducible isolated test/build commands | IMPLEMENTED | Maven verify, npm ci/test/build, wrapper version | PASS | local execution; remote CI NOT VERIFIED |
| NFR-004 / RULE-005 | AC-011: timeout/offline/stale response handling | IMPLEMENTED | unit/component tests and API client tests | PASS | timeout abort, no automatic POST retry, explicit retry reuses key, stale search discarded, offline write blocked, reconnect refresh |

## Runtime smoke observations

1. Backend started on a dynamically allocated loopback port, applied two migrations, validated JPA mappings and returned `{"status":"UP"}`.
2. Creation returned 201, Location, no-store and the supplied safe correlation ID. Redirect returned 302 with the expected destination.
3. Retry returned 200 and identical metadata; changed payload returned 409; invalid scheme returned 400/fieldErrors; missing code and unexposed management route returned 404.
4. Filtered paginated sparse response contained the expected result and sort order.
5. Exact frontend-origin preflight succeeded; a foreign origin was rejected.
6. Production preview started and served the shell, manifest, generated worker and correctly sized PNGs.
7. Real-network Vue integration passed 3 tests (creation/search/redirect, backend field validation without losing text, and CORS preflight).
8. Backend stopped gracefully and restarted; persisted metadata and redirect were unchanged. Owned smoke processes were stopped afterwards.

## Defects found and resolved during verification

- A custom filter initially shared Spring's `requestContextFilter` bean name; renamed to `CorrelationFilter`, then full backend suite passed.
- Live test configuration initially merged unit test include patterns; isolated the live suite.
- jsdom's AbortSignal was incompatible with Node's native fetch; a test-only web environment preserves Node's matching fetch/cancellation classes. Requests remain real. This was a harness failure, not suppressed by HTTP mocks.
- The sandbox blocked esbuild's binary check during npm ci; the same clean-install command was rerun with execution permission outside the sandbox. No application dependency workaround was introduced.

## Remaining limitations

No actual browser, load test, penetration test, full WCAG audit, remote CI execution, production database compatibility run or backend dependency advisory scan was completed. Flyway warns that the retained H2 2.5.252 version is newer than its declared tested range; local migrations/JPA/restart/concurrency pass, but production version alignment is outstanding. No public deployment or authentication claims are made.

## Reproduce

Use the root README commands: backend `./mvnw verify`; frontend `npm ci`, `npm test`, `npm run build`; root `python3 scripts/smoke.py`. The runtime script requires Python 3 and a POSIX platform. Standard backend/frontend development works independently. Do not run live integration against a valuable production collection; it creates fictional example.com links.
