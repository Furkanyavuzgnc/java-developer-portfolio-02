// 148-TripController.java
// Author: Furkan Yavuz Genç
// Description: Recommends what to do in a city.

package trips;

import breaker.CircuitBreaker;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TripController {

    record Trip(String city, String recommendation, WeatherClient.Report report) {
    }

    private final WeatherClient weather;
    private final CircuitBreaker breaker;

    TripController(WeatherClient weather, CircuitBreaker breaker) {
        this.weather = weather;
        this.breaker = breaker;
    }

    // It always gives an answer, sometimes only a less precise one.
    @GetMapping("/trips/{city}")
    Trip find(@PathVariable String city) {

        WeatherClient.Report report = weather.find(city);
        String recommendation;

        if (report.weather() == null) {
            recommendation = "Take a jacket and look out of the window.";
        } else if (report.weather().sky().equals("rain")) {
            recommendation = "Visit a museum.";
        } else {
            recommendation = report.weather().temperature() >= 25 ? "Go to the beach." : "Walk through the old town.";
        }

        return new Trip(city, recommendation, report);
    }

    @GetMapping("/breaker")
    CircuitBreaker.Status status() {
        return breaker.status();
    }

    @ExceptionHandler
    ProblemDetail handle(UnknownCityException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
