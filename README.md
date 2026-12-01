# Little Link

A small URL shortener built with Java 17+, Spring Boot, JDBC, and H2. The responsive frontend is a Vue 3 progressive web app built with Vite and served by Spring Boot. Shared components, composables, and a central API client keep the UI implementation reusable.

## Run

Build the Vue frontend first (Node 22.12+ and npm):

```bash
npm ci --prefix frontend
npm run build --prefix frontend
```

```bash
./mvnw spring-boot:run
# Or, with Maven installed:
mvn spring-boot:run
```

Open **http://localhost:8080**. Links persist in `./data/shortlinks.mv.db` across restarts. Tests use a separate in-memory database.

```bash
npm run test --prefix frontend
mvn clean test
mvn package
java -jar target/apa-assesment-0.0.1-SNAPSHOT.jar
```

Set `APP_BASE_URL` to the externally accessible origin when changing the port or deploying:

```bash
APP_BASE_URL=https://links.example.com java -jar target/apa-assesment-0.0.1-SNAPSHOT.jar
```

`DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` configure H2 storage. The SQL uses H2 syntax; another database requires a schema/query migration. Use HTTPS when deploying; browser clipboard support requires a secure context (localhost works for development).

## Frontend

Vue source lives only in `frontend/`; its generated `dist/` is copied into the jar by Maven. Run `npm run build --prefix frontend` before backend tests or packaging, and rebuild after frontend changes. The legacy static implementation has been removed.

For live UI development, start the backend and run `npm run dev --prefix frontend`. Vite proxies API requests to port 8080. See [frontend/README.md](frontend/README.md) for the component structure, installation, offline behavior, and PWA verification steps.

For a local installable preview, run `npm run pwa --prefix frontend` and open `http://localhost:4173`. The installation controls offer browser-specific instructions when a native prompt is unavailable.

The app caches its shell for offline launch. API operations and redirects remain network-only. The UI indicates connectivity and offers install/update controls when supported by the browser.

## Backend structure

```text
com.example.apaassesment/
├── ApaAssesmentApplication.java
├── controller/
│   ├── LinkController.java
│   └── RedirectController.java
├── dto/
│   ├── request/CreateLinkRequest.java
│   └── response/
│       ├── LinkResponse.java
│       ├── LinkPageResponse.java
│       └── PaginationResponse.java
├── service/
│   ├── LinkService.java                  # interface
│   └── impl/LinkServiceImpl.java         # business logic
├── repository/LinkRepository.java        # JDBC queries
├── model/                               # internal link and operation results
├── mapper/LinkResponseMapper.java
└── exception/ApiExceptionHandler.java
```

Controllers depend on the `LinkService` interface through constructor injection; Spring supplies `LinkServiceImpl`. The implementation owns validation, URL generation, idempotency, and transaction boundaries, and delegates SQL to the repository. Internal models are separate from API DTOs.

`CreateLinkRequest` defines the accepted JSON body. `LinkResponse`, `LinkPageResponse`, and `PaginationResponse` define the returned JSON. The mapper converts internal links to response DTOs and omits unselected fields without exposing database details. The exception handler returns standard problem details.

## API contract

| Method | Resource | Behavior |
| --- | --- | --- |
| POST | `/api/v1/links` | Create a short link |
| GET | `/api/v1/links/{code}` | Retrieve link metadata |
| GET | `/api/v1/links` | List, filter, paginate, and select fields |
| GET | `/r/{code}` | Redirect to the original URL with `302 Found` |

### Create

```bash
curl -i http://localhost:8080/api/v1/links \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: request-123' \
  -d '{"originalUrl":"https://example.com/articles/a-long-page?source=newsletter"}'
```

Response: `201 Created`, `Location: /api/v1/links/{code}` and:

```json
{
  "code": "aB3dE7gH",
  "originalUrl": "https://example.com/articles/a-long-page?source=newsletter",
  "shortUrl": "http://localhost:8080/r/aB3dE7gH",
  "createdAt": "2026-12-01T10:00:00Z"
}
```

Only absolute HTTP(S) URLs with a valid host, no embedded credentials, and a maximum length of 4096 characters are accepted. Surrounding whitespace is removed and Unicode is ASCII-encoded. The server does not fetch destinations.

The optional `Idempotency-Key` is 1–128 characters: letters, digits, `.`, `_`, `:`, or `-`. A retry with the same key and normalized URL returns the same resource with `200 OK` and `Idempotency-Replayed: true`. Reusing a key for another URL returns `409 Conflict`. Keys are stored atomically alongside links and retained indefinitely. Without a key, each POST creates a new resource, even for the same URL.

Creation is serialized within this single application instance, including transaction commit. Unique database constraints protect codes and keys. Distributed deployment would require database-coordinated conflict handling in place of the process-local serialization.

### List and retrieve

```bash
curl 'http://localhost:8080/api/v1/links?page=0&size=5&q=example.com&fields=code,shortUrl'
curl 'http://localhost:8080/api/v1/links/aB3dE7gH?fields=originalUrl,shortUrl'
```

- `page`: zero-based, default `0`, range `0–1000000`.
- `size`: default `10`, range `1–100`.
- `q`: case-insensitive literal substring of the destination URL, maximum 4096 characters. `%` and `_` are literal characters.
- `fields`: comma-separated subset of `code,originalUrl,shortUrl,createdAt`. All fields are returned by default; unknown or empty field names return `400`.

```json
{
  "data": [{"code":"aB3dE7gH","shortUrl":"http://localhost:8080/r/aB3dE7gH"}],
  "pagination": {
    "page": 0,
    "size": 5,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  }
}
```

Results are ordered newest first by database ID. Pages beyond the last page return an empty array. Offset pagination is appropriate for this small collection; concurrent inserts can move items between pages, and cursor pagination would be preferable for a large, frequently changing collection.

### Errors

Errors use `application/problem+json` with HTTP status, title, and detail. Malformed JSON, invalid URLs or query parameters return `400`; unknown links return `404`; idempotency conflicts return `409`. Unsupported HTTP methods and media types use standard Spring MVC errors.

## Design decisions

- Resource-oriented routes use nouns and HTTP method semantics. Breaking API changes can be introduced under `/api/v2` while existing `/r/{code}` links remain stable.
- Random eight-character base62 codes use `SecureRandom`, a collision check, and a database uniqueness constraint.
- Creation returns synchronously because it only validates input and writes a database row. The frontend uses asynchronous `fetch`, loading/error states, and aborts stale search requests. A queue and `202 Accepted` are unnecessary for this operation; they would fit future bulk imports or destination analysis.
- URLs are inserted into the DOM as text, never as HTML. Query values use SQL parameters. The public origin is configured rather than derived from an untrusted Host header.
- This is a shared, single-instance assessment application: all saved URLs appear in its collection. It does not implement users, private collections, expiry, abuse prevention, or rate limiting. Those are deployment-specific follow-up work before offering a public service.

## Verification

Integration tests exercise the application over HTTP, covering creation, metadata, exact redirects, idempotent retries and conflicts, simultaneous retries, pagination, filtering, field selection, invalid inputs, missing links, and frontend asset delivery.

Frontend architecture follows [Vue composables guidance](https://vuejs.org/guide/reusability/composables.html); service-worker generation and update prompts use [Vite PWA](https://vite-pwa-org.netlify.app/guide/service-worker-strategies-and-behaviors).
