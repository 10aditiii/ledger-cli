# ledger-cli

A small command-line personal expense ledger written in plain Java.
You can add expenses, list them (all or by category), delete them by id,
and see a summary of how much was spent in each category.
Data is stored in a local SQLite database file.

> **This is a learning project, built in December 2026** while I was a final-year
> Computer Science student. I built it to practise core Java, JDBC with plain SQL,
> layered design with interfaces, and unit testing with JUnit 5.
> No frameworks (such as Spring) are used, so every part is visible in the code.

## Tech used

- Java 17
- Maven (build tool)
- SQLite via the [`sqlite-jdbc`](https://github.com/xerial/sqlite-jdbc) driver
- JUnit 5 (tests)

## How to build and run

You need Java 17 or newer and Maven installed.

Run the tests:

```bash
mvn test
```

Build a runnable jar (this also runs the tests):

```bash
mvn package
```

Run the program:

```bash
java -jar target/ledger-cli-1.0.0.jar help
```

By default the data is saved in a file called `ledger.db` in the current folder.
To use a different file, set the `LEDGER_DB` environment variable:

```bash
LEDGER_DB=my-expenses.db java -jar target/ledger-cli-1.0.0.jar list
```

## Commands

| Command | What it does |
|---|---|
| `add <amount> <category> [note] [yyyy-mm-dd]` | Add an expense. The date defaults to today. |
| `list` | List all expenses, oldest first. |
| `list <category>` | List expenses in one category. |
| `delete <id>` | Delete an expense by its id. |
| `summary` | Show the total spent per category, plus an overall total. |
| `help` | Show the list of commands. |

Rules: the amount must be greater than zero and the category cannot be blank.
Categories are stored in lower case, so `Food` and `food` are the same category.

## Example session

In the examples, `ledger` is short for `java -jar target/ledger-cli-1.0.0.jar`.
This output is copied from a real run.

```text
$ ledger add 12.50 food "Lunch with friends" 2026-12-01
Added expense #1: 12.50 on food (2026-12-01)

$ ledger add 2.40 transport "Bus ticket" 2026-12-01
Added expense #2: 2.40 on transport (2026-12-01)

$ ledger add 20.00 Food "Groceries" 2026-12-03
Added expense #3: 20.00 on food (2026-12-03)

$ ledger add 15.99 books "Java textbook" 2026-12-05
Added expense #4: 15.99 on books (2026-12-05)

$ ledger list
ID   DATE           AMOUNT  CATEGORY     NOTE
1    2026-12-01      12.50  food         Lunch with friends
2    2026-12-01       2.40  transport    Bus ticket
3    2026-12-03      20.00  food         Groceries
4    2026-12-05      15.99  books        Java textbook

$ ledger list food
ID   DATE           AMOUNT  CATEGORY     NOTE
1    2026-12-01      12.50  food         Lunch with friends
3    2026-12-03      20.00  food         Groceries

$ ledger summary
CATEGORY          TOTAL
books             15.99
food              32.50
transport          2.40
ALL               50.89

$ ledger delete 2
Deleted expense #2

$ ledger delete 99
Error: No expense found with id 99

$ ledger add -5 food "oops"
Error: Amount must be greater than zero

$ ledger add 5 "  " "oops"
Error: Category cannot be blank
```

## Project structure

```text
ledger-cli/
├── pom.xml                                   Maven build: Java version, dependencies, plugins
├── README.md
└── src/
    ├── main/java/com/ledger/
    │   ├── Main.java                         Reads the command, calls the service, prints results
    │   ├── model/
    │   │   └── Expense.java                  One expense (immutable: id, amount, category, note, date)
    │   ├── repository/
    │   │   ├── ExpenseRepository.java        Interface: save, findAll, findByCategory, deleteById
    │   │   └── SQLiteExpenseRepository.java  JDBC implementation using PreparedStatement
    │   ├── service/
    │   │   └── LedgerService.java            Business rules and the per-category summary (streams)
    │   └── exception/
    │       ├── InvalidExpenseException.java  Bad input (e.g. negative amount, blank category)
    │       ├── ExpenseNotFoundException.java No expense with the given id
    │       └── StorageException.java         Wraps database (SQLException) errors
    └── test/java/com/ledger/
        ├── service/
        │   ├── LedgerServiceTest.java        Tests the business rules
        │   └── InMemoryExpenseRepository.java Fake repository used by the service tests
        └── repository/
            └── SQLiteExpenseRepositoryTest.java Tests the SQL code against a temporary SQLite file
```

### How the layers fit together

```text
Main  ──►  LedgerService  ──►  ExpenseRepository (interface)
                                      ▲
                                      │ implements
                               SQLiteExpenseRepository  ──►  ledger.db (SQLite)
```

- **Main** only handles text: parsing arguments and printing output.
- **LedgerService** holds the rules. It only knows the `ExpenseRepository` interface.
- **SQLiteExpenseRepository** is the only class that contains SQL.

## Design notes

- **Money uses `BigDecimal`**, not `double`, so values like `0.10` are exact.
  Amounts are stored in SQLite as text (e.g. `"12.50"`) to keep that exact value.
- **`PreparedStatement` with `?` placeholders** is used for every query, which prevents SQL injection.
  One test stores the note `'; DROP TABLE expenses; --` to check it is saved as plain text.
- **try-with-resources** closes every connection, statement and result set automatically.
- **The summary uses a stream**: `Collectors.groupingBy` groups expenses by category into a
  `TreeMap` (sorted by name), and `Collectors.reducing` adds up the amounts.
- **Tests**: the service is tested with an in-memory fake repository; the repository is tested
  against a real SQLite file in a temporary folder that JUnit creates and deletes.

## Possible next steps

Ideas I may try next for practice: an `edit` command, filtering by date range, and exporting to CSV.
