package com.example.apaassesment.dto.response;

public record PaginationResponse(int page, int size, long totalElements, long totalPages, boolean hasNext) {}
