package com.apa.shortener.repository;

import com.apa.shortener.entity.ShortLink;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LinkRepository extends JpaRepository<ShortLink, Long> {
    Optional<ShortLink> findByCode(String code);
    Optional<ShortLink> findByIdempotencyKey(String key);
    @Query("select link from ShortLink link where locate(:query, lower(link.originalUrl)) > 0")
    Page<ShortLink> search(@Param("query") String query, Pageable pageable);
}
