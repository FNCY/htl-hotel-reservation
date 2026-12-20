package pl.htl.common;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Zegar aplikacji. Reguły czasowe korzystają z wstrzykiwanego {@link Clock},
 * dzięki czemu testy ustawiają czas i strefę niezależnie od maszyny (TC-09).
 */
@Configuration
public class ClockConfig {

    /**
     * Zegar systemowy w strefie reguł biznesowych.
     *
     * @param properties parametry aplikacji
     * @return zegar
     */
    @Bean
    public Clock clock(HtlProperties properties) {
        return Clock.system(properties.zone());
    }
}
