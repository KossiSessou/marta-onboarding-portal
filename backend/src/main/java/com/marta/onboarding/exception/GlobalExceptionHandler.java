package com.marta.onboarding.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import com.marta.onboarding.config.RequestIdFilter;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            fieldErrors.put(fieldName, message);
        });

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("code", "VALIDATION_FAILED");
        body.put("error", "Bad Request");
        body.put("message", "Some fields need attention.");
        body.put("fieldErrors", fieldErrors);
        body.put("requestId", RequestIdFilter.current());

        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        return envelope(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRule(BusinessRuleException ex) {
        return envelope(HttpStatus.CONFLICT, "BUSINESS_RULE", ex.getMessage());
    }

    @ExceptionHandler(UnauthenticatedException.class)
    public ResponseEntity<Map<String, Object>> handleUnauthenticated(UnauthenticatedException ex) {
        return envelope(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Map<String, Object>> handleUnauthorized(UnauthorizedException ex) {
        return envelope(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage());
    }

    /** Upload over the configured cap. Without this it surfaced as an opaque 500. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        return envelope(HttpStatus.PAYLOAD_TOO_LARGE, "UPLOAD_TOO_LARGE",
            "That file is too large. The limit is 10 MB.");
    }

    /** Unique-constraint and FK violations — e.g. BR-02's one-active-case-per-intern index. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(DataIntegrityViolationException ex) {
        log.warn("Constraint violation: {}", ex.getMostSpecificCause().getMessage());
        return envelope(HttpStatus.CONFLICT, "CONSTRAINT_VIOLATION",
            "That change conflicts with an existing record.");
    }

    /** A malformed UUID or enum in the path or body is the caller's error, not a server fault. */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Map<String, Object>> handleBadRequest(Exception ex) {
        return envelope(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "The request could not be read.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception ex) {
        // Log it. The previous version discarded the exception entirely, so production 500s left
        // no trace anywhere — §7 forbids leaking stack traces to the client, not recording them.
        // Logged with the request id in the MDC, so the id the caller sees leads back to this line.
        log.error("Unhandled exception", ex);
        return envelope(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
            "An unexpected error occurred");
    }

    /**
     * The one error shape. §7: "Consistent envelope, X-Request-Id, never leak stack traces."
     *
     * `code` is the machine-readable part — the old envelope carried only a human `error` string,
     * so the browser client could not tell a 409 capacity clash from a 403 and flattened everything
     * to a bare message.
     */
    private ResponseEntity<Map<String, Object>> envelope(
            HttpStatus status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("code", code);
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("requestId", RequestIdFilter.current());
        return ResponseEntity.status(status).body(body);
    }
}
