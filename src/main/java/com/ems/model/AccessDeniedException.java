package com.ems.model;

/** Thrown when an authenticated user lacks permission for an operation. */
public class AccessDeniedException extends EMSException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
