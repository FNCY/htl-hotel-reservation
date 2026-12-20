package pl.htl.reservations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import pl.htl.offer.RoomCategory;

/**
 * Zdarzenie do wysłania wiadomości e-mail po zatwierdzeniu transakcji (US08, US11).
 *
 * @param type rodzaj wiadomości
 * @param email adres klienta
 * @param number numer rezerwacji
 * @param roomNumber numer pokoju
 * @param category standard pokoju
 * @param checkIn data przyjazdu
 * @param checkOut data wyjazdu
 * @param total kwota pobytu
 * @param freeCancellationUntil termin bezpłatnego anulowania
 */
public record ReservationNotice(
        Type type,
        String email,
        String number,
        String roomNumber,
        RoomCategory category,
        LocalDate checkIn,
        LocalDate checkOut,
        BigDecimal total,
        ZonedDateTime freeCancellationUntil) {

    /**
     * Rodzaj wiadomości.
     */
    public enum Type {
        POTWIERDZENIE,
        ANULOWANIE
    }
}
