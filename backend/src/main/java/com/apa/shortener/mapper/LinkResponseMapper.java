package com.apa.shortener.mapper;

import com.apa.shortener.dto.response.LinkResponse;
import com.apa.shortener.model.Link;
import java.util.Arrays;
import java.util.List;
import com.apa.shortener.config.AppProperties;
import com.apa.shortener.exception.LinkException;
import org.springframework.stereotype.Component;

@Component
public class LinkResponseMapper {
    private static final List<String> FIELDS = List.of("code", "originalUrl", "shortUrl", "createdAt");
    private final String baseUrl;

    public LinkResponseMapper(AppProperties properties) {
        this.baseUrl = properties.baseUrl();
    }

    public List<String> selectedFields(String fields) {
        if (fields == null) return FIELDS;
        var selected = Arrays.stream(fields.split(",", -1)).map(String::trim).distinct().toList();
        if (!FIELDS.containsAll(selected)) {
            throw LinkException.invalid("fields",
                    "fields must be a comma-separated subset of: " + String.join(", ", FIELDS));
        }
        return selected;
    }

    public LinkResponse toResponse(Link link) {
        return toResponse(link, FIELDS);
    }

    public LinkResponse toResponse(Link link, List<String> fields) {
        return new LinkResponse(
                fields.contains("code") ? link.code() : null,
                fields.contains("originalUrl") ? link.originalUrl() : null,
                fields.contains("shortUrl") ? baseUrl + "/r/" + link.code() : null,
                fields.contains("createdAt") ? link.createdAt().toString() : null);
    }
}
