package com.apa.shortener.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "links")
public class ShortLink {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 12, updatable = false)
    private String code;
    @Column(name = "original_url", nullable = false, length = 4096, updatable = false)
    private String originalUrl;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    @Column(name = "idempotency_key", unique = true, length = 128, updatable = false)
    private String idempotencyKey;

    protected ShortLink() {}
    public ShortLink(String code, String originalUrl, OffsetDateTime createdAt, String idempotencyKey) {
        this.code = code; this.originalUrl = originalUrl; this.createdAt = createdAt; this.idempotencyKey = idempotencyKey;
    }
    public String getCode() { return code; }
    public String getOriginalUrl() { return originalUrl; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
