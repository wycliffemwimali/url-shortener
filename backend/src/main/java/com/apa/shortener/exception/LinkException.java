package com.apa.shortener.exception;

import java.util.Map;

public class LinkException extends RuntimeException {
    public enum Kind { INVALID_INPUT, NOT_FOUND, CONFLICT, UNAVAILABLE }
    private final Kind kind;
    private final Map<String, String> fieldErrors;
    public LinkException(Kind kind, String message) { this(kind, message, Map.of()); }
    public LinkException(Kind kind, String message, Map<String, String> fieldErrors) {
        super(message); this.kind = kind; this.fieldErrors = Map.copyOf(fieldErrors);
    }
    public Kind kind() { return kind; }
    public Map<String, String> fieldErrors() { return fieldErrors; }
    public static LinkException invalid(String field, String message) {
        return new LinkException(Kind.INVALID_INPUT, message, Map.of(field, message));
    }
}
