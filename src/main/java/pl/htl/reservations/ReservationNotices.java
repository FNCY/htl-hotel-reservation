package pl.htl.reservations;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import pl.htl.accounts.UserAccount;
import pl.htl.accounts.UserRepository;
import pl.htl.common.DomainException;
import pl.htl.offer.Room;

/**
 * Publikuje zdarzenia rezerwacji dla modułu powiadomień. Wiadomość wychodzi dopiero
 * po zatwierdzeniu transakcji (US08, US11).
 */
@Component
public class ReservationNotices {

    private final UserRepository users;
    private final CancellationPolicy policy;
    private final ApplicationEventPublisher events;

    /**
     * Tworzy komponent.
     *
     * @param users repozytorium kont
     * @param policy regulamin anulowania
     * @param events publikacja zdarzeń
     */
    public ReservationNotices(UserRepository users, CancellationPolicy policy, ApplicationEventPublisher events) {
        this.users = users;
        this.policy = policy;
        this.events = events;
    }

    /**
     * Publikuje zdarzenie dla rezerwacji.
     *
     * @param r rezerwacja
     * @param type rodzaj wiadomości
     */
    public void publish(Reservation r, ReservationNotice.Type type) {
        String email = users.findById(r.getClientId()).map(UserAccount::getEmail)
                .orElseThrow(() -> DomainException.notFound("Nie znaleziono klienta"));
        Room room = r.getRoom();
        events.publishEvent(new ReservationNotice(type, email, r.getNumber(), room.getNumber(), room.getCategory(),
                r.getCheckIn(), r.getCheckOut(), r.getTotalPrice(), policy.deadline(r.getCheckIn())));
    }
}
