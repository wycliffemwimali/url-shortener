package com.example.apaassesment.model;

/** Internal result; replay status becomes an HTTP header, not part of the link body. */
public record LinkCreation(Link link, boolean replayed) {}
