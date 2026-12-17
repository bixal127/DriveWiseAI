package com.drivewise.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /** Injected wherever "now" matters, so tests can fix the time. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
