package com.ledger.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One expense in the ledger: how much was spent, on what category, a short note, and when.
 *
 * <p>The class is immutable: all fields are final and there are no setters.
 * Once an Expense is created it cannot change, which makes it safe to pass around.
 *
 * <p>Money is stored as {@link BigDecimal}, not double, because double cannot represent
 * values like 0.10 exactly and small rounding errors would add up in totals.
 */
public final class Expense {

    /** Database id. It is null for an expense that has not been saved yet. */
    private final Long id;
    private final BigDecimal amount;
    private final String category;
    private final String note;
    private final LocalDate date;

    public Expense(Long id, BigDecimal amount, String category, String note, LocalDate date) {
        this.id = id;
        this.amount = amount;
        this.category = category;
        this.note = note;
        this.date = date;
    }

    /**
     * Returns a copy of this expense with the given id.
     * The repository uses this after inserting a row, once the database has chosen the id.
     */
    public Expense withId(long newId) {
        return new Expense(newId, amount, category, note, date);
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCategory() {
        return category;
    }

    public String getNote() {
        return note;
    }

    public LocalDate getDate() {
        return date;
    }

    // equals and hashCode compare all fields, so two expenses with the same data are "equal".
    // This is handy in tests (assertEquals) and when expenses are stored in collections.
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Expense)) {
            return false;
        }
        Expense that = (Expense) other;
        return Objects.equals(id, that.id)
                && Objects.equals(amount, that.amount)
                && Objects.equals(category, that.category)
                && Objects.equals(note, that.note)
                && Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, amount, category, note, date);
    }

    @Override
    public String toString() {
        return "Expense{id=" + id + ", amount=" + amount + ", category='" + category
                + "', note='" + note + "', date=" + date + "}";
    }
}
