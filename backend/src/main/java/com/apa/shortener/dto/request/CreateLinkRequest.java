package com.apa.shortener.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateLinkRequest(
        @NotBlank(message = "Destination URL is required.")
        @Size(max = 4096, message = "Destination URL must be at most 4096 characters.") String originalUrl) {
    public CreateLinkRequest { if (originalUrl != null) originalUrl = originalUrl.strip(); }
}
