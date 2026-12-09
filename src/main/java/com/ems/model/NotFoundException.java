package com.ems.model;

/** Thrown when a requested entity does not exist. */
public class NotFoundException extends EMSException {
    public NotFoundException(String message) {
        super(message);
    }
}
