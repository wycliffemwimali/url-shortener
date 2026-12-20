package com.apa.shortener.service.impl;

import com.apa.shortener.domain.policy.DestinationPolicy;
import com.apa.shortener.entity.ShortLink;
import com.apa.shortener.exception.LinkException;
import com.apa.shortener.mapper.LinkMapper;
import com.apa.shortener.model.Link;
import com.apa.shortener.model.LinkCreation;
import com.apa.shortener.model.LinkPage;
import com.apa.shortener.repository.LinkRepository;
import com.apa.shortener.service.LinkService;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class LinkServiceImpl implements LinkService {
    private static final Logger LOG = LoggerFactory.getLogger(LinkServiceImpl.class);
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CODE_LENGTH = 8;
    private static final int MAX_COLLISION_ATTEMPTS = 5;
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "originalUrl", "code");
    private final LinkRepository repository;
    private final TransactionTemplate transactions;
    private final DestinationPolicy destinationPolicy;
    private final LinkMapper mapper;

    public LinkServiceImpl(LinkRepository repository, TransactionTemplate transactions, DestinationPolicy destinationPolicy, LinkMapper mapper) {
        this.repository = repository; this.transactions = transactions; this.destinationPolicy = destinationPolicy; this.mapper = mapper;
    }

    @Override
    public LinkCreation create(String originalUrl, String key) {
        String url = destinationPolicy.normalize(originalUrl);
        if (key != null && !key.matches("[A-Za-z0-9._:-]{1,128}"))
            throw LinkException.invalid("Idempotency-Key", "Idempotency-Key must contain 1–128 letters, digits, dots, underscores, colons or hyphens.");
        for (int attempt = 0; attempt < MAX_COLLISION_ATTEMPTS; attempt++) {
            try {
                // Each attempt commits or rolls back before conflict recovery. No process-local lock:
                // the unique constraints arbitrate concurrent requests, including different processes.
                LinkCreation result = transactions.execute(status -> {
                    if (key != null) {
                        var existing = repository.findByIdempotencyKey(key);
                        if (existing.isPresent()) return replay(existing.get(), url);
                    }
                    var link = new ShortLink(generateCode(), url,
                            OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS), key);
                    repository.saveAndFlush(link);
                    return new LinkCreation(mapper.toDomain(link), false);
                });
                if (!result.replayed()) LOG.info("event=link_created code={}", result.link().code());
                return result;
            } catch (DataIntegrityViolationException collision) {
                // The failed transaction has rolled back. Read the winning row in a fresh transaction.
                if (key != null) {
                    var existing = repository.findByIdempotencyKey(key);
                    if (existing.isPresent()) return replay(existing.get(), url);
                }
            }
        }
        throw new LinkException(LinkException.Kind.UNAVAILABLE, "Could not allocate a short link. Retry with the same Idempotency-Key.");
    }

    private LinkCreation replay(ShortLink existing, String url) {
        if (!existing.getOriginalUrl().equals(url)) {
            LOG.info("event=idempotency_conflict");
            throw new LinkException(LinkException.Kind.CONFLICT, "This Idempotency-Key has already been used with a different URL.");
        }
        return new LinkCreation(mapper.toDomain(existing), true);
    }

    @Override @Transactional(readOnly = true)
    public Link get(String code) {
        return repository.findByCode(code).map(mapper::toDomain)
                .orElseThrow(() -> new LinkException(LinkException.Kind.NOT_FOUND, "Short link not found."));
    }

    @Override @Transactional(readOnly = true)
    public LinkPage list(int page, int size, String query, String sort) {
        if (page < 0 || page > 1_000_000) throw LinkException.invalid("page", "page must be between 0 and 1000000.");
        if (size < 1 || size > 100) throw LinkException.invalid("size", "size must be between 1 and 100.");
        if (query.length() > 4096) throw LinkException.invalid("q", "q must be at most 4096 characters.");
        String[] parts = sort.split(",", -1);
        if (parts.length != 2 || !SORT_FIELDS.contains(parts[0]) || !(parts[1].equals("asc") || parts[1].equals("desc")))
            throw LinkException.invalid("sort", "sort must be createdAt, originalUrl or code followed by ,asc or ,desc.");
        var ordering = Sort.by(Sort.Direction.fromString(parts[1]), parts[0]).and(Sort.by(Sort.Direction.DESC, "id"));
        var result = repository.search(query.toLowerCase(Locale.ROOT), PageRequest.of(page, size, ordering));
        return new LinkPage(result.getContent().stream().map(mapper::toDomain).toList(), result.getTotalElements());
    }

    private String generateCode() {
        var value = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) value.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return value.toString();
    }
}
