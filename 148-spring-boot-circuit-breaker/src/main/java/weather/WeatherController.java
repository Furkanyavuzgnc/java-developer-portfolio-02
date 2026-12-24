// 148-WeatherController.java
// Author: Furkan Yavuz Genç
// Description: Returns the weather, or fails on purpose.

package weather;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
class WeatherController {

    enum Mode {
        OK, ERROR, SLOW
    }

    record Weather(String city, int temperature, String sky) {
    }

    record State(Mode mode, int requests) {
    }

    private static final Map<String, Weather> WEATHER = Map.of(
            "ankara", new Weather("Ankara", 24, "sunny"),
            "izmir", new Weather("Izmir", 31, "sunny"),
            "berlin", new Weather("Berlin", 18, "cloudy"),
            "oslo", new Weather("Oslo", 12, "rain"));

    private final AtomicInteger requests = new AtomicInteger();
    private volatile Mode mode = Mode.OK;

    @GetMapping("/weather/{city}")
    Weather find(@PathVariable String city) throws InterruptedException {

        requests.incrementAndGet();

        if (mode == Mode.ERROR) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated error");
        }
        if (mode == Mode.SLOW) {
            Thread.sleep(3_000);
        }

        Weather weather = WEATHER.get(city.toLowerCase(Locale.ROOT));

        if (weather == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown city");
        }
        return weather;
    }

    // Only for trying the circuit breaker
    @PutMapping("/simulation/{newMode}")
    State change(@PathVariable Mode newMode) {
        mode = newMode;
        return state();
    }

    @GetMapping("/simulation")
    State state() {
        return new State(mode, requests.get());
    }
}
