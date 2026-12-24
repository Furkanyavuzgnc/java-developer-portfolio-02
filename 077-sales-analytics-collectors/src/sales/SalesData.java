// 077-SalesData.java
// Author: Furkan Yavuz Genç
// Description: Loads sales from a CSV file or creates realistic example data
// with a fixed seed.

package sales;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SalesData {

    private record Product(String name, String price, int popularity) {
    }

    private static final List<Product> PRODUCTS = List.of(
            new Product("Laptop", "899.00", 1), new Product("Headphones", "79.90", 5),
            new Product("Keyboard", "49.50", 4), new Product("Monitor", "219.00", 2),
            new Product("USB Cable", "9.90", 9));

    private static final List<String> REGIONS = List.of("North", "South", "East", "West");

    private SalesData() {
    }

    // The same seed always creates the same data.
    public static List<Sale> generate(int count, long seed) {

        Random random = new Random(seed);
        List<Sale> sales = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            Product product = PRODUCTS.get(random.nextInt(PRODUCTS.size()));
            LocalDate date = LocalDate.of(2025, 1, 1).plusDays(random.nextInt(365));

            // People buy more in November and December.
            int season = date.getMonthValue() >= 11 ? 2 : 1;

            sales.add(new Sale(date, REGIONS.get(random.nextInt(REGIONS.size())), product.name(),
                    random.nextInt(10) < 6 ? "Online" : "Store",
                    (1 + random.nextInt(product.popularity())) * season, new BigDecimal(product.price())));
        }

        return sales;
    }

    // Format: date,region,product,channel,quantity,unit price. The first line is a header.
    public static List<Sale> load(Path file) throws IOException {

        List<String> lines = Files.readAllLines(file);
        List<Sale> sales = new ArrayList<>();

        for (int i = 1; i < lines.size(); i++) {

            if (lines.get(i).isBlank()) {
                continue;
            }

            String[] values = lines.get(i).split(",");

            try {
                sales.add(new Sale(LocalDate.parse(values[0].trim()), values[1].trim(), values[2].trim(),
                        values[3].trim(), Integer.parseInt(values[4].trim()), new BigDecimal(values[5].trim())));
            } catch (DateTimeException | NumberFormatException | ArrayIndexOutOfBoundsException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + " is not valid: " + lines.get(i));
            }
        }

        if (sales.isEmpty()) {
            throw new IllegalArgumentException("The file contains no sales.");
        }

        return sales;
    }

    public static void save(Path file, List<Sale> sales) throws IOException {

        List<String> lines = new ArrayList<>(List.of("date,region,product,channel,quantity,unitPrice"));

        for (Sale sale : sales) {
            lines.add(String.join(",", sale.date().toString(), sale.region(), sale.product(), sale.channel(),
                    String.valueOf(sale.quantity()), sale.unitPrice().toPlainString()));
        }

        Files.write(file, lines);
    }
}
