# Little Link

A URL-shortening workspace built for the APA Insurance Digital Factory assessment. A creator enters a long destination URL, receives a persistent short link, and can copy, search and reuse it. Recipients follow the short link to the original destination.

This is an **assessment prototype with a shared collection**, not an official APA production service. No insurance, pricing or customer-management policies have been invented.

Stack: Java 21, Spring Boot 3.5.16, Spring Data JPA, Jakarta Bean Validation, Actuator, Flyway 11.7.2, H2 2.5.252, Vue 3, Vite 7, Lucide Vue and vite-plugin-pwa.

## Run locally

Prerequisites: **Java 21**, **Node 22.12+** (Node 24 tested), npm, and internet access for the first dependency download. Maven Wrapper 3.9.11 is included. No Docker or cloud account is required.

Backend — terminal 1, from the repository root:

```bash
cd backend
./mvnw spring-boot:run
```

Windows: use `mvnw.cmd spring-boot:run`. If Maven is installed, `mvn spring-boot:run` also works from `backend/`.

In IntelliJ, import/reload `backend/pom.xml` as the Maven project. The run configuration must use main class `com.apa.shortener.Application`, module `little-link`, Java 21, and working directory `$PROJECT_DIR$/backend`. Any old `ApaAssesmentApplication` configuration refers to the previous package and must be replaced. You can also create a fresh configuration using the run icon beside `Application.main()`. A shared **Little Link API** (Maven, Java 21) run configuration is provided in `.run/`; it runs Maven directly from `backend/` without using a stale IntelliJ module classpath. If your Java command still lists root `target/classes` or Spring Boot 4.2 jars, reimport `backend/pom.xml` and select the `little-link` module, or use this Maven configuration.

Frontend — terminal 2, from the repository root:

```bash
cd frontend
npm ci
npm run dev
```

- Workspace: **http://localhost:5173** (use the exact URL printed by Vite).
- API: **http://localhost:8080/api/v1/links**.
- Health: **http://localhost:8080/actuator/health**.
- Short links: **http://localhost:8080/r/{code}**.

The frontend connects **directly** to the backend through CORS. There is no Vite proxy. Default permitted origins are `http://localhost:5173` and `http://localhost:4173`. If you use another hostname or port, configure its exact origin on the backend.

To run the production PWA locally instead of the development frontend:

```bash
cd frontend
npm run pwa
```

Open **http://localhost:4173**, with the backend still running. Use **Install app** when offered or **How to install** for browser-specific instructions. A PWA is installed by the browser; it is not an APK download. Installation on another device requires HTTPS hosting; plain HTTP on a LAN IP is insufficient.

## Implemented workflows

- Create and resolve persistent short links, preserving destination queries and fragments.
- Safe explicit retries using `Idempotency-Key`, including simultaneous requests.
- Shared collection with literal case-insensitive destination search, allowlisted sort, pagination and field selection.
- Typed request/response contracts, field-level validation and correlation-aware errors.
- Responsive Vue workspace with reusable controls, inline errors, loading/empty/error/success states, copy feedback and unsaved-input protection.
- Install guidance, service-worker updates, cached offline shell and disabled offline writes.
- Health endpoint, privacy-conscious logs, safe local configuration, Flyway migrations and isolated tests.

Two practical differentiators are **retry safety** (avoiding duplicate links after uncertain network outcomes) and **literal destination discovery** (`%` and `_` do not turn a URL search into a wildcard query). No synthetic analytics or unnecessary dashboard is included.

## Architecture and structure

```mermaid
flowchart LR
    UI[Vue view and shared components] --> State[Composables]
    State --> HTTP[Central HTTP client]
    HTTP -->|REST + explicit CORS| Controller[REST controllers]
    Controller --> Contract[LinkService interface]
    Contract --> Impl[LinkServiceImpl]
    Impl --> Policy[DestinationPolicy]
    Impl --> Repository[Spring Data JPA repository]
    Repository --> DB[(Persistent H2)]
    Flyway[Flyway migrations] --> DB
```

```text
backend/
  pom.xml, mvnw, mvnw.cmd, .mvn/
  src/main/java/com/apa/shortener/
    Application.java
    config/            # validated origins and explicit CORS
    controller/        # link resources and recipient redirects
    service/           # LinkService use-case interface
      impl/            # transactional workflow implementation
    repository/        # Spring Data JPA interface
    entity/            # encapsulated immutable ShortLink state
    model/             # internal use-case results
    dto/request/       # validated inbound JSON
    dto/response/      # typed outbound JSON
    mapper/            # entity/domain/response mapping
    domain/policy/     # URL invariants and normalization
    exception/         # safe ProblemDetail translation
    filter/            # correlation and response headers
  src/main/resources/db/migration/
  src/test/java/com/apa/shortener/{domain,integration,repository}/
frontend/
  src/
    layouts/           # shared application shell
    views/             # workspace composition
    components/common/ # buttons, input, card, notices, copy, paging, PWA
    components/domain/ # short-link form, collection and row
    composables/       # state, connectivity, cancellation and installation
    services/          # one HTTP client and one links API module
    assets/styles/     # tokens and responsive global styles
  public/icons/
  tests/               # unit/component tests and live HTTP integration
scripts/smoke.py        # isolated runtime and restart checks
.github/workflows/ci.yml
docs/{SPECIFICATION,VERIFICATION,ENGINEERING_REVIEW}.md
```

Controllers inject the `LinkService` interface, never repositories or `LinkServiceImpl`. Constructor injection is used throughout. Transaction boundaries live in the implementation. Failed unique inserts roll back before retry/conflict recovery. The database is the concurrency authority, not an in-process lock. Read use cases are read-only transactions. JPA entities are never serialized as API responses.

There is one page, so Vue Router, a sidebar and a global store would add no business value. No empty architecture packages are included. There are no mutable links, approval transitions or financial calculations; optimistic versions, monetary calculators and approval audit histories are therefore not applicable.

## Configuration and existing data

Backend settings are environment variables. `backend/.env.example` is a reference; Spring does not automatically load `.env` files—export variables in your shell or configure your IDE.

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_ADDRESS` | `127.0.0.1` | local-only binding |
| `SERVER_PORT` | `8080` | API port |
| `DATABASE_URL` | `jdbc:h2:file:./data/shortlinks` | persistent H2 file relative to backend working directory |
| `DATABASE_USERNAME` | `sa` | local demonstration database account |
| `DATABASE_PASSWORD` | empty | local demonstration only; externalize a real secret for hosting |
| `APP_BASE_URL` | `http://localhost:8080` | externally reachable short-link origin, no trailing slash/path |
| `APP_ALLOWED_ORIGINS` | localhost 5173 and 4173 | comma-separated exact frontend origins; wildcards rejected |
| `FLYWAY_BASELINE_ON_MIGRATE` | `false` | deliberate adoption of the known legacy schema only |

Frontend: copy `frontend/.env.example` to `frontend/.env.local` and set `VITE_API_BASE_URL` (default `http://localhost:8080/api/v1`). Vite settings are build-time settings; restart development or rebuild after changing them. This is a public endpoint setting, not a secret.

The old root `data/` directory was **left untouched**. The new independently runnable backend defaults to `backend/data/`. To reuse the original pre-Flyway database, stop the old application, take an offline backup of the root `data/` directory, then run from `backend/`:

```bash
DATABASE_URL=jdbc:h2:file:../data/shortlinks \
FLYWAY_BASELINE_ON_MIGRATE=true \
./mvnw spring-boot:run
```

This opt-in path is only for the known `links` schema from the earlier implementation. Flyway baselines at version 0, preserves the existing table/rows, and adds the query index. Turn baseline adoption off after success. Do not use automatic baselining against an unknown database. A fixture test verifies preservation of a legacy row; the user's original database was not modified during assessment verification.

Flyway owns schema changes; Hibernate only validates. H2 is explicitly pinned to 2.5.252 to retain compatibility with this workspace's database generation. Flyway 11.7.2 reports that H2 2.5.252 is newer than its declared tested range (2.3.232); the migration, JPA, concurrency and restart checks pass locally, but this version combination needs an upstream-supported alignment before production. Other database engines require a tested migration/configuration change. Tests use in-memory databases; the runtime smoke script uses a unique temporary file database.

## API contract

| Method | Path | Result |
|---|---|---|
| POST | `/api/v1/links` | 201 new link; 200 identical key replay; 400 invalid input; 409 conflicting key |
| GET | `/api/v1/links/{code}` | 200 metadata; 404 unknown |
| GET | `/api/v1/links` | paginated collection |
| GET | `/r/{code}` | 302 destination; 404 unknown |
| GET | `/actuator/health` | health only |

```bash
curl -i http://localhost:8080/api/v1/links \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: example-request-001' \
  -d '{"originalUrl":"https://example.com/help/article?source=email#details"}'

curl 'http://localhost:8080/api/v1/links?page=0&size=5&q=example.com&sort=createdAt,desc&fields=code,shortUrl'
```

Creation returns `Location: /api/v1/links/{code}`, `Idempotency-Replayed`, `X-Correlation-ID`, and a body such as:

```json
{
  "code": "aB3dE7gH",
  "originalUrl": "https://example.com/help/article?source=email#details",
  "shortUrl": "http://localhost:8080/r/aB3dE7gH",
  "createdAt": "2026-12-01T10:00:00Z"
}
```

URLs must be absolute HTTP(S), have a valid host/port, and contain no credentials or control characters. Whitespace is trimmed and Unicode URI-encoded; the normalized destination must be at most 4096 characters. The service does not fetch or scan destinations.

Keys are optional, 1–128 characters from letters/digits/`._:-`, and retained with the immutable link. Same key and normalized URL returns identical metadata. A new key or absent key creates a new link, even for the same URL.

List parameters:

- `page`: zero-based, 0–1000000, default 0.
- `size`: 1–100, default 10.
- `q`: literal case-insensitive substring of the destination, ≤4096 characters.
- `sort`: `createdAt`, `originalUrl`, or `code`, followed by `,asc` or `,desc`; default `createdAt,desc`. ID is the stable secondary sort.
- `fields`: comma-separated subset of `code,originalUrl,shortUrl,createdAt`; also supported on metadata retrieval.

Lists return `{ "data": [...], "pagination": { "page": 0, "size": 10, "totalElements": 1, "totalPages": 1, "hasNext": false } }`. Invalid parameters return 400; out-of-range pages return empty data. Offset pages can shift when new links are inserted.

Errors use `application/problem+json` with HTTP status/title/detail/instance, a correlation ID and applicable `fieldErrors`. Storage failures return 503; unexpected errors return a safe 500. Stack traces, SQL and database credentials are never returned. API and redirect responses are `Cache-Control: no-store`.

## Tests, builds and runtime evidence

```bash
# Backend: includes isolated domain, REST, persistence and migration tests
cd backend
./mvnw verify

# Frontend: separate terminal, from repository root
cd frontend
npm ci
npm test
npm run build

# After both builds, from repository root (Python 3, Linux/macOS)
python3 scripts/smoke.py
```

The smoke script starts its own processes on available loopback ports, creates an isolated temporary database, checks HTTP contracts/CORS/PWA assets, runs Vue component tests against the **real API**, restarts the backend to verify persistence, and stops only the processes it created. It prints the temporary log/evidence location. Live component tests use jsdom and real HTTP; they do not claim actual browser layout or CORS enforcement.

To run just the live integration suite against a running backend:

```bash
cd frontend
npm run test:integration
```

Executable backend: `java -jar backend/target/little-link-1.0.0.jar` (from root, this uses root-relative `data/`; preferably run `java -jar target/little-link-1.0.0.jar` from `backend/`). Serve `frontend/dist` separately with HTTPS for hosted PWA use. Do not expose Vite's development server as a production server.

See [verification evidence](docs/VERIFICATION.md), [business specification](docs/SPECIFICATION.md), and [engineering review](docs/ENGINEERING_REVIEW.md). GitHub Actions is configured; remote CI has not been triggered or verified. No commit, push, publication or deployment was performed.

## PWA verification and limitations

The production build generates a manifest, actual 192×192 and 512×512 PNGs, a maskable icon, and a service worker. The worker caches only the shell/assets and only falls back to HTML on the application root/index page. API requests and redirects are network-only. No URLs are stored in localStorage or IndexedDB. Already-loaded collection rows remain in memory offline; an offline reload shows the shell, not a cached private collection. Writes are disabled offline and never queued. Reconnection refreshes the collection.

Browser checklist: visit production preview online; inspect service-worker activation and manifest; install where supported; reload after activation; switch offline and reload `/`; confirm the shell/notice and disabled create/search; reconnect and verify refresh; deploy a second build and exercise the update prompt. Test desktop, 390px mobile layout, keyboard focus, screen-reader feedback and clipboard denial.

Actual browser access was unavailable in this environment. Browser installation, worker activation, offline reload and rendered accessibility/responsiveness are **NOT VERIFIED**. Build and HTTP asset checks are separate evidence, not a substitute.

## Security and production scope

This shared loopback demonstration has no authentication or ownership model. CORS is not authentication. Do not use confidential/customer data or signed/token-bearing URLs. Public hosting requires identity/access design, rate limiting, abuse response, destination threat policy, TLS, backups/restore testing, retention and monitoring. The shortener intentionally redirects to user-selected websites; it does not guarantee their safety.

The API uses validated inputs, parameterized JPA queries, uniqueness constraints, immutable link state, explicit CORS, safe headers/errors, limited Actuator and correlation-aware logs without full destinations. There are no cookies or sessions, so no cookie-based CSRF workflow is introduced. UI interpolation escapes destination text. No real customer seed data, cloud credentials or database files are tracked.

Operational limitations: H2 is for a single local instance; clustered database deployment is unverified. Literal substring search scans data; large datasets require measured indexing/search changes and possibly cursor pagination. No formal security penetration test, load test, full accessibility audit or backend dependency advisory scan was completed. Material risks are recorded in the engineering review.
