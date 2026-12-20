package com.apa.shortener.exception;

import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(LinkException.class)
    public ResponseEntity<Object> handleBusiness(LinkException exception, WebRequest request) {
        HttpStatus status = switch (exception.kind()) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        var detail = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        if (!exception.fieldErrors().isEmpty()) detail.setProperty("fieldErrors", exception.fieldErrors());
        return createResponseEntity(detail, new HttpHeaders(), status, request);
    }
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var fields = new LinkedHashMap<String, String>();
        exception.getBindingResult().getFieldErrors().forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        var detail = ProblemDetail.forStatusAndDetail(status, "Check the highlighted fields.");
        detail.setProperty("fieldErrors", fields);
        return createResponseEntity(detail, headers, status, request);
    }
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Object> handlePersistence(DataAccessException exception, WebRequest request) {
        LOG.error("event=database_unavailable errorType={}", exception.getClass().getSimpleName());
        return createResponseEntity(ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Storage is temporarily unavailable. Retry with the same Idempotency-Key."), new HttpHeaders(), HttpStatus.SERVICE_UNAVAILABLE, request);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) {
        LOG.error("event=unexpected_failure errorType={}", exception.getClass().getSimpleName());
        return createResponseEntity(ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Use the correlation ID when reporting this problem."), new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }
    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (body instanceof ProblemDetail problem) problem.setProperty("correlationId", MDC.get("correlationId"));
        return super.createResponseEntity(body, headers, status, request);
    }
}
