package com.apa.shortener.service;

import com.apa.shortener.model.Link;
import com.apa.shortener.model.LinkCreation;
import com.apa.shortener.model.LinkPage;

/** Business operations exposed to the web layer, independent of persistence details. */
public interface LinkService {
    LinkCreation create(String originalUrl, String idempotencyKey);
    Link get(String code);
    LinkPage list(int page, int size, String query, String sort);
}
