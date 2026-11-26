package it.pw22.museum;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the museum booking application. */
@SpringBootApplication
public class MuseumBookingsApplication {

    /**
     * Start the local web server.
     *
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(MuseumBookingsApplication.class, args);
    }
}
