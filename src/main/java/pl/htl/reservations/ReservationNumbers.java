package pl.htl.reservations;

import java.time.Clock;
import java.time.Year;
import org.springframework.stereotype.Component;

/**
 * Generator numerów rezerwacji w formacie HTL-RRRR-XXXXX (US07, kryterium 2). Unikalność zapewnia
 * sekwencja bazy danych, więc równoległe transakcje nie dostaną tego samego numeru.
 */
@Component
public class ReservationNumbers {

    private final ReservationRepository reservations;
    private final Clock clock;

    /**
     * Tworzy generator.
     *
     * @param reservations repozytorium z dostępem do sekwencji
     * @param clock zegar w strefie hotelu
     */
    public ReservationNumbers(ReservationRepository reservations, Clock clock) {
        this.reservations = reservations;
        this.clock = clock;
    }

    /**
     * Kolejny numer rezerwacji.
     *
     * @return numer
     */
    public String next() {
        return format(Year.now(clock).getValue(), reservations.nextNumber());
    }

    static String format(int year, long sequence) {
        return String.format("HTL-%d-%05d", year, sequence);
    }
}
