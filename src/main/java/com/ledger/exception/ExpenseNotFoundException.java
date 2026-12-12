package com.ledger.exception;

/**
 * Thrown when the user asks for an expense id that does not exist,
 * for example "delete 99" when there is no expense with id 99.
 */
public class ExpenseNotFoundException extends RuntimeException {

    public ExpenseNotFoundException(long id) {
        super("No expense found with id " + id);
    }
}
