package com.ledger.service;

import com.ledger.model.Expense;
import com.ledger.repository.ExpenseRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A fake repository that keeps expenses in a Map instead of a database.
 *
 * <p>It is only used by the service tests. Because LedgerService depends on the
 * ExpenseRepository interface, we can give it this fake and test the business rules
 * quickly, without touching SQLite.
 */
class InMemoryExpenseRepository implements ExpenseRepository {

    private final Map<Long, Expense> expensesById = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Expense save(Expense expense) {
        Expense saved = expense.withId(nextId++);
        expensesById.put(saved.getId(), saved);
        return saved;
    }

    @Override
    public List<Expense> findAll() {
        List<Expense> all = new ArrayList<>(expensesById.values());
        all.sort(Comparator.comparing(Expense::getDate).thenComparing(Expense::getId));
        return all;
    }

    @Override
    public List<Expense> findByCategory(String category) {
        return findAll().stream()
                .filter(e -> e.getCategory().equals(category))
                .collect(Collectors.toList());
    }

    @Override
    public boolean deleteById(long id) {
        return expensesById.remove(id) != null;
    }
}
