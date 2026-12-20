package com.apa.shortener.model;

import java.time.OffsetDateTime;

public record Link(String code, String originalUrl, OffsetDateTime createdAt) {}
