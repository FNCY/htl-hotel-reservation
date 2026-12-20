package pl.htl.reservations;

import java.time.Clock;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.htl.accounts.UserAccount;
import pl.htl.accounts.UserRepository;
import pl.htl.common.DomainException;
import pl.htl.offer.Room;
import pl.htl.offer.RoomRepository;
import pl.htl.reservations.ReservationDtos.CreateReservationRequest;
import pl.htl.reservations.ReservationDtos.ReservationView;

/**
 * Rezerwacje klienta: złożenie (US07), lista i samodzielne anulowanie (US11).
 */
@Service
public class ReservationService {

    private static final long NEW_RESERVATION = 0L;

    private final ReservationRepository reservations;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final ReservationNumbers numbers;
    private final StayDates stayDates;
    private final CancellationPolicy policy;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /**
     * Tworzy serwis.
     *
     * @param reservations repozytorium rezerwacji
     * @param rooms repozytorium pokoi
     * @param users repozytorium kont
     * @param numbers generator numerów
     * @param stayDates walidacja terminów
     * @param policy regulamin anulowania
     * @param events publikacja zdarzeń
     * @param clock zegar
     */
    public ReservationService(ReservationRepository reservations, RoomRepository rooms, UserRepository users,
            ReservationNumbers numbers, StayDates stayDates, CancellationPolicy policy,
            ApplicationEventPublisher events, Clock clock) {
        this.reservations = reservations;
        this.rooms = rooms;
        this.users = users;
        this.numbers = numbers;
        this.stayDates = stayDates;
        this.policy = policy;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Składa rezerwację. Blokada wiersza pokoju szereguje równoległe żądania, więc ten sam termin
     * nie zostanie sprzedany dwa razy (US07, kryterium 1; TC-05).
     *
     * @param clientId identyfikator klienta
     * @param request formularz rezerwacji
     * @return zapisana rezerwacja
     */
    @Transactional
    public ReservationView create(Long clientId, CreateReservationRequest request) {
        DateRange range = stayDates.validateNew(request.checkIn(), request.checkOut());
        Room room = rooms.findByIdForUpdate(request.roomId()).filter(Room::isBookable)
                .orElseThrow(() -> DomainException.notFound("Nie znaleziono pokoju"));
        if (request.guests() > room.getMaxGuests()) {
            throw DomainException.badRequest("Liczba gości przekracza pojemność pokoju");
        }
        ensureFree(room.getId(), range, NEW_RESERVATION);
        Reservation reservation = new Reservation(numbers.next(), room, clientId, request.toStay(range),
                clock.instant());
        reservations.save(reservation);
        events.publishEvent(notice(reservation, ReservationNotice.Type.POTWIERDZENIE));
        return view(reservation);
    }

    /**
     * Rezerwacje zalogowanego klienta.
     *
     * @param clientId identyfikator klienta
     * @return rezerwacje
     */
    @Transactional(readOnly = true)
    public List<ReservationView> listForClient(Long clientId) {
        return reservations.findByClientIdOrderByCheckInDesc(clientId).stream().map(this::view).toList();
    }

    /**
     * Rezerwacja klienta. Cudza rezerwacja daje 404, aby nie ujawniać jej istnienia.
     *
     * @param clientId identyfikator klienta
     * @param id identyfikator rezerwacji
     * @return rezerwacja
     */
    @Transactional(readOnly = true)
    public ReservationView getForClient(Long clientId, Long id) {
        return view(ownReservation(clientId, id));
    }

    /**
     * Samodzielne anulowanie przez klienta (US11).
     *
     * @param clientId identyfikator klienta
     * @param id identyfikator rezerwacji
     * @return rezerwacja po anulowaniu
     */
    @Transactional
    public ReservationView cancel(Long clientId, Long id) {
        Reservation reservation = ownReservation(clientId, id);
        if (!policy.allowsSelfCancellation(reservation.getCheckIn(), clock.instant())) {
            throw DomainException.rule(
                    "Na mniej niż 48 godzin przed przyjazdem anulowanie jest możliwe tylko przez recepcję");
        }
        reservation.cancel();
        events.publishEvent(notice(reservation, ReservationNotice.Type.ANULOWANIE));
        return view(reservation);
    }

    /**
     * Sprawdza, czy pokój jest wolny w terminie.
     *
     * @param roomId identyfikator pokoju
     * @param range termin
     * @param excludeId rezerwacja pomijana (0 dla nowej)
     * @throws DomainException 409, gdy termin jest zajęty
     */
    public void ensureFree(Long roomId, DateRange range, Long excludeId) {
        if (reservations.existsOverlap(roomId, range.checkIn(), range.checkOut(), excludeId,
                ReservationStatus.BLOCKING)) {
            throw DomainException.conflict("Wybrany termin jest już zajęty");
        }
    }

    /**
     * Mapuje rezerwację na odpowiedź API. Wymaga otwartej transakcji (leniwy pokój).
     *
     * @param r rezerwacja
     * @return odpowiedź
     */
    public ReservationView view(Reservation r) {
        Room room = r.getRoom();
        boolean cancellable = r.getStatus() == ReservationStatus.POTWIERDZONA
                && policy.allowsSelfCancellation(r.getCheckIn(), clock.instant());
        return new ReservationView(r.getId(), r.getNumber(), room.getId(), room.getNumber(), room.getCategory(),
                r.getCheckIn(), r.getCheckOut(), r.getGuests(), r.getGuestFirstName() + " " + r.getGuestLastName(),
                r.getTotalPrice(), r.getStatus(), policy.deadline(r.getCheckIn()), cancellable);
    }

    private Reservation ownReservation(Long clientId, Long id) {
        return reservations.findByIdAndClientId(id, clientId)
                .orElseThrow(() -> DomainException.notFound("Nie znaleziono rezerwacji"));
    }

    private ReservationNotice notice(Reservation r, ReservationNotice.Type type) {
        String email = users.findById(r.getClientId()).map(UserAccount::getEmail)
                .orElseThrow(() -> DomainException.notFound("Nie znaleziono klienta"));
        Room room = r.getRoom();
        return new ReservationNotice(type, email, r.getNumber(), room.getNumber(), room.getCategory(),
                r.getCheckIn(), r.getCheckOut(), r.getTotalPrice(), policy.deadline(r.getCheckIn()));
    }
}
