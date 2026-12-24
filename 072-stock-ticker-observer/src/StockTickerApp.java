// 072-StockTickerApp.java
// Author: Furkan Yavuz Genç
// Description: A console trading room where observers can be added and
// removed while prices change.

import market.StockExchange;
import market.Subscription;
import observers.Portfolio;
import observers.PriceAlert;
import observers.PriceHistory;
import observers.TickerDisplay;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;
import java.util.TreeMap;

public class StockTickerApp {

    private static final StockExchange exchange = new StockExchange(new Random());
    private static final Portfolio portfolio = new Portfolio();
    private static final PriceHistory history = new PriceHistory();

    // Null means that the ticker is switched off.
    private static Subscription ticker;

    public static void main(String[] args) {

        // The companies are invented.
        exchange.list("ANKA", "120.50");
        exchange.list("BOLT", "48.20");
        exchange.list("CEDR", "305.00");
        exchange.list("DUNE", "9.75");

        exchange.subscribeAll(history);
        ticker = exchange.subscribeAll(new TickerDisplay());

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== STOCK TICKER (OBSERVER PATTERN) =====");
        System.out.println("All companies and prices are invented.");
        showHelp();

        while (true) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String[] parts = scanner.nextLine().trim().split("\\s+");

            if (parts[0].equals("exit")) {
                break;
            }

            try {
                execute(parts);
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a valid number.");
            } catch (ArrayIndexOutOfBoundsException e) {
                System.out.println("Error: Something is missing. Type 'help'.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("Goodbye!");
    }

    private static void showHelp() {

        System.out.println("""
                Commands:
                  next [n]                  run one or more trading rounds
                  prices                    show all prices
                  alert <symbol> <price>    get a message when a price is reached
                  buy <symbol> <shares>     sell <symbol>     portfolio
                  chart <symbol>            draw the price history
                  ticker                    switch the ticker on or off
                  help, exit""");
    }

    private static void execute(String[] parts) {

        switch (parts[0]) {
            case "" -> { }
            case "help" -> showHelp();
            case "next" -> {
                int rounds = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;

                if (rounds < 1 || rounds > 1000) {
                    throw new IllegalArgumentException("Choose between 1 and 1000 rounds.");
                }

                for (int i = 0; i < rounds; i++) {
                    exchange.nextTick();
                }
            }
            case "prices" -> new TreeMap<>(exchange.prices()).forEach((symbol, price) ->
                    System.out.println("  " + symbol + " " + price));
            case "alert" -> {
                new PriceAlert(exchange, symbol(parts), positive(new BigDecimal(parts[2])));
                System.out.println("The alert is active.");
            }
            case "buy" -> {
                int shares = Integer.parseInt(parts[2]);
                positive(BigDecimal.valueOf(shares));
                portfolio.buy(exchange, symbol(parts), shares);
                portfolio.print();
            }
            case "sell" -> System.out.println("Sold with a profit of " + portfolio.sellAll(symbol(parts)));
            case "portfolio" -> portfolio.print();
            case "chart" -> history.draw(symbol(parts));
            case "ticker" -> toggleTicker();
            default -> System.out.println("Unknown command. Type 'help'.");
        }
    }

    private static void toggleTicker() {

        if (ticker == null) {
            ticker = exchange.subscribeAll(new TickerDisplay());
            System.out.println("The ticker is on.");
        } else {
            ticker.cancel();
            ticker = null;
            System.out.println("The ticker is off.");
        }
    }

    private static String symbol(String[] parts) {
        return parts[1].toUpperCase(Locale.ROOT);
    }

    private static BigDecimal positive(BigDecimal number) {

        if (number.signum() <= 0) {
            throw new IllegalArgumentException("The number must be positive.");
        }

        return number;
    }
}
