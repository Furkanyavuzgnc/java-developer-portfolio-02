// 081-ExpenseApprovalApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu for submitting expenses and following their
// way through the chain.

import approval.ApprovalOffice;
import approval.Decision;
import approval.ExpenseRequest;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ExpenseApprovalApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final ApprovalOffice office = new ApprovalOffice();

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== EXPENSE APPROVAL =====");
                System.out.println("1. Submit an Expense");
                System.out.println("2. Submit Example Expenses");
                System.out.println("3. Show the Approval Chain");
                System.out.println("4. Show Remaining Budgets");
                System.out.println("5. Show History");
                System.out.println("6. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> submit();
                    case "2" -> submitExamples();
                    case "3" -> System.out.println(String.join("\n  -> ", office.chainDescription()));
                    case "4" -> {
                        for (ExpenseRequest.Category category : ExpenseRequest.Category.values()) {
                            System.out.printf("%-9s %10s%n", category, office.remainingBudget(category));
                        }
                    }
                    case "5" -> showHistory();
                    case "6" -> running = false;
                    default -> System.out.println("Invalid choice! Please select 1-6.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void submit() {

        try {
            String employee = readLine("Employee: ");

            for (ExpenseRequest.Category category : ExpenseRequest.Category.values()) {
                System.out.println("  " + (category.ordinal() + 1) + " = " + category);
            }

            int number = Integer.parseInt(readLine("Category: "));

            if (number < 1 || number > ExpenseRequest.Category.values().length) {
                throw new IllegalArgumentException("This category does not exist.");
            }

            BigDecimal amount = new BigDecimal(readLine("Amount: ").replace(',', '.'));
            String reason = readLine("Reason: ");
            boolean receipt = readLine("Is there a receipt? (y/n): ").equalsIgnoreCase("y");

            show(office.submit(employee, ExpenseRequest.Category.values()[number - 1], amount, reason, receipt));
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a valid number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void submitExamples() {

        show(office.submit("Deniz", ExpenseRequest.Category.TRAVEL, new BigDecimal("120.50"), "Train ticket", true));
        show(office.submit("Mira", ExpenseRequest.Category.OTHER, new BigDecimal("80"), "Office plants", false));
        show(office.submit("Ege", ExpenseRequest.Category.HARDWARE, new BigDecimal("2400"), "Laptop", true));
        show(office.submit("Team Lead", ExpenseRequest.Category.TRAINING, new BigDecimal("300"), "Java course", true));
        show(office.submit("Deniz", ExpenseRequest.Category.HARDWARE, new BigDecimal("40000"), "Server", true));
    }

    private static void show(Decision decision) {

        ExpenseRequest request = decision.request();
        System.out.println("\n#" + request.number() + " " + request.employee() + ", " + request.reason()
                + ", " + request.amount());
        decision.trail().forEach(step -> System.out.println("   " + step));
        System.out.println("   => " + decision.status() + " by " + decision.decidedBy()
                + ". " + decision.explanation());
    }

    private static void showHistory() {

        if (office.history().isEmpty()) {
            System.out.println("There are no requests yet.");
        }

        for (Decision decision : office.history()) {
            System.out.printf("%3d  %-12s %-9s %10s  %-8s by %s%n", decision.request().number(),
                    decision.request().employee(), decision.request().category(),
                    decision.request().amount(), decision.status(), decision.decidedBy());
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
