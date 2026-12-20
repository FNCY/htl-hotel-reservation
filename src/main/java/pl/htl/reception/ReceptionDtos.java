package pl.htl.reception;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import pl.htl.offer.RoomState;
import pl.htl.reservations.PaymentMethod;

/**
 * Obiekty żądań i odpowiedzi panelu recepcji.
 */
public final class ReceptionDtos {

    private ReceptionDtos() {
    }

    /**
     * Wymeldowanie z formą płatności (US09).
     *
     * @param paymentMethod gotówka albo karta
     */
    public record CheckOutRequest(@NotNull PaymentMethod paymentMethod) {
    }

    /**
     * Zmiana stanu pokoju (US10).
     *
     * @param state nowy stan
     */
    public record RoomStateRequest(@NotNull RoomState state) {
    }

    /**
     * Zmiana terminu lub pokoju (US12).
     *
     * @param roomId identyfikator pokoju docelowego
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     */
    public record ModifyReservationRequest(@NotNull Long roomId, @NotNull LocalDate checkIn,
            @NotNull LocalDate checkOut) {
    }

    /**
     * Wpis historii zmian.
     *
     * @param changedBy identyfikator pracownika
     * @param changedAt czas zmiany
     * @param description opis
     */
    public record ChangeView(Long changedBy, Instant changedAt, String description) {
    }
}
