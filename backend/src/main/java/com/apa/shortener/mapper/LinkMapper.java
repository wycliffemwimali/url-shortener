package com.apa.shortener.mapper;

import com.apa.shortener.entity.ShortLink;
import com.apa.shortener.model.Link;
import org.springframework.stereotype.Component;

@Component
public class LinkMapper {
    public Link toDomain(ShortLink entity) {
        return new Link(entity.getCode(), entity.getOriginalUrl(), entity.getCreatedAt());
    }
}
