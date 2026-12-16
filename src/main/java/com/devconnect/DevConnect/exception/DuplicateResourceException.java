package com.devconnect.DevConnect.exception;

/**
 * Thrown when a create or update would violate a uniqueness rule of the model
 * (for developers: unique email and unique phone number). Mapped to HTTP 409.
 */
public class DuplicateResourceException extends RuntimeException {

    private final String resourceName;
    private final String conflict;

    public DuplicateResourceException(String resourceName, String conflict) {
        super(String.format("%s already exists with %s", resourceName, conflict));
        this.resourceName = resourceName;
        this.conflict = conflict;
    }

    public String getResourceName() {
        return resourceName;
    }

    public String getConflict() {
        return conflict;
    }
}
