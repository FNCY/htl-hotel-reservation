package pl.htl.reservations;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Component;
import pl.htl.common.DomainException;

/**
 * Walidacja terminu względem bieżącej daty w strefie hotelu.
 */
@Component
public class StayDates {

    private final Clock clock;

    /**
     * Tworzy komponent.
     *
     * @param clock zegar w strefie hotelu
     */
    public StayDates(Clock clock) {
        this.clock = clock;
    }

    /**
     * Sprawdza termin nowej rezerwacji lub wyszukiwania (US05, kryterium 1).
     *
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @return termin
     * @throws DomainException 400, gdy przyjazd jest w przeszłości albo daty są w złej kolejności
     */
    public DateRange validateNew(LocalDate checkIn, LocalDate checkOut) {
        DateRange range = DateRange.of(checkIn, checkOut);
        if (checkIn.isBefore(today())) {
            throw DomainException.badRequest("Data przyjazdu nie może być wcześniejsza niż dzisiaj");
        }
        return range;
    }

    /**
     * Bieżąca data w strefie hotelu.
     *
     * @return dzisiejsza data
     */
    public LocalDate today() {
        return LocalDate.now(clock);
    }
}
