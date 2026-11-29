package com.servibrief;

import jakarta.validation.ConstraintViolationException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final SecurityAuditLogger securityAudit;
    public GlobalExceptionHandler(SecurityAuditLogger securityAudit) {
        this.securityAudit = securityAudit;
    }
    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String,Object>> api(ApiException ex, HttpServletRequest request) {
        if (request.getRequestURI().contains("/auth/register"))
            securityAudit.event("registration", "failure", "redacted");
        else if (request.getRequestURI().contains("/auth/google/complete"))
            securityAudit.event("oauth_registration", "failure", "oauth2-user");
        else if (request.getRequestURI().contains("/auth/google/profile"))
            securityAudit.event("oauth_profile", "failure", "oauth2-user");
        return error(ex.status(), ex.code(), ex.getMessage(), null);
    }
    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<Map<String,Object>> violations(ConstraintViolationException ex) {
        var details = ex.getConstraintViolations().stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), v -> v.getMessage(), (a,b) -> a));
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR", "The request contains invalid data", details);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String,Object>> validation(MethodArgumentNotValidException ex) {
        Map<String,String> fields = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, f -> f.getDefaultMessage() == null ? "invalid" : f.getDefaultMessage(), (a,b)->a));
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR", "The request contains invalid data", fields);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String,Object>> malformed(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "MALFORMED_JSON", "The JSON request body is malformed", null);
    }
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Map<String,Object>> auth(AuthenticationException ex) {
        securityAudit.event("authentication", "failure", "redacted");
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email or password is incorrect", null);
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String,Object>> integrity(DataIntegrityViolationException ex) {
        return error(HttpStatus.CONFLICT, "DATA_CONFLICT", "The request conflicts with existing data", null);
    }
    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<Map<String,Object>> lockConflict(PessimisticLockingFailureException ex) {
        return error(HttpStatus.CONFLICT, "CONCURRENT_UPDATE", "The record was changed concurrently; retry the request", null);
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String,Object>> unexpected(Exception ex) {
        log.error("Unhandled API request failure", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred", null);
    }
    private ResponseEntity<Map<String,Object>> error(HttpStatus status, String code, String message, Object details) {
        Map<String,Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now()); body.put("status", status.value());
        body.put("code", code); body.put("message", message);
        if (details != null) body.put("details", details);
        return ResponseEntity.status(status).body(body);
    }
}
