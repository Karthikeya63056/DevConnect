package com.devconnect.DevConnect.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {

    /**
     * The HTTP status code (e.g., 400, 404, 409, 422, 403, 500).
     * Duplicated here so the client can read the status from the body
     * without inspecting the HTTP header.
     */
    private int status;

    /**
     * The standard HTTP status reason phrase (e.g., "Not Found", "Bad Request").
     */
    private String error;

    /**
     * A human-readable description of the specific problem.
     * Safe to display to end users for 4xx errors.
     * For 5xx errors, a generic message is used — never the raw exception message.
     */
    private String message;


    /**
     * The request path that triggered the error (e.g., "/api/developers/42").
     * Helps the frontend engineer correlate an error response with a specific API call.
     */
    private String path;

    /**
     * The UTC timestamp when the error occurred.
     */
    private LocalDateTime timestamp;

    /**
     * A map of field name to validation error message.
     * Only present for 400 validation errors (MethodArgumentNotValidException).
     * Null for all other error types — omitted from JSON by @JsonInclude.
     *
     * Example: { "name": "Name is required", "email": "Must be a valid email" }
     */
    private Map<String, String> errors;


    /**
     * Constructor for most error types (no field-level errors).
     */
    public ErrorResponseDTO(int status, String error, String message, String path) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.timestamp = LocalDateTime.now();
    }

    /**
     * Constructor for validation errors (with field-level errors map).
     */
    public ErrorResponseDTO(
            int status,
            String error,
            String message,
            String path,
            Map<String, String> errors) {
        this(status, error, message, path);
        this.errors = errors;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

}
