package com.example.apaassesment.service;

import com.example.apaassesment.model.Link;
import com.example.apaassesment.model.LinkCreation;
import com.example.apaassesment.model.LinkPage;

/** Business operations exposed to the web layer, independent of persistence details. */
public interface LinkService {
    LinkCreation create(String originalUrl, String idempotencyKey);
    Link get(String code);
    LinkPage list(int page, int size, String query);
}
