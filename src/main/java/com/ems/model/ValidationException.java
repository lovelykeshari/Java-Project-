package com.ems.model;

/** Thrown when input validation or a business rule fails. */
public class ValidationException extends EMSException {
    public ValidationException(String message) {
        super(message);
    }
}
