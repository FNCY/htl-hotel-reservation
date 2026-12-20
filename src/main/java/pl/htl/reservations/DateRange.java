package pl.htl.reservations;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import pl.htl.common.DomainException;

/**
 * Termin pobytu: data przyjazdu włącznie, data wyjazdu wyłącznie.
 *
 * @param checkIn data przyjazdu
 * @param checkOut data wyjazdu
 */
public record DateRange(LocalDate checkIn, LocalDate checkOut) {

    /**
     * Tworzy termin i sprawdza kolejność dat (US05, kryterium 1).
     *
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @return termin
     * @throws DomainException 400, gdy brakuje dat albo wyjazd nie jest po przyjeździe
     */
    public static DateRange of(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw DomainException.badRequest("Podaj datę przyjazdu i wyjazdu");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw DomainException.badRequest("Data wyjazdu musi być późniejsza niż data przyjazdu");
        }
        return new DateRange(checkIn, checkOut);
    }

    /**
     * Liczba dób.
     *
     * @return liczba nocy
     */
    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    /**
     * Czy terminy mają wspólną noc. Wyjazd jednego gościa w dniu przyjazdu drugiego nie jest kolizją.
     *
     * @param other drugi termin
     * @return true, gdy terminy kolidują
     */
    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }

    @Override
    public String toString() {
        return checkIn + " – " + checkOut;
    }
}
