package com.example.apaassesment.model;

import java.time.OffsetDateTime;

public record Link(String code, String originalUrl, OffsetDateTime createdAt) {}
