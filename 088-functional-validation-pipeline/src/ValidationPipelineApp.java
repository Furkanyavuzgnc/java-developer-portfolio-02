// 088-ValidationPipelineApp.java
// Author: Furkan Yavuz Genç
// Description: Validates example orders and an order that is typed on the
// console.

import shop.Order;
import shop.OrderRules;
import validation.Result;
import validation.ValidationError;

import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class ValidationPipelineApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== FUNCTIONAL VALIDATION PIPELINE =====");

        Order.Address address = new Order.Address("Example Street 1", "Izmir", "35000");
        Order good = new Order("Deniz", "deniz@example.com", 30, address,
                List.of(new Order.Item("Keyboard", 1, 49.90), new Order.Item("Cable", 2, 5.50)), "SPRING");

        Order bad = new Order(" ", "not-an-email", 12, new Order.Address("", "X", "12"),
                List.of(new Order.Item("Mouse", 0, 20), new Order.Item("", 1, -5)), "SPRING");

        show("A correct order", OrderRules.ORDER.validate(good));
        show("An order with many mistakes", OrderRules.ORDER.validate(bad));
        show("An order without address and items",
                OrderRules.ORDER.validate(new Order("Mira", "mira@example.com", 40, null, List.of(), null)));

        System.out.println("\nNow enter your own order for one keyboard (49.90 each):");
        Result<Order> order = readOrder();
        show("Your order", order);
    }

    // combine collects the errors of independent inputs, flatMap runs the
    // rules only when both numbers could be read.
    private static Result<Order> readOrder() {

        String customer = ask("Name: ");
        String email = ask("Email: ");
        Result<Integer> age = parseInt("age", ask("Age: "));
        Result<Integer> quantity = parseInt("quantity", ask("Quantity: "));

        return age.combine(quantity, (years, count) -> new Order(customer, email, years,
                        new Order.Address("Example Street 1", "Izmir", "35000"),
                        List.of(new Order.Item("Keyboard", count, 49.90)), null))
                .flatMap(OrderRules.ORDER::validate);
    }

    private static Result<Integer> parseInt(String field, String text) {
        try {
            return Result.valid(Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return Result.invalid(field, "'" + text + "' is not a whole number");
        }
    }

    private static void show(String title, Result<Order> result) {

        System.out.println("\n" + title + ":");

        // Both cases must be handled, otherwise the code does not compile.
        switch (result.map(Order::total)) {
            case Result.Valid<Double>(Double total) ->
                    System.out.printf(Locale.ROOT, "  VALID, the total is %.2f%n", total);
            case Result.Invalid<Double>(List<ValidationError> errors) -> {
                System.out.println("  INVALID, " + errors.size() + " problem(s):");
                errors.forEach(error -> System.out.println("   - " + error));
            }
        }
    }

    private static String ask(String prompt) {

        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }
}
