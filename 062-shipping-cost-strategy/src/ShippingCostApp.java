// 062-ShippingCostApp.java
// Author: Furkan Yavuz Genç
// Description: A console application that compares the prices of all
// delivery options for a parcel.

import shipping.DistanceZoneStrategy;
import shipping.FlatRateStrategy;
import shipping.Parcel;
import shipping.ShippingCalculator;
import shipping.WeightBasedStrategy;

import java.math.BigDecimal;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ShippingCostApp {

    private static final Scanner scanner = new Scanner(System.in);

    // New options only need a new line here. No other code has to change.
    private static final ShippingCalculator calculator = new ShippingCalculator()
            .register("Post Office", new FlatRateStrategy("6.90", "5"))
            .register("Standard", new WeightBasedStrategy("4.50", "1.20")
                    .freeWhen(parcel -> parcel.orderValue().compareTo(new BigDecimal("150")) >= 0))
            .register("Express", new WeightBasedStrategy("4.50", "1.20").withSurcharge(75))
            .register("Regional", new DistanceZoneStrategy(Map.of(
                    0, new BigDecimal("0.80"),
                    100, new BigDecimal("1.50"),
                    500, new BigDecimal("2.75"))).atLeast("5.00"))

            // A strategy with one method can also be a simple lambda.
            .register("Bike Courier", parcel -> {
                if (parcel.distanceKm() > 15) {
                    throw new UnsupportedOperationException("only up to 15 km");
                }
                return new BigDecimal("9.99");
            });

    public static void main(String[] args) {

        System.out.println("===== SHIPPING COST CALCULATOR =====");

        System.out.println("\nExample: a light but large parcel (1 kg, 60x40x30 cm)");
        showQuotes(new Parcel(new BigDecimal("1"), 60, 40, 30, 320, new BigDecimal("80")));

        try {
            while (readLine("\nCalculate a parcel? (y/n): ").equalsIgnoreCase("y")) {
                calculateParcel();
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void calculateParcel() {

        try {
            BigDecimal weight = new BigDecimal(readLine("Weight in kg: "));
            String[] size = readLine("Size in cm (length x width x height): ").split("[x\\s]+");

            if (size.length != 3) {
                System.out.println("Error: Please enter the size like 30x20x10.");
                return;
            }

            int distance = Integer.parseInt(readLine("Distance in km: "));
            BigDecimal value = new BigDecimal(readLine("Order value: "));

            showQuotes(new Parcel(weight, Integer.parseInt(size[0]), Integer.parseInt(size[1]),
                    Integer.parseInt(size[2]), distance, value));
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter valid numbers, for example 2.5.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void showQuotes(Parcel parcel) {

        System.out.println("Real weight: " + parcel.weightKg() + " kg, volumetric weight: "
                + parcel.volumetricWeight() + " kg");

        for (ShippingCalculator.Quote quote : calculator.quotes(parcel)) {
            System.out.printf("  %-14s %s%n", quote.option(), quote.price()
                    .map(price -> String.format("%8s", price))
                    .orElse("not available (" + quote.note() + ")"));
        }

        calculator.cheapest(parcel).ifPresent(quote ->
                System.out.println("Cheapest: " + quote.option()));
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
