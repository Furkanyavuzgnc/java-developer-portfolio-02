// 143-AuctionApplication.java
// Author: Furkan Yavuz Genç
// Description: Starts the application.

package auction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@SpringBootApplication
@EnableScheduling
public class AuctionApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuctionApplication.class, args);
    }

    // The tests can replace it to control the time.
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
