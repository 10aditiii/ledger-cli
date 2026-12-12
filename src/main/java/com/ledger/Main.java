package com.ledger;

import com.ledger.exception.ExpenseNotFoundException;
import com.ledger.exception.InvalidExpenseException;
import com.ledger.exception.StorageException;
import com.ledger.model.Expense;
import com.ledger.repository.SQLiteExpenseRepository;
import com.ledger.service.LedgerService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * Entry point of the program. It reads ONE command from the command-line arguments,
 * calls the LedgerService, and prints the result.
 *
 * <p>Examples:
 * <pre>
 *   java -jar ledger-cli.jar add 12.50 food "Lunch" 2026-12-01
 *   java -jar ledger-cli.jar list
 *   java -jar ledger-cli.jar list food
 *   java -jar ledger-cli.jar delete 3
 *   java -jar ledger-cli.jar summary
 * </pre>
 *
 * <p>Main only deals with text: parsing arguments and printing. All rules live in LedgerService.
 */
public class Main {

    /** Database file used when the LEDGER_DB environment variable is not set. */
    private static final String DEFAULT_DB_FILE = "ledger.db";

    public static void main(String[] args) {
        String dbFile = System.getenv().getOrDefault("LEDGER_DB", DEFAULT_DB_FILE);

        // Wiring: build the objects by hand. The service receives the repository it should use.
        LedgerService service = new LedgerService(new SQLiteExpenseRepository(dbFile));

        int exitCode = run(args, service);
        System.exit(exitCode);
    }

    /**
     * Runs one command and returns an exit code: 0 for success, 1 for an error.
     * Errors are turned into friendly messages here, so the user never sees a stack trace.
     */
    static int run(String[] args, LedgerService service) {
        if (args.length == 0) {
            printHelp();
            return 1;
        }
        String command = args[0].toLowerCase();
        try {
            switch (command) {
                case "add":
                    add(args, service);
                    break;
                case "list":
                    list(args, service);
                    break;
                case "delete":
                    delete(args, service);
                    break;
                case "summary":
                    summary(service);
                    break;
                case "help":
                    printHelp();
                    break;
                default:
                    System.err.println("Unknown command: " + args[0]);
                    printHelp();
                    return 1;
            }
            return 0;
        } catch (InvalidExpenseException | ExpenseNotFoundException e) {
            System.err.println("Error: " + e.getMessage());
            return 1;
        } catch (StorageException e) {
            System.err.println("Database error: " + e.getMessage());
            return 1;
        }
    }

    /** add &lt;amount&gt; &lt;category&gt; [note] [date] */
    private static void add(String[] args, LedgerService service) {
        if (args.length < 3) {
            throw new InvalidExpenseException("Usage: add <amount> <category> [note] [yyyy-mm-dd]");
        }
        BigDecimal amount = parseAmount(args[1]);
        String category = args[2];
        String note = args.length > 3 ? args[3] : "";
        // If no date is given we use today's date.
        LocalDate date = args.length > 4 ? parseDate(args[4]) : LocalDate.now();

        Expense saved = service.addExpense(amount, category, note, date);
        System.out.println("Added expense #" + saved.getId() + ": "
                + saved.getAmount() + " on " + saved.getCategory() + " (" + saved.getDate() + ")");
    }

    /** list            -> all expenses
     *  list &lt;category&gt; -> only that category */
    private static void list(String[] args, LedgerService service) {
        List<Expense> expenses = (args.length > 1)
                ? service.listByCategory(args[1])
                : service.listAll();

        if (expenses.isEmpty()) {
            System.out.println("No expenses found.");
            return;
        }
        System.out.printf("%-4s %-10s %10s  %-12s %s%n", "ID", "DATE", "AMOUNT", "CATEGORY", "NOTE");
        for (Expense e : expenses) {
            System.out.printf("%-4d %-10s %10s  %-12s %s%n",
                    e.getId(), e.getDate(), e.getAmount().toPlainString(), e.getCategory(), e.getNote());
        }
    }

    /** delete &lt;id&gt; */
    private static void delete(String[] args, LedgerService service) {
        if (args.length < 2) {
            throw new InvalidExpenseException("Usage: delete <id>");
        }
        long id;
        try {
            id = Long.parseLong(args[1]);
        } catch (NumberFormatException e) {
            throw new InvalidExpenseException("Id must be a whole number, got: " + args[1]);
        }
        service.deleteExpense(id);
        System.out.println("Deleted expense #" + id);
    }

    /** summary -> total per category, plus a grand total */
    private static void summary(LedgerService service) {
        Map<String, BigDecimal> totals = service.summaryByCategory();
        if (totals.isEmpty()) {
            System.out.println("No expenses found.");
            return;
        }
        System.out.printf("%-12s %10s%n", "CATEGORY", "TOTAL");
        for (Map.Entry<String, BigDecimal> entry : totals.entrySet()) {
            System.out.printf("%-12s %10s%n", entry.getKey(), entry.getValue().toPlainString());
        }
        // Another small stream: add up all category totals for the grand total.
        BigDecimal grandTotal = totals.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.printf("%-12s %10s%n", "ALL", grandTotal.toPlainString());
    }

    private static BigDecimal parseAmount(String text) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new InvalidExpenseException("Amount must be a number, got: " + text);
        }
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text); // expects yyyy-mm-dd
        } catch (DateTimeParseException e) {
            throw new InvalidExpenseException("Date must look like yyyy-mm-dd, got: " + text);
        }
    }

    private static void printHelp() {
        System.out.println("ledger-cli - a small personal expense ledger");
        System.out.println();
        System.out.println("Commands:");
        System.out.println("  add <amount> <category> [note] [yyyy-mm-dd]   add an expense (date defaults to today)");
        System.out.println("  list                                          list all expenses");
        System.out.println("  list <category>                               list expenses in one category");
        System.out.println("  delete <id>                                   delete an expense by id");
        System.out.println("  summary                                       total spent per category");
        System.out.println("  help                                          show this help");
    }
}
