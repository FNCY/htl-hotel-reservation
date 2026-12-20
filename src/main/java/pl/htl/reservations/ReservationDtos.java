package pl.htl.reservations;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import pl.htl.offer.RoomCategory;

/**
 * Obiekty żądań i odpowiedzi modułu rezerwacji.
 */
public final class ReservationDtos {

    private ReservationDtos() {
    }

    /**
     * Formularz rezerwacji (US07).
     *
     * @param roomId identyfikator pokoju
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @param guests liczba gości
     * @param guestFirstName imię głównego gościa
     * @param guestLastName nazwisko głównego gościa
     * @param guestPhone dziewięciocyfrowy numer telefonu
     */
    public record CreateReservationRequest(
            @NotNull Long roomId,
            @NotNull LocalDate checkIn,
            @NotNull LocalDate checkOut,
            @Min(1) @Max(6) int guests,
            @NotBlank @Size(max = 100) String guestFirstName,
            @NotBlank @Size(max = 100) String guestLastName,
            @NotNull @Pattern(regexp = "\\d{9}") String guestPhone) {

        /**
         * Termin, liczba gości i dane gościa w postaci domenowej.
         *
         * @param range zweryfikowany termin
         * @return dane pobytu
         */
        public Reservation.Stay toStay(DateRange range) {
            return new Reservation.Stay(range, guests,
                    new Reservation.Guest(guestFirstName.trim(), guestLastName.trim(), guestPhone));
        }
    }

    /**
     * Rezerwacja w odpowiedzi API.
     *
     * @param id identyfikator
     * @param number numer HTL-RRRR-XXXXX
     * @param roomId identyfikator pokoju
     * @param roomNumber numer pokoju
     * @param category standard pokoju
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @param guests liczba gości
     * @param guestName imię i nazwisko gościa
     * @param totalPrice kwota do zapłaty w recepcji
     * @param status status
     * @param freeCancellationUntil termin bezpłatnego anulowania
     * @param selfCancellable czy przycisk anulowania jest aktywny
     */
    public record ReservationView(
            Long id,
            String number,
            Long roomId,
            String roomNumber,
            RoomCategory category,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            String guestName,
            BigDecimal totalPrice,
            ReservationStatus status,
            ZonedDateTime freeCancellationUntil,
            boolean selfCancellable) {
    }
}
