package com.ems.model;

/** Base checked exception for domain, persistence, and security errors. */
public class EMSException extends Exception {
    public EMSException(String message) {
        super(message);
    }

    public EMSException(String message, Throwable cause) {
        super(message, cause);
    }
}
