package com.apa.shortener.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import java.net.URI;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(String baseUrl, @NotEmpty List<String> allowedOrigins) {
    @AssertTrue(message = "app.base-url and app.allowed-origins must be explicit HTTP(S) origins without paths, credentials or wildcards")
    public boolean isValidOrigins() {
        return validOrigin(baseUrl) && allowedOrigins != null && allowedOrigins.stream().allMatch(AppProperties::validOrigin);
    }
    private static boolean validOrigin(String value) {
        if (value == null || value.contains("*")) return false;
        try {
            URI uri = URI.create(value);
            return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                    && uri.getHost() != null && uri.getUserInfo() == null && uri.getQuery() == null
                    && uri.getFragment() == null && uri.getPath().isEmpty()
                    && uri.getPort() != 0 && uri.getPort() <= 65535;
        } catch (IllegalArgumentException ex) { return false; }
    }
}
