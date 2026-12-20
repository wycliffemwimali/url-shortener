# Little Link — assessment specification

## 1. Context, actors and scope
The supplied requirement is: take a long URL from a frontend, create a shorter shareable link through an API, and resolve that link to its destination. This is an APA Digital Factory assessment prototype, not an official insurance product. No insurance pricing, policy administration, customer identity or financial decision rules were supplied.

Actors: a link creator submits and retrieves links; a recipient opens a short link; a local operator starts the application and checks health. The demo has one shared collection, no authenticated ownership. Do not submit confidential or signed/token-bearing URLs. Public multi-user deployment requires access and abuse controls first.

The workspace contains an earlier implementation and saved H2 data. Preserve that data and evolve the working application rather than treating “clean workspace” as permission to delete it.

## 2. Requirements and priorities
- BR-001/P0: a creator submits an absolute HTTP(S) URL and receives a working short URL.
- FR-001/P0: persist link creation; retrieve metadata; redirect recipients without altering destination query or fragment.
- FR-002/P0: support optional idempotency keys, with safe retries and conflict detection.
- FR-003/P0: expose versioned resources, bounded database pagination, literal case-insensitive destination search, allowlisted sorting and field selection.
- FR-004/P0: responsive Vue frontend consumes the real API directly through explicit CORS; shared components/layout/composables avoid duplication.
- FR-005/P0: installable PWA assets, production service worker, offline shell, network-only API access, disabled offline writes and install guidance.
- NFR-001/P0: Java 21, Spring Boot 3.5.x, JPA, Bean Validation, Flyway, Actuator; separate backend/frontend monorepo; typed DTOs and controller → service interface → implementation → repository.
- NFR-002/P0: validated configuration, database constraints, transactional writes, structured safe errors, field errors, request correlation, loopback defaults and restricted health exposure.
- NFR-003/P0: isolated automated tests, reproducible builds, actual runtime checks and honest verification evidence.
- NFR-004/P0: readable enterprise UI, accessible labels/focus, loading/empty/error states, copy feedback, request timeout/cancellation and stale-response protection.
- P1: deterministic retry safety and literal URL discovery are the two useful differentiators; no speculative analytics or dashboard.
- P2: lightweight CI if core workflows pass. No deployment, commits or push without authorization.

## 3. Domain dictionary and lifecycle
One immutable aggregate, **ShortLink**, no relationships:

| Field | Type | Rule |
|---|---|---|
| id | generated Long | internal primary key; never a business reference |
| code | String, 8 base62 characters for new links | random public identifier; unique; existing codes preserved |
| originalUrl | String, ≤4096 after normalization | required HTTP(S), valid host/port, no credentials or control characters |
| createdAt | UTC offset timestamp, microsecond precision | immutable; identical in creation and replay responses |
| idempotencyKey | optional String, ≤128 | unique, restricted ASCII; internal only |

Lifecycle: nonexistent → persisted active link. Links cannot be edited, deleted or expired in this scope. There are no financial calculations, approval transitions, parent relationships, or mutable records needing optimistic versions.

## 4. Rules and workflows
RULE-001: trim surrounding whitespace, URI-encode Unicode, validate normalized length before persistence. Reject unsupported schemes, malformed hosts, credentials, literal/encoded control characters and invalid ports. Do not fetch destination URLs (no server-side crawling).
RULE-002: generate secure random codes; database uniqueness is authoritative. On code collision, retry a bounded number of times in fresh transactions.
RULE-003: the same idempotency key and normalized destination returns the same persisted resource; a different destination returns 409. No key means a new resource, even for an existing destination. Retain keys as long as links. Concurrent creation must not cause duplicate effects.
RULE-004: page ≥0, bounded upper limit 1,000,000; size 1–100 (default 10). Search is literal and case-insensitive, not wildcard syntax. Sorting uses allowed fields with internal id as stable secondary order. Sparse fields never expose internal keys or IDs.
RULE-005: no offline write queue or automatic mutation retry. The frontend retains a key after an uncertain result and lets the user retry explicitly.
RULE-006: read and write API responses are no-store. Logs contain codes/correlation IDs, not full destination URLs. CORS permits configured exact frontend origins only.

Creator workflow: enter destination → validate → transactionally persist → show short link → copy/open → find it again in collection. Failure keeps user input and provides actionable feedback. Recipient workflow: code lookup → 302 Location or 404. Operational workflow: start with validated environment → migrate/validate schema → health check → serve API.

## 5. API contract
| Method / path | Input | Response / status |
|---|---|---|
| POST /api/v1/links | `{ "originalUrl": "https://example.com/help?a=1#top" }`; optional Idempotency-Key | LinkResponse; 201 + Location; 200 on replay; 400 validation; 409 key conflict |
| GET /api/v1/links/{code} | optional fields | LinkResponse; 200 / 400 / 404 |
| GET /api/v1/links | page, size, q, sort (createdAt/ code/ originalUrl with asc/desc), fields | `{data:[LinkResponse],pagination:{page,size,totalElements,totalPages,hasNext}}` |
| GET /r/{code} | public code | 302 with exact normalized destination; 404 unknown |
| GET /actuator/health | none | health status only; no configuration/database details |

LinkResponse: code, originalUrl, shortUrl, createdAt. Error: application/problem+json with status/title/detail/instance, correlationId and optional fieldErrors. No persistence entities returned. CORS exposes Location, Idempotency-Replayed and X-Correlation-ID.

## 6. Acceptance criteria and traceability
| ID | Requirement | Given / When / Then | Verification |
|---|---|---|---|
| AC-001 | BR-001, FR-001 | Given a valid long URL, when submitted, then 201 returns a unique short URL and metadata, and opening it redirects with query/fragment preserved. | HTTP integration + runtime smoke |
| AC-002 | FR-001 | Given a persisted link, when the process restarts with the same database, then it still resolves. | restart smoke test |
| AC-003 | FR-002 | Given an existing key, when the same normalized request is retried sequentially or concurrently, then one resource exists; another URL with that key gets 409. | real-database HTTP concurrency test |
| AC-004 | RULE-001, NFR-002 | Given missing, malformed, unsafe or oversized URL input, when submitted, then 400 and actionable field errors are returned without a row being created. | DTO/domain + HTTP tests |
| AC-005 | FR-003 | Given several links, when filtering/paging/sorting/projecting, then bounded correctly ordered matching data is returned; unsupported query values get 400 and unknown links get 404. | HTTP tests |
| AC-006 | FR-004, NFR-004 | Given the UI and running backend, when the form is submitted, then a real result appears; copy/search/page controls work; repeated clicks cannot create duplicate requests. | frontend tests + browser if available |
| AC-007 | FR-005 | Given a production build and online visit, when installation is supported, then valid manifest/icons/SW are available; offline reload shows the shell and disallows writes; API/redirect routes never fall back to HTML. | build inspection + browser if available |
| AC-008 | NFR-002 | Given allowed/disallowed frontend origins, when a preflight is made, then only allowed origins succeed; API responses are no-store and carry correlation IDs; only health is exposed. | HTTP integration + smoke |
| AC-009 | NFR-001 | Given the source tree, when inspected, then controllers inject service interfaces, JPA repositories sit behind implementations, DTOs define API contracts, and Flyway owns DDL. | architecture review + startup validation |
| AC-010 | NFR-003 | Given clean build outputs, when documented commands run, then isolated backend/frontend tests and production builds pass. | local builds; CI configured separately |
| AC-011 | NFR-004, RULE-005 | Given timeout, offline state or out-of-order responses, when requests complete/fail, then input survives, stale results do not overwrite newer data, retries are explicit and errors are accessible. | frontend tests |

## 7. Architecture, pages and assumptions
Single creator workspace page: entry form, success result, shared searchable/sortable collection, pagination, installation and connection feedback. No router/sidebar/dashboard without multiple genuine user journeys. Vue components own presentation; a composable owns request state; a single HTTP client owns timeout/error handling. Vue connects directly to the backend; no Vite proxy.

Java package com.apa.shortener. Service interfaces live directly in service/ (as explicitly required by sections 6–7); implementations in service/impl/. No redundant contracts subpackage or empty policy/calculator layers. JPA repository is an interface. Domain URL validation has a dedicated policy. No public authentication is invented: this is a loopback shared demonstration.

H2 is the local persistent database and isolated in-memory test database. Migration adoption of a pre-existing database is opt-in and documented; never delete or recreate user data. Substring search is bounded but full-scan; this is acceptable for a small collection. No financial, compliance audit, ownership, deletion or distributed-infrastructure rules were supplied. Production authentication, abuse rate limits, threat scanning, backups, retention and load testing are deferred and must be explicit in the engineering review.

Implementation sequence: specification → structure/JPA/migrations/validation → API tests → direct CORS frontend and design tokens → production PWA build → HTTP/runtime/persistence checks → evidence/documentation/CI.
