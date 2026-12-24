// 148-WeatherClient.java
// Author: Furkan Yavuz Genç
// Description: Asks the weather service and has a plan B.

package trips;

import breaker.CircuitBreaker;
import breaker.CircuitOpenException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
class WeatherClient {

    enum Source {
        // Asked right now
        LIVE,
        // The last known answer, because the service does not work
        OLD,
        // Never asked before, and the service does not work
        NONE
    }

    record Weather(String city, int temperature, String sky) {
    }

    record Report(Source source, Weather weather) {
    }

    private final RestClient http;
    private final CircuitBreaker breaker;

    // It contains only cities that the weather service knows, so it stays small.
    private final Map<String, Weather> lastAnswers = new ConcurrentHashMap<>();

    WeatherClient(RestClient http, CircuitBreaker breaker) {
        this.http = http;
        this.breaker = breaker;
    }

    Report find(String city) {

        String key = city.toLowerCase(Locale.ROOT);

        try {
            Weather weather = breaker.call(() -> request(key));
            lastAnswers.put(key, weather);
            return new Report(Source.LIVE, weather);
        } catch (RestClientException | CircuitOpenException e) {
            Weather old = lastAnswers.get(key);
            return new Report(old == null ? Source.NONE : Source.OLD, old);
        }
    }

    private Weather request(String city) {
        try {
            Weather weather = http.get().uri("/weather/{city}", city).retrieve().body(Weather.class);
            if (weather == null) {
                throw new RestClientException("The answer is empty.");
            }
            return weather;
        } catch (HttpClientErrorException.NotFound e) {
            throw new UnknownCityException(city);
        }
    }
}
