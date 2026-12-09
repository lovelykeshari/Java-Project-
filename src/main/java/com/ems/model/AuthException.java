package com.ems.model;

/** Thrown when user authentication fails or is locked out. */
public class AuthException extends EMSException {
    public AuthException(String message) {
        super(message);
    }
}
