package com.civicsignal.common.exception;

/**
 * Thrown when an operation is not permitted given the resource's current state.
 */
public class InvalidOperationException extends RuntimeException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
