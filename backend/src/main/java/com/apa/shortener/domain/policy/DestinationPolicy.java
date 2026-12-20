package com.apa.shortener.domain.policy;

import com.apa.shortener.exception.LinkException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class DestinationPolicy {
    public static final int MAX_LENGTH = 4096;
    private static final Pattern ENCODED_CONTROL = Pattern.compile("%(?:0[0-9a-f]|1[0-9a-f]|7f)", Pattern.CASE_INSENSITIVE);
    public String normalize(String value) {
        if (value == null || value.isBlank()) throw invalid("Destination URL is required.");
        String normalized = value.strip();
        if (normalized.length() > MAX_LENGTH) throw invalid("Destination URL must be at most 4096 characters.");
        if (normalized.chars().anyMatch(Character::isISOControl) || ENCODED_CONTROL.matcher(normalized).find())
            throw invalid("Destination URL must not contain control characters.");
        try {
            URI uri = new URI(normalized);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getRawUserInfo() != null || uri.getPort() == 0 || uri.getPort() > 65535)
                throw invalid("Enter an absolute http:// or https:// URL with a valid host and port, without embedded credentials.");
            String ascii = uri.toASCIIString();
            if (ascii.length() > MAX_LENGTH) throw invalid("Encoded destination URL must be at most 4096 characters.");
            return ascii;
        } catch (URISyntaxException ex) { throw invalid("Enter a valid absolute http:// or https:// URL."); }
    }
    private LinkException invalid(String message) { return LinkException.invalid("originalUrl", message); }
}
