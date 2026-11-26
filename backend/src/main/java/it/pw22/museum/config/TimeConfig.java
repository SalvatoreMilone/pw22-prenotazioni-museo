package it.pw22.museum.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configures the time used for reservations. */
@Configuration
public class TimeConfig {

    /**
     * Give services access to the system clock in UTC.
     *
     * @return the system clock
     */
    @Bean
    public Clock bookingClock() {
        return Clock.systemUTC();
    }
}
