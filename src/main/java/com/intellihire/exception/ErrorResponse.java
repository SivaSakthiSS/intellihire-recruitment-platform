package com.intellihire.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standardized error payload returned by GlobalExceptionHandler.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(Instant.now(), status, error, message, path, null);
    }

    public static ErrorResponse validation(String message, String path, Map<String, String> fieldErrors) {
        return new ErrorResponse(Instant.now(), 400, "Validation Failed", message, path, fieldErrors);
    }
}
