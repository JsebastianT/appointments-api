package com.jsebastiant.appointments;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Pins "now" to Monday, January 14, 2030 at 09:00 so the tests never depend on the real date. */
@TestConfiguration
public class FixedClockConfig {

    public static final ZoneId ZONE = ZoneId.of("America/New_York");
    public static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 14, 9, 0);

    public static Clock fixedClock() {
        return Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
    }

    @Bean
    @Primary
    Clock testClock() {
        return fixedClock();
    }
}
