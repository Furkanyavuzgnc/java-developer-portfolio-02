// 148-TwoServicesTest.java
// Author: Furkan Yavuz Genç
// Description: Starts both services and lets one of them fail.

package trips;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import weather.WeatherApplication;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TwoServicesTest {

    private static ConfigurableApplicationContext weather;
    private static ConfigurableApplicationContext trips;
    private static HttpClient http;

    @BeforeAll
    static void start() {
        weather = WeatherApplication.start("--server.port=0");
        trips = TripsApplication.start("--server.port=0", "--weather.url=" + url(weather), "--weather.timeout=300ms",
                "--breaker.open-time=1s");
        http = HttpClient.newHttpClient();
    }

    @AfterAll
    static void stop() {
        http.close();
        trips.close();
        weather.close();
    }

    private static String url(ConfigurableApplicationContext context) {
        return "http://localhost:" + context.getEnvironment().getProperty("local.server.port");
    }

    private static HttpResponse<String> send(String method, String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).method(method, HttpRequest.BodyPublishers.noBody())
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String trip(String city) throws Exception {
        HttpResponse<String> response = send("GET", url(trips) + "/trips/" + city);
        assertEquals(200, response.statusCode());
        return response.body();
    }

    private static String weatherRequests() throws Exception {
        return send("GET", url(weather) + "/simulation").body();
    }

    private static void assertBreaker(String state) throws Exception {
        String status = send("GET", url(trips) + "/breaker").body();
        assertTrue(status.contains("\"state\":\"" + state + "\""), status);
    }

    private static void recover() throws Exception {
        send("PUT", url(weather) + "/simulation/OK");
        Thread.sleep(1_100);
        for (int i = 0; i < 10; i++) {
            assertTrue(trip("Oslo").contains("LIVE"));
        }
        assertBreaker("CLOSED");
    }

    @Test
    void theTripServiceWorksWithoutTheWeather() throws Exception {

        assertTrue(trip("Izmir").contains("Go to the beach."));

        for (String mode : new String[]{"ERROR", "SLOW"}) {

            recover();
            send("PUT", url(weather) + "/simulation/" + mode);

            for (int i = 0; i < 10; i++) {
                String answer = trip("Izmir");
                assertTrue(answer.contains("OLD") && answer.contains("31"), answer);
            }
            assertBreaker("OPEN");

            // While it is open, the weather service is left in peace and the
            // answers are fast.
            String before = weatherRequests();
            long start = System.nanoTime();
            assertTrue(trip("Berlin").contains("\"source\":\"NONE\",\"weather\":null"));
            assertTrue(System.nanoTime() - start < 250_000_000);
            assertEquals(before, weatherRequests());
        }

        recover();
    }

    @Test
    void unknownCitiesDoNotOpenTheCircuitBreaker() throws Exception {
        recover();
        for (int i = 0; i < 20; i++) {
            HttpResponse<String> response = send("GET", url(trips) + "/trips/atlantis");
            assertEquals(404, response.statusCode());
            assertTrue(response.body().contains("Unknown city: atlantis"));
        }
        assertBreaker("CLOSED");
    }
}
