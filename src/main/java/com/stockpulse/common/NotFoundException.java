package com.stockpulse.common;

/** Signals that a requested domain object does not exist. */
public class NotFoundException extends RuntimeException {
    /** Creates a not-found error with a client-readable explanation. */
    public NotFoundException(String message) { super(message); }
}