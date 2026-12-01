package com.example.apaassesment.mapper;

import com.example.apaassesment.dto.response.LinkResponse;
import com.example.apaassesment.model.Link;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LinkResponseMapper {
    private static final List<String> FIELDS = List.of("code", "originalUrl", "shortUrl", "createdAt");
    private final String baseUrl;

    public LinkResponseMapper(@Value("${app.base-url}") String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public List<String> selectedFields(String fields) {
        if (fields == null) return FIELDS;
        var selected = Arrays.stream(fields.split(",", -1)).map(String::trim).distinct().toList();
        if (!FIELDS.containsAll(selected)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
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
