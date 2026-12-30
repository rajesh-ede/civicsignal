package com.civicsignal.common.exception;

/**
 * Thrown when input data or a requested action violates a domain business rule.
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
