package com.ledger.repository;

import com.ledger.exception.StorageException;
import com.ledger.model.Expense;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores expenses in an SQLite database file using plain JDBC.
 *
 * <p>Every query uses a PreparedStatement with "?" placeholders. The values are sent to the
 * database separately from the SQL text, which protects against SQL injection
 * (for example a note containing "'; DROP TABLE expenses; --" is stored as plain text).
 *
 * <p>Each method opens its own connection inside try-with-resources, so the connection,
 * statement and result set are always closed, even when an exception happens.
 */
public class SQLiteExpenseRepository implements ExpenseRepository {

    // The amount is stored as TEXT (e.g. "12.50") so the exact BigDecimal value is kept.
    // The date is stored as TEXT in ISO format (e.g. "2026-12-01"), which also sorts correctly.
    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS expenses ("
                    + " id       INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " amount   TEXT    NOT NULL,"
                    + " category TEXT    NOT NULL,"
                    + " note     TEXT    NOT NULL,"
                    + " date     TEXT    NOT NULL"
                    + ")";

    private static final String INSERT_SQL =
            "INSERT INTO expenses (amount, category, note, date) VALUES (?, ?, ?, ?)";

    private static final String SELECT_ALL_SQL =
            "SELECT id, amount, category, note, date FROM expenses ORDER BY date, id";

    private static final String SELECT_BY_CATEGORY_SQL =
            "SELECT id, amount, category, note, date FROM expenses WHERE category = ? ORDER BY date, id";

    private static final String DELETE_SQL =
            "DELETE FROM expenses WHERE id = ?";

    /** JDBC URL, for example "jdbc:sqlite:ledger.db". */
    private final String jdbcUrl;

    /**
     * Creates the repository and makes sure the "expenses" table exists.
     *
     * @param databaseFile path of the SQLite file; it is created if it does not exist
     */
    public SQLiteExpenseRepository(String databaseFile) {
        this.jdbcUrl = "jdbc:sqlite:" + databaseFile;
        createTableIfMissing();
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    private void createTableIfMissing() {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE_SQL);
        } catch (SQLException e) {
            throw new StorageException("Could not create the expenses table", e);
        }
    }

    @Override
    public Expense save(Expense expense) {
        // RETURN_GENERATED_KEYS asks the driver to give us the id SQLite assigned to the new row.
        try (Connection connection = openConnection();
             PreparedStatement statement =
                     connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, expense.getAmount().toPlainString());
            statement.setString(2, expense.getCategory());
            statement.setString(3, expense.getNote());
            statement.setString(4, expense.getDate().toString());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return expense.withId(keys.getLong(1));
                }
            }
            throw new StorageException("Insert succeeded but no id was returned", null);
        } catch (SQLException e) {
            throw new StorageException("Could not save expense", e);
        }
    }

    @Override
    public List<Expense> findAll() {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rows = statement.executeQuery()) {
            return readExpenses(rows);
        } catch (SQLException e) {
            throw new StorageException("Could not read expenses", e);
        }
    }

    @Override
    public List<Expense> findByCategory(String category) {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_CATEGORY_SQL)) {

            statement.setString(1, category);
            try (ResultSet rows = statement.executeQuery()) {
                return readExpenses(rows);
            }
        } catch (SQLException e) {
            throw new StorageException("Could not read expenses for category " + category, e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {

            statement.setLong(1, id);
            // executeUpdate returns how many rows were changed: 1 if found, 0 if not.
            int rowsDeleted = statement.executeUpdate();
            return rowsDeleted > 0;
        } catch (SQLException e) {
            throw new StorageException("Could not delete expense " + id, e);
        }
    }

    /**
     * Turns every row of a result set into an Expense object.
     */
    private List<Expense> readExpenses(ResultSet rows) throws SQLException {
        List<Expense> expenses = new ArrayList<>();
        while (rows.next()) {
            expenses.add(new Expense(
                    rows.getLong("id"),
                    new BigDecimal(rows.getString("amount")),
                    rows.getString("category"),
                    rows.getString("note"),
                    LocalDate.parse(rows.getString("date"))));
        }
        return expenses;
    }
}
