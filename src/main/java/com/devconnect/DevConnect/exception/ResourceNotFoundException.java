package com.devconnect.DevConnect.exception;

public class ResourceNotFoundException extends RuntimeException {

    /**
     * The type of resource that was not found (e.g., "Developer", "Project", "Skill").
     */
    private final String resourceName;

    /**
     * The name of the field that was used to look up the resource (e.g., "id", "email").
     */
    private final String fieldName;


    /**
     * The value of the field that was searched (e.g., 999, "alice@example.com").
     */
    private final Object fieldValue;

    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(
                String.format("%s not found with %s : %s", resourceName, fieldName, fieldValue)
        );
        this.resourceName = resourceName;
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }


    public String getResourceName() {
        return resourceName;
    }

    public String getFieldName() {
        return fieldName;
    }

    public Object getFieldValue() {
        return fieldValue;
    }
}
