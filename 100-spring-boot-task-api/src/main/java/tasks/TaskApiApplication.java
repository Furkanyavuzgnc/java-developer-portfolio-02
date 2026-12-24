// 100-TaskApiApplication.java
// Author: Furkan Yavuz Genç
// Description: Starts the Spring Boot application.

package tasks;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TaskApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskApiApplication.class, args);
    }
}
