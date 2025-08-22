package com.TaskOrganizer.TaskOrganizer.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import java.nio.file.AccessDeniedException;
import java.time.OffsetDateTime;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<Map<String,Object>> handleNotFound(NotFoundException ex, HttpServletRequest req) {
        log.warn("404 path={} msg={}", req.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "status", 404,
                "message", ex.getMessage(),
                "path", req.getRequestURI(),
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String,Object>> handleDenied(AccessDeniedException ex, HttpServletRequest req) {
        log.warn("403 path={} msg={}", req.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", 403,
                "message", ex.getMessage(),
                "path", req.getRequestURI(),
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,Object>>
    handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage()).
                findFirst().orElse("Validation error");
        log.debug("400 validation path={} errors={}", req.getRequestURI(), msg);
        return ResponseEntity.badRequest().body(Map.of(
                "status", 400,
                "message", msg,
                "path", req.getRequestURI(),
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String,Object>> handleAny(Exception ex, HttpServletRequest req) {
        return ResponseEntity.status(500).body(Map.of(
                "status", 500,
                "message", ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName(),
                "path", req.getRequestURI(),
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

}
