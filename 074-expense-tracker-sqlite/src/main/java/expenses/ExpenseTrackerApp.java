// 074-ExpenseTrackerApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu of the expense tracker. The data is stored
// in the file expenses.db.

package expenses;

import expenses.database.Database;
import expenses.database.ExpenseRepository;
import expenses.model.CategorySummary;
import expenses.model.Expense;
import expenses.model.Money;

import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ExpenseTrackerApp {

    private static final int MAX_ROWS = 25;
    private static final int BAR_WIDTH = 30;

    private static final Scanner scanner = new Scanner(System.in);
    private static ExpenseRepository repository;

    public static void main(String[] args) {

        String file = args.length > 0 ? args[0] : "expenses.db";

        // The database is closed automatically at the end of this block.
        try (Database database = new Database("jdbc:sqlite:" + file)) {

            repository = new ExpenseRepository(database.connection());
            boolean running = true;

            while (running) {
                showMenu();
                running = runChoice(readLine("Enter your choice: "));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }

        System.out.println("Goodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== EXPENSE TRACKER =====");
        System.out.println("1. Add Expense");
        System.out.println("2. Search Expenses");
        System.out.println("3. Delete Expense");
        System.out.println("4. Set Monthly Budget");
        System.out.println("5. Monthly Report");
        System.out.println("6. Yearly Overview");
        System.out.println("7. Exit");
    }

    private static boolean runChoice(String choice) throws SQLException {

        try {
            switch (choice) {
                case "1" -> addExpense();
                case "2" -> search();
                case "3" -> System.out.println(repository.delete(Integer.parseInt(readLine("Expense ID: ")))
                        ? "The expense was deleted." : "There is no such expense.");
                case "4" -> {
                    String category = readName("Category: ");
                    repository.setBudget(category, Money.parse(readLine("Budget per month: ")));
                    System.out.println("The budget was saved.");
                }
                case "5" -> showMonth();
                case "6" -> showYear();
                case "7" -> {
                    return false;
                }
                default -> System.out.println("Invalid choice! Please select 1-7.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a whole number.");
        } catch (DateTimeException e) {
            System.out.println("Error: That is not a valid date.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    private static void addExpense() throws SQLException {

        String date = readLine("Date (yyyy-MM-dd, Enter = today): ");
        LocalDate day = date.isEmpty() ? LocalDate.now() : LocalDate.parse(date);
        String category = readName("Category: ");
        long cents = Money.parse(readLine("Amount: "));
        String note = readLine("Note: ");

        System.out.println("Saved with ID " + repository.add(day, category, note, cents) + ".");
    }

    private static void search() throws SQLException {

        List<Expense> expenses = repository.search(readLine("Search text (Enter = all): "), MAX_ROWS);

        System.out.printf("%4s  %-10s  %-12s %12s  %s%n", "ID", "Date", "Category", "Amount", "Note");

        for (Expense expense : expenses) {
            System.out.printf("%4d  %-10s  %-12s %12s  %s%n", expense.id(), expense.date(),
                    expense.category(), Money.format(expense.cents()), expense.note());
        }

        System.out.println(expenses.size() == MAX_ROWS ? "Only the newest " + MAX_ROWS + " are shown."
                : expenses.size() + " expense(s) found.");
    }

    private static void showMonth() throws SQLException {

        String text = readLine("Month (yyyy-MM, Enter = this month): ");
        YearMonth month = text.isEmpty() ? YearMonth.now() : YearMonth.parse(text);
        List<CategorySummary> summaries = repository.monthlyReport(month);
        long total = 0;

        System.out.printf("%n%-12s %6s %12s %12s%n", "Category", "Count", "Total", "Budget");

        for (CategorySummary summary : summaries) {

            total += summary.cents();
            String budget = summary.budgetCents() == null ? "-" : Money.format(summary.budgetCents());

            System.out.printf("%-12s %6d %12s %12s%s%n", summary.category(), summary.count(),
                    Money.format(summary.cents()), budget, summary.isOverBudget() ? "  OVER BUDGET!" : "");
        }

        System.out.println("Total for " + month + ": " + Money.format(total));
    }

    private static void showYear() throws SQLException {

        int year = Integer.parseInt(readLine("Year: "));
        Map<Integer, Long> totals = repository.yearlyTotals(year);

        if (totals.isEmpty()) {
            System.out.println("There are no expenses in " + year + ".");
            return;
        }

        long highest = totals.values().stream().mapToLong(Long::longValue).max().orElseThrow();

        for (Month month : Month.values()) {

            long total = totals.getOrDefault(month.getValue(), 0L);
            int bar = (int) (total * BAR_WIDTH / highest);
            System.out.printf("%-10s %12s %s%n", month, Money.format(total), "#".repeat(bar));
        }
    }

    private static String readName(String prompt) {

        String name = readLine(prompt);

        if (name.isEmpty()) {
            throw new IllegalArgumentException("The category cannot be empty.");
        }

        return name;
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
