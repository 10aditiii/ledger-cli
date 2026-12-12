package com.ledger.repository;

import com.ledger.model.Expense;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests SQLiteExpenseRepository against a real SQLite file.
 *
 * <p>JUnit's @TempDir gives every test a new empty folder, so each test starts with an
 * empty database and the folder is deleted afterwards.
 */
class SQLiteExpenseRepositoryTest {

    @TempDir
    Path tempDir;

    private SQLiteExpenseRepository repository;

    @BeforeEach
    void setUp() {
        repository = new SQLiteExpenseRepository(tempDir.resolve("test.db").toString());
    }

    private Expense newExpense(String amount, String category, String note, LocalDate date) {
        return new Expense(null, new BigDecimal(amount), category, note, date);
    }

    @Test
    void saveAssignsIdAndCanBeReadBack() {
        Expense saved = repository.save(newExpense("12.50", "food", "Lunch", LocalDate.of(2026, 12, 1)));

        assertNotNull(saved.getId());
        List<Expense> all = repository.findAll();
        assertEquals(1, all.size());
        // equals() compares every field, so this checks amount, category, note and date survived the round trip.
        assertEquals(saved, all.get(0));
    }

    @Test
    void findAllIsSortedByDate() {
        repository.save(newExpense("5.00", "food", "Later", LocalDate.of(2026, 12, 5)));
        repository.save(newExpense("3.00", "food", "Earlier", LocalDate.of(2026, 12, 1)));

        List<Expense> all = repository.findAll();

        assertEquals("Earlier", all.get(0).getNote());
        assertEquals("Later", all.get(1).getNote());
    }

    @Test
    void findByCategoryFiltersRows() {
        repository.save(newExpense("10.00", "food", "Dinner", LocalDate.of(2026, 12, 1)));
        repository.save(newExpense("2.40", "transport", "Bus", LocalDate.of(2026, 12, 1)));

        List<Expense> transport = repository.findByCategory("transport");

        assertEquals(1, transport.size());
        assertEquals("Bus", transport.get(0).getNote());
    }

    @Test
    void deleteByIdRemovesRowAndReturnsTrue() {
        Expense saved = repository.save(newExpense("8.00", "books", "Notebook", LocalDate.of(2026, 12, 1)));

        assertTrue(repository.deleteById(saved.getId()));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void deleteByUnknownIdReturnsFalse() {
        assertFalse(repository.deleteById(42));
    }

    @Test
    void noteWithSqlCharactersIsStoredAsPlainText() {
        // Thanks to PreparedStatement this is stored as text, not run as SQL.
        String trickyNote = "'; DROP TABLE expenses; --";
        repository.save(newExpense("1.00", "misc", trickyNote, LocalDate.of(2026, 12, 1)));

        List<Expense> all = repository.findAll();
        assertEquals(1, all.size());
        assertEquals(trickyNote, all.get(0).getNote());
    }

    @Test
    void dataSurvivesANewRepositoryOnTheSameFile() {
        String file = tempDir.resolve("persist.db").toString();
        new SQLiteExpenseRepository(file).save(newExpense("4.20", "food", "Snack", LocalDate.of(2026, 12, 3)));

        // A second repository object simulates starting the program again.
        List<Expense> all = new SQLiteExpenseRepository(file).findAll();

        assertEquals(1, all.size());
        assertEquals(new BigDecimal("4.20"), all.get(0).getAmount());
    }
}
