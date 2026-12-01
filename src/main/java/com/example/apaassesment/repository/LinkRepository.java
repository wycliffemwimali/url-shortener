package com.example.apaassesment.repository;

import com.example.apaassesment.model.Link;
import com.example.apaassesment.model.LinkPage;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class LinkRepository {
    private static final RowMapper<Link> MAPPER = (rs, row) -> new Link(
            rs.getString("code"), rs.getString("original_url"), rs.getObject("created_at", OffsetDateTime.class));
    private final JdbcTemplate jdbc;

    public LinkRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Link> findByCode(String code) {
        return jdbc.query("SELECT * FROM links WHERE code = ?", MAPPER, code).stream().findFirst();
    }

    public Optional<Link> findByIdempotencyKey(String key) {
        return jdbc.query("SELECT * FROM links WHERE idempotency_key = ?", MAPPER, key).stream().findFirst();
    }

    public boolean existsByCode(String code) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM links WHERE code = ?", Long.class, code) > 0;
    }

    public void save(Link link, String key) {
        jdbc.update("INSERT INTO links(code, original_url, created_at, idempotency_key) VALUES (?, ?, ?, ?)",
                link.code(), link.originalUrl(), link.createdAt(), key);
    }

    public LinkPage findAll(int page, int size, String filter) {
        // Literal substring matching: % and _ are not SQL wildcards.
        var links = jdbc.query("SELECT * FROM links WHERE LOCATE(?, LOWER(original_url)) > 0 ORDER BY id DESC LIMIT ? OFFSET ?",
                MAPPER, filter, size, (long) page * size);
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM links WHERE LOCATE(?, LOWER(original_url)) > 0", Long.class, filter);
        return new LinkPage(links, total);
    }
}
