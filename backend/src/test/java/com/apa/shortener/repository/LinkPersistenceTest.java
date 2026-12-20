package com.apa.shortener.repository;

import com.apa.shortener.entity.ShortLink;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class LinkPersistenceTest {
    @Autowired LinkRepository repository;
    @Autowired TransactionTemplate transaction;

    @Test void databaseRejectsDuplicateCodeAndKey() {
        transaction.executeWithoutResult(status -> repository.saveAndFlush(new ShortLink("uniqCode", "https://example.com", OffsetDateTime.now(), "unique-key")));
        assertThrows(DataIntegrityViolationException.class, () -> transaction.executeWithoutResult(status ->
                repository.saveAndFlush(new ShortLink("uniqCode", "https://example.com/other", OffsetDateTime.now(), "another-key"))));
        assertThrows(DataIntegrityViolationException.class, () -> transaction.executeWithoutResult(status ->
                repository.saveAndFlush(new ShortLink("newCode1", "https://example.com", OffsetDateTime.now(), "unique-key"))));
    }

    @Test void aFailedTransactionLeavesNoLinkOrIdempotencyReservation() {
        assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> {
            repository.saveAndFlush(new ShortLink("rollback", "https://example.com", OffsetDateTime.now(), "rollback-key"));
            throw new IllegalStateException("simulate failure before commit");
        }));
        assertTrue(repository.findByCode("rollback").isEmpty());
        assertTrue(repository.findByIdempotencyKey("rollback-key").isEmpty());
    }
}
