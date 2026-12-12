package com.ledger.repository;

import com.ledger.model.Expense;

import java.util.List;

/**
 * Describes WHAT we can do with stored expenses, without saying HOW they are stored.
 *
 * <p>LedgerService only knows about this interface. That means we can swap the storage
 * (SQLite today, maybe a file or another database later) without changing the service.
 * The tests use this too: they give the service a simple in-memory implementation.
 */
public interface ExpenseRepository {

    /**
     * Saves a new expense and returns it with the id chosen by the storage.
     */
    Expense save(Expense expense);

    /**
     * Returns all expenses, oldest date first.
     */
    List<Expense> findAll();

    /**
     * Returns all expenses in the given category, oldest date first.
     */
    List<Expense> findByCategory(String category);

    /**
     * Deletes the expense with the given id.
     *
     * @return true if a row was deleted, false if no expense had that id
     */
    boolean deleteById(long id);
}
