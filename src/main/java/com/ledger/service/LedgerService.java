package com.ledger.service;

import com.ledger.exception.ExpenseNotFoundException;
import com.ledger.exception.InvalidExpenseException;
import com.ledger.model.Expense;
import com.ledger.repository.ExpenseRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The business logic of the ledger. It sits between Main (user input) and the repository (storage).
 *
 * <p>Rules enforced here:
 * <ul>
 *   <li>the amount must be greater than zero;</li>
 *   <li>the category cannot be blank;</li>
 *   <li>the date is required;</li>
 *   <li>categories are stored trimmed and in lower case, so "Food" and " food " are the same category.</li>
 * </ul>
 *
 * <p>The repository is passed in through the constructor ("dependency injection" done by hand).
 * The service depends only on the ExpenseRepository interface, not on SQLite.
 */
public class LedgerService {

    private final ExpenseRepository repository;

    public LedgerService(ExpenseRepository repository) {
        this.repository = repository;
    }

    /**
     * Validates the input, then saves a new expense.
     *
     * @return the saved expense, including its new id
     * @throws InvalidExpenseException if the amount, category or date is not valid
     */
    public Expense addExpense(BigDecimal amount, String category, String note, LocalDate date) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidExpenseException("Amount must be greater than zero");
        }
        if (category == null || category.isBlank()) {
            throw new InvalidExpenseException("Category cannot be blank");
        }
        if (date == null) {
            throw new InvalidExpenseException("Date is required");
        }
        // A missing note is allowed; we store it as an empty string instead of null.
        String cleanNote = (note == null) ? "" : note.trim();

        Expense newExpense = new Expense(null, amount, normalizeCategory(category), cleanNote, date);
        return repository.save(newExpense);
    }

    /** Returns every expense, oldest first. */
    public List<Expense> listAll() {
        return repository.findAll();
    }

    /** Returns the expenses of one category. The category is matched case-insensitively. */
    public List<Expense> listByCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new InvalidExpenseException("Category cannot be blank");
        }
        return repository.findByCategory(normalizeCategory(category));
    }

    /**
     * Deletes an expense.
     *
     * @throws ExpenseNotFoundException if there is no expense with this id
     */
    public void deleteExpense(long id) {
        boolean deleted = repository.deleteById(id);
        if (!deleted) {
            throw new ExpenseNotFoundException(id);
        }
    }

    /**
     * Total amount spent per category, for example {food=32.50, transport=12.00}.
     *
     * <p>How the stream works, step by step:
     * <ol>
     *   <li>take all expenses as a stream;</li>
     *   <li>groupingBy puts them in groups by category;</li>
     *   <li>TreeMap::new means the result map keeps the categories in alphabetical order;</li>
     *   <li>reducing adds up the amounts inside each group, starting from zero.</li>
     * </ol>
     */
    public Map<String, BigDecimal> summaryByCategory() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(
                        Expense::getCategory,
                        TreeMap::new,
                        Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)));
    }

    private String normalizeCategory(String category) {
        // Locale.ROOT avoids surprises in languages with special lower-case rules (e.g. Turkish "I").
        return category.trim().toLowerCase(Locale.ROOT);
    }
}
