package com.apa.shortener.domain;

import com.apa.shortener.domain.policy.DestinationPolicy;
import com.apa.shortener.exception.LinkException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class DestinationPolicyTest {
    private final DestinationPolicy policy = new DestinationPolicy();
    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "ftp://example.com", "https://user:pass@example.com", "https://example.com:0", "https://example.com:65536", "https://example.com/%00", "https://example.com/%0A", "https://example.com/has space", "https:///missing-host"})
    void rejectsInvalidDestinations(String url) { assertThrows(LinkException.class, () -> policy.normalize(url)); }
    @Test void normalizesWhitespaceAndUnicode() {
        assertEquals("https://example.com/caf%C3%A9?q=1#top", policy.normalize("  https://example.com/café?q=1#top  "));
    }
    @Test void enforcesEncodedLengthBoundary() {
        String prefix = "https://example.com/";
        String atLimit = prefix + "a".repeat(4096 - prefix.length());
        assertEquals(atLimit, policy.normalize(atLimit));
        assertThrows(LinkException.class, () -> policy.normalize(atLimit + "a"));
        assertThrows(LinkException.class, () -> policy.normalize(prefix + "é".repeat(1000)));
    }
}
