package org.example.handler;

import jakarta.servlet.http.HttpServletRequest;
import org.example.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.UUID;

@RestControllerAdvice
public class ApiExceptionHandler {
    public static final String CORRELATION_HEADER = "X-Correlation-Id";

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiError> unauthorized(AuthenticationException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "invalid credentials", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getAllErrors().stream()
                .map(ApiExceptionHandler::describe)
                .sorted()
                .reduce((a, b) -> a + "; " + b)
                .orElse("request is not valid");
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", message, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> badPathValue(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String message = UUID.class.equals(ex.getRequiredType())
                ? ex.getName() + " must be a UUID"
                : ex.getName() + " is not valid";
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", message, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> notJson(HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", "body must be JSON", request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiError> illegalArg(IllegalArgumentException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION", ex.getMessage(), request);
    }

    @ExceptionHandler(ForbiddenAction.class)
    ResponseEntity<ApiError> forbiddenAction(ForbiddenAction ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage(), request);
    }

    @ExceptionHandler({OrderNotFound.class, ProductNotFound.class})
    ResponseEntity<ApiError> notFound(RuntimeException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), request);
    }

    @ExceptionHandler({DuplicateOrder.class, DuplicateSku.class, UsernameAlreadyExists.class})
    ResponseEntity<ApiError> duplicate(RuntimeException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "DUPLICATE", ex.getMessage(), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<ApiError> conflict(IllegalStateException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), request);
    }

    @ExceptionHandler(DownstreamUnavailable.class)
    ResponseEntity<ApiError> downstreamUnavailable(DownstreamUnavailable ex, HttpServletRequest request) {
        log.warn("correlationId={} downstream unavailable: {}", CorrelationIds.current(), ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM", "downstream unavailable", request);
    }

    @ExceptionHandler(DownstreamRejected.class)
    ResponseEntity<ApiError> downstreamRejected(DownstreamRejected ex, HttpServletRequest request) {
        log.warn("correlationId={} downstream rejected: {}", CorrelationIds.current(), ex.getMessage());
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "DOWNSTREAM_REJECTED", "downstream rejected the request", request);
    }

    private static String describe(ObjectError error) {
        if (error instanceof FieldError fieldError) {
            return fieldError.getField() + " " + fieldError.getDefaultMessage();
        }
        return error.getDefaultMessage();
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String code, String message, HttpServletRequest request) {
        String correlationId = CorrelationIds.current();
        return ResponseEntity
                .status(status)
                .header(CORRELATION_HEADER, correlationId)
                .body(new ApiError(code, message, correlationId));
    }
}
