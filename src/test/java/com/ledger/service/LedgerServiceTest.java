package com.ledger.service;

import com.ledger.exception.ExpenseNotFoundException;
import com.ledger.exception.InvalidExpenseException;
import com.ledger.model.Expense;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the business rules in LedgerService.
 * Each test gets a fresh service backed by an empty in-memory repository.
 */
class LedgerServiceTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_2 = LocalDate.of(2026, 12, 2);

    private LedgerService service;

    @BeforeEach
    void setUp() {
        service = new LedgerService(new InMemoryExpenseRepository());
    }

    @Test
    void addValidExpenseIsSavedWithAnId() {
        Expense saved = service.addExpense(new BigDecimal("12.50"), "food", "Lunch", DEC_1);

        assertNotNull(saved.getId());
        assertEquals(new BigDecimal("12.50"), saved.getAmount());
        assertEquals(1, service.listAll().size());
    }

    @Test
    void negativeAmountIsRejected() {
        InvalidExpenseException error = assertThrows(InvalidExpenseException.class,
                () -> service.addExpense(new BigDecimal("-5"), "food", "Refund?", DEC_1));

        assertEquals("Amount must be greater than zero", error.getMessage());
        assertTrue(service.listAll().isEmpty(), "nothing should be saved");
    }

    @Test
    void zeroAmountIsRejected() {
        assertThrows(InvalidExpenseException.class,
                () -> service.addExpense(BigDecimal.ZERO, "food", "", DEC_1));
    }

    @Test
    void blankCategoryIsRejected() {
        InvalidExpenseException error = assertThrows(InvalidExpenseException.class,
                () -> service.addExpense(new BigDecimal("3.00"), "   ", "Coffee", DEC_1));

        assertEquals("Category cannot be blank", error.getMessage());
    }

    @Test
    void missingDateIsRejected() {
        assertThrows(InvalidExpenseException.class,
                () -> service.addExpense(new BigDecimal("3.00"), "food", "Coffee", null));
    }

    @Test
    void categoryIsTrimmedAndLowerCased() {
        Expense saved = service.addExpense(new BigDecimal("3.00"), "  Food ", "Coffee", DEC_1);

        assertEquals("food", saved.getCategory());
        assertEquals(1, service.listByCategory("FOOD").size());
    }

    @Test
    void listByCategoryReturnsOnlyThatCategory() {
        service.addExpense(new BigDecimal("10.00"), "food", "Dinner", DEC_1);
        service.addExpense(new BigDecimal("2.40"), "transport", "Bus", DEC_1);

        List<Expense> food = service.listByCategory("food");

        assertEquals(1, food.size());
        assertEquals("Dinner", food.get(0).getNote());
    }

    @Test
    void deleteExistingExpenseRemovesIt() {
        Expense saved = service.addExpense(new BigDecimal("8.00"), "books", "Notebook", DEC_1);

        service.deleteExpense(saved.getId());

        assertTrue(service.listAll().isEmpty());
    }

    @Test
    void deletingUnknownIdThrowsNotFound() {
        ExpenseNotFoundException error = assertThrows(ExpenseNotFoundException.class,
                () -> service.deleteExpense(999));

        assertEquals("No expense found with id 999", error.getMessage());
    }

    @Test
    void summaryAddsUpAmountsPerCategory() {
        service.addExpense(new BigDecimal("12.50"), "food", "Lunch", DEC_1);
        service.addExpense(new BigDecimal("20.00"), "food", "Groceries", DEC_2);
        service.addExpense(new BigDecimal("2.40"), "transport", "Bus", DEC_2);

        Map<String, BigDecimal> summary = service.summaryByCategory();

        assertEquals(2, summary.size());
        assertEquals(new BigDecimal("32.50"), summary.get("food"));
        assertEquals(new BigDecimal("2.40"), summary.get("transport"));
    }

    @Test
    void summaryOfEmptyLedgerIsEmpty() {
        assertTrue(service.summaryByCategory().isEmpty());
    }
}
