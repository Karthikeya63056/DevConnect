package com.devconnect.DevConnect.exception;

/**
 * Thrown when a request body is valid JSON but violates an input rule that is
 * not covered by Bean Validation annotations (for example an explicit null for
 * a required field in PATCH, a blank required string, duplicate skill IDs, or
 * a blank search parameter). Mapped to HTTP 400 by GlobalExceptionHandler.
 */
public class RequestValidationException extends RuntimeException {

    public RequestValidationException(String message) {
        super(message);
    }
}
