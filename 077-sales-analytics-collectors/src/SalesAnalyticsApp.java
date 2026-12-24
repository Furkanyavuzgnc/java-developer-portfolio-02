// 077-SalesAnalyticsApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu of the sales reports. A CSV file can be
// given as an argument.

import analytics.SalesAnalytics;
import sales.Sale;
import sales.SalesData;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.TreeMap;
import java.util.TreeSet;

public class SalesAnalyticsApp {

    private static List<Sale> sales = SalesData.generate(2_000, 77);

    public static void main(String[] args) {

        if (args.length > 0) {
            load(args[0]);
        }

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {

            showMenu();

            if (!scanner.hasNextLine()) {
                break;
            }

            SalesAnalytics analytics = new SalesAnalytics(sales);

            switch (scanner.nextLine().trim()) {
                case "1" -> showSummary(analytics);
                case "2" -> analytics.productShares().forEach((product, share) ->
                        System.out.printf("%-12s %6s%% %s%n", product, share, "#".repeat(share.intValue() / 2)));
                case "3" -> showPivot(analytics.regionByChannel());
                case "4" -> showTrend(analytics);
                case "5" -> showTopSales(analytics);
                case "6" -> {
                    System.out.print("CSV file: ");
                    load(scanner.hasNextLine() ? scanner.nextLine().trim() : "");
                }
                case "7" -> export();
                case "8" -> running = false;
                default -> System.out.println("Invalid choice! Please select 1-8.");
            }
        }

        System.out.println("Goodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== SALES ANALYTICS (" + sales.size() + " sales) =====");
        System.out.println("1. Summary");
        System.out.println("2. Revenue Share by Product");
        System.out.println("3. Region and Channel Table");
        System.out.println("4. Monthly Trend");
        System.out.println("5. Top Three Sales by Region");
        System.out.println("6. Load a CSV File");
        System.out.println("7. Export the Data as CSV");
        System.out.println("8. Exit");
        System.out.print("Enter your choice: ");
    }

    private static void showSummary(SalesAnalytics analytics) {

        SalesAnalytics.Summary summary = analytics.summary();
        System.out.println("Orders          : " + summary.orders());
        System.out.println("Revenue         : " + summary.revenue());
        System.out.println("Average order   : " + summary.average());
        System.out.println("Median order    : " + summary.median());
        System.out.println("90th percentile : " + summary.percentile90());
        System.out.println("Parallel check  : " + (analytics.parallelGivesSameResult() ? "same result" : "DIFFERENT"));
    }

    // Collect all column names first, because a region may miss a channel.
    private static void showPivot(TreeMap<String, TreeMap<String, BigDecimal>> pivot) {

        TreeSet<String> columns = new TreeSet<>();
        pivot.values().forEach(row -> columns.addAll(row.keySet()));

        System.out.printf("%-10s", "Region");
        columns.forEach(column -> System.out.printf("%14s", column));
        System.out.printf("%14s%n", "Total");

        for (Map.Entry<String, TreeMap<String, BigDecimal>> row : pivot.entrySet()) {

            System.out.printf("%-10s", row.getKey());
            columns.forEach(column -> System.out.printf("%14s", row.getValue().getOrDefault(column, BigDecimal.ZERO)));
            System.out.printf("%14s%n", row.getValue().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        }
    }

    private static void showTrend(SalesAnalytics analytics) {

        System.out.printf("%-10s %12s %9s %14s%n", "Month", "Revenue", "Change", "Total so far");

        for (SalesAnalytics.MonthRow row : analytics.monthlyTrend()) {
            System.out.printf("%-10s %12s %9s %14s%n", row.month(), row.revenue(),
                    row.change() == null ? "-" : row.change() + "%", row.runningTotal());
        }
    }

    private static void showTopSales(SalesAnalytics analytics) {

        analytics.topSalesByRegion(3).forEach((region, best) -> {
            System.out.println(region + ":");
            best.forEach(sale -> System.out.println("  " + sale.date() + "  " + sale.quantity() + " x "
                    + sale.product() + " = " + sale.revenue()));
        });
    }

    private static void load(String file) {

        try {
            sales = SalesData.load(Path.of(file));
            System.out.println("Loaded " + sales.size() + " sales.");
        } catch (IOException e) {
            System.out.println("Error: The file could not be read.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void export() {

        try {
            SalesData.save(Path.of("sales.csv"), sales);
            System.out.println("Saved as sales.csv.");
        } catch (IOException e) {
            System.out.println("Error: The file could not be written.");
        }
    }
}
