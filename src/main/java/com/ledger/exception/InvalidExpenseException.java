package com.ledger.exception;

/**
 * Thrown when the user tries to add an expense that breaks a business rule,
 * for example a negative amount or a blank category.
 *
 * <p>It extends RuntimeException (an "unchecked" exception), so methods do not have to
 * declare it with "throws". Main catches it and prints the message to the user.
 */
public class InvalidExpenseException extends RuntimeException {

    public InvalidExpenseException(String message) {
        super(message);
    }
}
