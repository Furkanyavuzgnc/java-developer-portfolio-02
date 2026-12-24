// 148-WeatherApplication.java
// Author: Furkan Yavuz Genç
// Description: The first service. It knows the weather, but it does not
// always work.

package weather;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class WeatherApplication {

    public static void main(String[] args) {
        start(args);
    }

    // Both services are in the same project, so each one has its own file with
    // settings: weather.properties and trips.properties.
    public static ConfigurableApplicationContext start(String... args) {
        return new SpringApplicationBuilder(WeatherApplication.class).web(WebApplicationType.SERVLET)
                .properties("spring.config.name=weather").run(args);
    }
}
