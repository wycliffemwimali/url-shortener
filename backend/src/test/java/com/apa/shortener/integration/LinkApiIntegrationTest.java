package com.apa.shortener.integration;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LinkApiIntegrationTest {
    @LocalServerPort int port;
    final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
    final ObjectMapper json = new ObjectMapper();

    HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
    HttpResponse<String> create(String url, String key) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/links"))
                .header("Content-Type", "application/json");
        if (key != null) builder.header("Idempotency-Key", key);
        return client.send(builder.POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("originalUrl", url)))).build(), HttpResponse.BodyHandlers.ofString());
    }
    JsonNode body(HttpResponse<String> response) throws Exception { return json.readTree(response.body()); }

    @Test void createRetrieveAndRedirect() throws Exception {
        String url = "https://example.com/a/long/path?x=1&y=2#section";
        var created = create(url, null);
        assertEquals(201, created.statusCode());
        String code = body(created).get("code").asText();
        assertEquals("https://sho.rt/r/" + code, body(created).get("shortUrl").asText());
        assertEquals("/api/v1/links/" + code, created.headers().firstValue("Location").orElseThrow());
        assertEquals(url, body(get("/api/v1/links/" + code)).get("originalUrl").asText());
        var redirect = get("/r/" + code);
        assertEquals(302, redirect.statusCode());
        assertEquals(url, redirect.headers().firstValue("Location").orElseThrow());
        assertEquals("no-store", redirect.headers().firstValue("Cache-Control").orElseThrow());
    }

    @Test void idempotencyReplaysAndRejectsConflictingPayload() throws Exception {
        String key = UUID.randomUUID().toString();
        var first = create("https://example.com/retry", key);
        var retry = create("https://example.com/retry", key);
        assertEquals(201, first.statusCode());
        assertEquals(200, retry.statusCode());
        assertEquals(body(first), body(retry));
        assertEquals("true", retry.headers().firstValue("Idempotency-Replayed").orElseThrow());
        assertEquals(409, create("https://example.com/different", key).statusCode());
    }

    @Test void concurrentRetriesCreateOneResource() throws Exception {
        String key = UUID.randomUUID().toString();
        var pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<HttpResponse<String>>> tasks = new ArrayList<>();
            for (int i = 0; i < 6; i++) tasks.add(() -> create("https://example.com/concurrent", key));
            var results = pool.invokeAll(tasks);
            Set<String> codes = new HashSet<>();
            int creations = 0;
            for (var result : results) {
                var response = result.get();
                assertTrue(response.statusCode() == 200 || response.statusCode() == 201);
                if (response.statusCode() == 201) creations++;
                codes.add(body(response).get("code").asText());
            }
            assertEquals(1, creations);
            assertEquals(1, codes.size());
        } finally { pool.shutdownNow(); }
    }

    @Test void paginationFilteringAndProjection() throws Exception {
        String marker = UUID.randomUUID().toString();
        for (int i = 0; i < 3; i++) create("https://example.com/" + marker + "/" + i, null);
        var first = body(get("/api/v1/links?q=" + marker.toUpperCase(Locale.ROOT) + "&page=0&size=2&fields=code,originalUrl"));
        assertEquals(3, first.get("pagination").get("totalElements").asInt());
        assertTrue(first.get("pagination").get("hasNext").asBoolean());
        assertEquals(2, first.get("data").size());
        assertEquals(2, first.get("data").get(0).size());
        assertTrue(first.get("data").get(0).get("originalUrl").asText().endsWith("/2"));
        var second = body(get("/api/v1/links?q=" + marker + "&page=1&size=2"));
        assertEquals(1, second.get("data").size());
        assertFalse(second.get("pagination").get("hasNext").asBoolean());
        assertEquals(0, body(get("/api/v1/links?q=" + marker + "&page=9")).get("data").size());
        String code = first.get("data").get(0).get("code").asText();
        assertEquals(1, body(get("/api/v1/links/" + code + "?fields=shortUrl")).size());
    }

    @Test void invalidInputReturnsProblemDetails() throws Exception {
        for (String url : List.of("", "javascript:alert(1)", "ftp://example.com", "example.com", "https://user:password@example.com", "https://example.com:99999")) {
            var response = create(url, null);
            assertEquals(400, response.statusCode(), url);
            assertTrue(response.headers().firstValue("Content-Type").orElseThrow().contains("application/problem+json"));
            assertTrue(body(response).has("detail"));
        }
        for (String query : List.of("size=101", "size=0", "page=-1", "page=oops", "fields=secret", "fields=")) {
            assertEquals(400, get("/api/v1/links?" + query).statusCode(), query);
        }
        assertEquals(400, create("https://example.com", "bad key").statusCode());
        assertEquals(404, get("/r/unknown-code").statusCode());
        assertEquals(404, get("/api/v1/links/unknown-code").statusCode());
    }

    @Test void healthCorsAndPrivacyHeaders() throws Exception {
        assertEquals("UP", body(get("/actuator/health")).get("status").asText());
        assertEquals(404, get("/actuator/env").statusCode());
        var response = get("/api/v1/links");
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        assertTrue(response.headers().firstValue("X-Correlation-ID").isPresent());
        for (String origin : List.of("http://localhost:5173", "https://untrusted.example")) {
            var preflight = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/links"))
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                    .header("Origin", origin).header("Access-Control-Request-Method", "POST")
                    .header("Access-Control-Request-Headers", "content-type,idempotency-key").build(), HttpResponse.BodyHandlers.ofString());
            if (origin.contains("localhost")) {
                assertEquals(200, preflight.statusCode());
                assertEquals(origin, preflight.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
            } else {
                assertEquals(403, preflight.statusCode());
                assertTrue(preflight.headers().firstValue("Access-Control-Allow-Origin").isEmpty());
            }
        }
    }

    @Test void fieldErrorsAndSafeMalformedInput() throws Exception {
        var response = create("", null);
        assertTrue(body(response).get("fieldErrors").has("originalUrl"));
        assertTrue(body(response).has("correlationId"));
        for (String payload : List.of("{}", "null", "{broken")) {
            var invalid = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/links"))
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(payload)).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(400, invalid.statusCode());
            assertFalse(invalid.body().contains("stackTrace"));
        }
        assertEquals(400, create("https://example.com/%0d%0aLocation:evil", null).statusCode());
    }

    @Test void normalizedRetryAndLiteralSearchAndSorting() throws Exception {
        String marker = UUID.randomUUID().toString();
        String url = "https://example.com/" + marker + "/a_b%25";
        String key = UUID.randomUUID().toString();
        var first = create("  " + url + "  ", key);
        assertEquals(body(first), body(create(url, key)));
        create("https://example.com/" + marker + "/azbX", null);
        String query = java.net.URLEncoder.encode(marker + "/a_b%", java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(1, body(get("/api/v1/links?q=" + query)).get("data").size());
        var sorted = body(get("/api/v1/links?q=" + marker + "&sort=originalUrl,asc"));
        assertEquals(url, sorted.get("data").get(0).get("originalUrl").asText());
        assertEquals(400, get("/api/v1/links?sort=id,desc").statusCode());
        assertEquals(400, get("/api/v1/links?sort=createdAt,sideways").statusCode());
        assertEquals(400, get("/api/v1/links?page=1000001").statusCode());
    }
}
