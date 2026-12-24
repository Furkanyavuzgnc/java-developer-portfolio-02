// 148-DemoApp.java
// Author: Furkan Yavuz Genç
// Description: Starts both services and shows what happens when one of them
// fails.

package demo;

import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.context.ConfigurableApplicationContext;
import trips.TripsApplication;
import weather.WeatherApplication;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class DemoApp {

    private static final String WEATHER = "http://localhost:8081";
    private static final String TRIPS = "http://localhost:8080";

    public static void main(String[] args) throws IOException, InterruptedException {

        System.setProperty("logging.level.root", "warn");
        System.setProperty("spring.main.banner-mode", "off");

        try (ConfigurableApplicationContext _ = WeatherApplication.start();
             ConfigurableApplicationContext _ = TripsApplication.start();
             HttpClient http = HttpClient.newHttpClient()) {

            // The expected timeouts would only disturb here.
            LoggingSystem.get(DemoApp.class.getClassLoader()).setLogLevel("ROOT", LogLevel.ERROR);
            System.out.println("===== CIRCUIT BREAKER DEMO =====");

            show(http, "Everything works", 2);
            send(http, "PUT", WEATHER + "/simulation/SLOW");
            show(http, "The weather service needs 3 seconds, the timeout is 500 ms", 8);
            send(http, "PUT", WEATHER + "/simulation/OK");
            show(http, "It works again, but the circuit breaker does not know it yet", 1);
            System.out.println("\n(waiting for the end of the break)");
            Thread.sleep(5_000);
            show(http, "Trial calls, then back to normal", 4);
        }
    }

    private static void show(HttpClient http, String title, int count) throws IOException, InterruptedException {
        System.out.println("\n" + title + ":");
        for (int i = 0; i < count; i++) {
            long start = System.nanoTime();
            String trip = send(http, "GET", TRIPS + "/trips/oslo");
            long millis = (System.nanoTime() - start) / 1_000_000;
            String source = trip.replaceAll(".*\"source\":\"(\\w+)\".*", "$1");
            String state = send(http, "GET", TRIPS + "/breaker").replaceAll(".*\"state\":\"(\\w+)\".*", "$1");
            System.out.printf("  %4d ms, weather: %-5s breaker: %s%n", millis, source, state);
        }
    }

    private static String send(HttpClient http, String method, String url) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(URI.create(url)).method(method, HttpRequest.BodyPublishers.noBody())
                .build(), HttpResponse.BodyHandlers.ofString()).body();
    }
}
