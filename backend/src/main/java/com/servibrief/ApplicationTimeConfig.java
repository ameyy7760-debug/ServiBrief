package com.servibrief;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.ZoneId;

@Configuration
public class ApplicationTimeConfig {
    @Bean
    public Clock applicationClock(@Value("${servibrief.timezone:Asia/Kolkata}") String timezone) {
        try {
            return Clock.system(ZoneId.of(timezone));
        } catch (DateTimeException ignored) {
            return Clock.systemUTC();
        }
    }
}
