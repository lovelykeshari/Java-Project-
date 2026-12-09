package com.ems.model;

/** Thrown when ticket inventory is insufficient for a requested purchase. */
public class SoldOutException extends EMSException {
    public SoldOutException(String message) {
        super(message);
    }
}
