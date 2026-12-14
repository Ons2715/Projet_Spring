package tn.fst.autoecole1.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    /** Horloge injectable : permet de tester les délais d'annulation de façon déterministe. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
