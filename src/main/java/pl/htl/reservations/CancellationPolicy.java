package pl.htl.reservations;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.springframework.stereotype.Component;
import pl.htl.common.HtlProperties;

/**
 * Regulamin bezpłatnego anulowania (US11): klient anuluje sam, gdy do godziny 14:00 w dniu przyjazdu
 * zostało więcej niż 48 godzin. Godzinę 14:00 liczy w strefie hotelu, nie w strefie serwera (HTL-45, TC-09).
 */
@Component
public class CancellationPolicy {

    private final ZoneId zone;
    private final int checkInHour;
    private final Duration freePeriod;

    /**
     * Tworzy regulamin z parametrów aplikacji.
     *
     * @param properties parametry aplikacji
     */
    public CancellationPolicy(HtlProperties properties) {
        this.zone = properties.zone();
        this.checkInHour = properties.reservations().checkInHour();
        this.freePeriod = Duration.ofHours(properties.reservations().freeCancellationHours());
    }

    /**
     * Ostatnia chwila, po której samodzielne anulowanie jest zablokowane.
     *
     * @param checkIn data przyjazdu
     * @return termin graniczny w strefie hotelu
     */
    public ZonedDateTime deadline(LocalDate checkIn) {
        return checkIn.atTime(checkInHour, 0).atZone(zone).minus(freePeriod);
    }

    /**
     * Czy klient może anulować rezerwację samodzielnie.
     *
     * @param checkIn data przyjazdu
     * @param now bieżący czas
     * @return true, gdy do zameldowania zostało więcej niż 48 godzin
     */
    public boolean allowsSelfCancellation(LocalDate checkIn, Instant now) {
        return now.isBefore(deadline(checkIn).toInstant());
    }
}
