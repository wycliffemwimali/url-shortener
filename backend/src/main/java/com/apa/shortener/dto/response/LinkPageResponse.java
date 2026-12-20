package com.apa.shortener.dto.response;

import java.util.List;

public record LinkPageResponse(List<LinkResponse> data, PaginationResponse pagination) {}
