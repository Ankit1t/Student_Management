package com.sms.exception;

import java.util.Collections;
import java.util.List;

/**
 * Thrown by the service layer when business validation fails. Carries the full
 * list of human-readable errors so the UI can present all of them at once.
 */
public class ValidationException extends RuntimeException {

    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public ValidationException(String error) {
        this(Collections.singletonList(error));
    }

    public List<String> getErrors() {
        return errors;
    }
}
