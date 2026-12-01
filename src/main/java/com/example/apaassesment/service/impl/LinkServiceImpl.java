package com.example.apaassesment.service.impl;

import com.example.apaassesment.model.Link;
import com.example.apaassesment.model.LinkCreation;
import com.example.apaassesment.model.LinkPage;
import com.example.apaassesment.repository.LinkRepository;
import com.example.apaassesment.service.LinkService;

import java.net.URI;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LinkServiceImpl implements LinkService {
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final LinkRepository repository;
    private final TransactionTemplate transactions;

    public LinkServiceImpl(LinkRepository repository, TransactionTemplate transactions) {
        this.repository = repository;
        this.transactions = transactions;
    }

    // Serialize creation in this single-instance service, including the commit, so retries
    // cannot race. Database constraints also protect code and key uniqueness.
    @Override
    public synchronized LinkCreation create(String originalUrl, String key) {
        String url = validateUrl(originalUrl);
        if (key != null && !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw badRequest("Idempotency-Key must contain 1–128 letters, digits, dots, underscores, colons or hyphens.");
        }
        return transactions.execute(status -> {
            if (key != null) {
                var existing = repository.findByIdempotencyKey(key);
                if (existing.isPresent()) {
                    if (!existing.get().originalUrl().equals(url)) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "This Idempotency-Key has already been used with a different URL.");
                    }
                    return new LinkCreation(existing.get(), true);
                }
            }
            String code;
            do {
                var value = new StringBuilder();
                for (int i = 0; i < 8; i++) value.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
                code = value.toString();
            } while (repository.existsByCode(code));
            var link = new Link(code, url, OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(java.time.temporal.ChronoUnit.MICROS));
            repository.save(link, key);
            return new LinkCreation(link, false);
        });
    }

    @Override
    public Link get(String code) {
        return repository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short link not found."));
    }

    @Override
    public LinkPage list(int page, int size, String query) {
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100) {
            throw badRequest("page must be between 0 and 1000000; size must be between 1 and 100.");
        }
        if (query.length() > 4096) throw badRequest("q must be at most 4096 characters.");
        String filter = query.toLowerCase(Locale.ROOT);
        return repository.findAll(page, size, filter);
    }

    private String validateUrl(String value) {
        if (value == null || value.isBlank()) throw badRequest("originalUrl is required.");
        String url = value.trim();
        if (url.length() > 4096) throw badRequest("originalUrl must be at most 4096 characters.");
        try {
            URI uri = new URI(url);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getRawUserInfo() != null
                    || uri.getPort() > 65535 || uri.getPort() == 0) throw new IllegalArgumentException();
            return uri.toASCIIString();
        } catch (Exception ex) {
            throw badRequest("Enter an absolute http:// or https:// URL with a valid host and no embedded credentials.");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
