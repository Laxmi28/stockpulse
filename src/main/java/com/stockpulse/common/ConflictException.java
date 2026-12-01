package com.stockpulse.common;

/** Signals a request that conflicts with the current domain state. */
public class ConflictException extends RuntimeException {
    /** Creates a conflict with a client-readable explanation. */
    public ConflictException(String message) { super(message); }
}