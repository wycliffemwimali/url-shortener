package com.example.apaassesment.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Public link representation. Null fields are omitted for sparse field selection. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LinkResponse(String code, String originalUrl, String shortUrl, String createdAt) {}
