// 112-TripPriceApp.java
// Author: Furkan Yavuz Genç
// Description: The console program.

import trip.Aggregator;
import trip.Aggregator.Report;
import trip.Offer;
import trip.Provider;
import trip.ProviderResult;
import trip.ProviderResult.Failure;
import trip.ProviderResult.Success;
import trip.SimulatedProvider;
import trip.TripRequest;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TripPriceApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== TRIP PRICE AGGREGATOR =====");
        System.out.println("All providers and prices are invented.");

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            while (true) {
                try {
                    TripRequest request = readRequest();
                    search(request, executor);
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }

                System.out.print("\nSearch again? (yes/no): ");
                if (!scanner.nextLine().trim().equalsIgnoreCase("yes")) {
                    break;
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static TripRequest readRequest() {
        return new TripRequest(readText("\nFrom (empty = Ankara): ", "Ankara"),
                readText("To (empty = Rome): ", "Rome"),
                LocalDate.now().plusDays(30),
                readNumber("Nights (empty = 3): ", 3),
                readNumber("Travelers (empty = 2): ", 2));
    }

    private static void search(TripRequest request, ExecutorService executor) {

        // Every kind of behaviour: fast, slow, unreliable, broken and too slow.
        List<Provider> providers = List.of(
                new SimulatedProvider("Blue Wing", "Flight", 180, 600, 0, executor),
                new SimulatedProvider("Cloud Nine Air", "Flight", 150, 1200, 0, executor),
                new SimulatedProvider("Rail & Sea", "Train", 130, 400, 1, executor),
                new SimulatedProvider("Sleep Inn", "Hotel", 45, 300, 0, executor),
                new SimulatedProvider("Grand Rooms", "Hotel", 80, 900, 0, executor),
                new SimulatedProvider("Old Harbour", "Hotel", 60, 200, 99, executor),
                new SimulatedProvider("Turtle Travel", "Hotel", 30, 5000, 0, executor));

        System.out.printf("%nSearching %d providers for %s to %s, %s, %d nights, %d travelers ...%n",
                providers.size(), request.from(), request.to(), request.start(), request.nights(),
                request.travelers());

        // The answers are printed as they arrive. join() waits for the last one.
        Report report = new Aggregator(providers, Duration.ofSeconds(2), 1)
                .search(request, TripPriceApp::printResult).join();

        long sequential = report.results().stream().mapToLong(ProviderResult::millis).sum();
        System.out.println("Finished after " + report.millis() + " ms. One after another it would take about "
                + sequential + " ms.");

        printBestTrip(report);
    }

    private static void printResult(ProviderResult result) {
        System.out.println(switch (result) {
            case Success(var name, var millis, var offers) ->
                    "  %5d ms  %-15s %d offers".formatted(millis, name, offers.size());
            case Failure(var name, var millis, var reason) ->
                    "  %5d ms  %-15s failed: %s".formatted(millis, name, reason);
        });
    }

    private static void printBestTrip(Report report) {

        List<Offer> transport = new ArrayList<>(report.offers("Flight"));
        transport.addAll(report.offers("Train"));
        transport.sort((a, b) -> a.price().compareTo(b.price()));
        List<Offer> hotels = report.offers("Hotel");

        printOffers("Transport", transport);
        printOffers("Hotels", hotels);

        if (transport.isEmpty() || hotels.isEmpty()) {
            System.out.println("\nNo complete trip was found.");
            return;
        }

        BigDecimal total = transport.getFirst().price().add(hotels.getFirst().price());
        System.out.println("\nCheapest trip: " + transport.getFirst().provider() + " and "
                + hotels.getFirst().provider() + " for " + total + " EUR");
    }

    private static void printOffers(String title, List<Offer> offers) {
        System.out.println("\n" + title + ":");
        for (Offer offer : offers) {
            System.out.printf("  %-15s %-8s %-10s %10s EUR%n", offer.provider(), offer.kind(),
                    offer.description(), offer.price());
        }
    }

    private static String readText(String prompt, String fallback) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? fallback : input;
    }

    private static int readNumber(String prompt, int fallback) {

        while (true) {
            String input = readText(prompt, String.valueOf(fallback));
            if (input.matches("\\d{1,3}")) {
                return Integer.parseInt(input);
            }
            System.out.println("Please enter a number.");
        }
    }
}
