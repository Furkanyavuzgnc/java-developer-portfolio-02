// 148-TripsApplication.java
// Author: Furkan Yavuz Genç
// Description: The second service. It needs the first one, but it must also
// work without it.

package trips;

import breaker.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

@SpringBootApplication
public class TripsApplication {

    private static final Logger log = LoggerFactory.getLogger(TripsApplication.class);

    public static void main(String[] args) {
        start(args);
    }

    public static ConfigurableApplicationContext start(String... args) {
        return new SpringApplicationBuilder(TripsApplication.class).web(WebApplicationType.SERVLET)
                .properties("spring.config.name=trips").run(args);
    }

    // Never call another service without a timeout: the default is to wait
    // forever.
    @Bean
    RestClient weatherRestClient(@Value("${weather.url}") String url, @Value("${weather.timeout}") Duration timeout) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(timeout).build());
        factory.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @Bean
    CircuitBreaker weatherBreaker(@Value("${breaker.window}") int window,
                                  @Value("${breaker.minimum-calls}") int minimumCalls,
                                  @Value("${breaker.failure-rate}") double failureRate,
                                  @Value("${breaker.open-time}") Duration openTime,
                                  @Value("${breaker.trial-calls}") int trialCalls) {
        return new CircuitBreaker(
                new CircuitBreaker.Settings(window, minimumCalls, failureRate, openTime, trialCalls),
                error -> !(error instanceof UnknownCityException),
                state -> log.info("The circuit breaker for the weather is now {}.", state), Clock.systemUTC());
    }
}
