package pl.htl.reception;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.htl.common.DomainException;
import pl.htl.offer.Room;
import pl.htl.offer.RoomRepository;
import pl.htl.offer.RoomState;
import pl.htl.reception.ReceptionDtos.ChangeView;
import pl.htl.reception.ReceptionDtos.ModifyReservationRequest;
import pl.htl.reservations.DateRange;
import pl.htl.reservations.PaymentMethod;
import pl.htl.reservations.Reservation;
import pl.htl.reservations.ReservationChange;
import pl.htl.reservations.ReservationChangeRepository;
import pl.htl.reservations.ReservationDtos.ReservationView;
import pl.htl.reservations.ReservationRepository;
import pl.htl.reservations.ReservationService;
import pl.htl.reservations.StayDates;

/**
 * Obsługa recepcji: meldunek (US09), stan pokoi (US10), zmiana rezerwacji (US12).
 */
@Service
public class ReceptionService {

    private final ReservationRepository reservations;
    private final ReservationChangeRepository changes;
    private final RoomRepository rooms;
    private final ReservationService reservationService;
    private final StayDates stayDates;
    private final Clock clock;

    /**
     * Tworzy serwis.
     *
     * @param reservations repozytorium rezerwacji
     * @param changes historia zmian
     * @param rooms repozytorium pokoi
     * @param reservationService serwis rezerwacji
     * @param stayDates walidacja terminów
     * @param clock zegar
     */
    public ReceptionService(ReservationRepository reservations, ReservationChangeRepository changes,
            RoomRepository rooms, ReservationService reservationService, StayDates stayDates, Clock clock) {
        this.reservations = reservations;
        this.changes = changes;
        this.rooms = rooms;
        this.reservationService = reservationService;
        this.stayDates = stayDates;
        this.clock = clock;
    }

    /**
     * Rezerwacje obejmujące dzień: przyjazdy, pobyty w toku i wyjazdy.
     *
     * @param day dzień
     * @return rezerwacje
     */
    @Transactional(readOnly = true)
    public List<ReservationView> day(LocalDate day) {
        return reservations.findCovering(day).stream().map(reservationService::view).toList();
    }

    /**
     * Zameldowanie gościa (US09). Blokuje meldunek przed dniem przyjazdu i do pokoju nieprzygotowanego (TC-07).
     *
     * @param reservationId identyfikator rezerwacji
     * @param staffId identyfikator recepcjonisty
     * @return rezerwacja po zmianie
     */
    @Transactional
    public ReservationView checkIn(Long reservationId, Long staffId) {
        Reservation reservation = find(reservationId);
        LocalDate today = stayDates.today();
        if (today.isBefore(reservation.getCheckIn())) {
            throw DomainException.rule("Zameldowanie przed dniem rozpoczęcia rezerwacji jest niemożliwe");
        }
        if (!today.isBefore(reservation.getCheckOut())) {
            throw DomainException.rule("Termin rezerwacji minął");
        }
        Room room = lockRoom(reservation.getRoom().getId());
        if (room.getState() != RoomState.CZYSTY) {
            throw DomainException.rule("Pokój nie jest gotowy: " + room.getState());
        }
        reservation.markCheckedIn(clock.instant(), staffId);
        room.changeState(RoomState.ZAJETY);
        return reservationService.view(reservation);
    }

    /**
     * Wymeldowanie gościa z rejestracją płatności (US09).
     *
     * @param reservationId identyfikator rezerwacji
     * @param method forma płatności
     * @return rezerwacja po zmianie
     */
    @Transactional
    public ReservationView checkOut(Long reservationId, PaymentMethod method) {
        Reservation reservation = find(reservationId);
        reservation.markCheckedOut(clock.instant(), method);
        lockRoom(reservation.getRoom().getId()).changeState(RoomState.WYMAGAJACY_SPRZATANIA);
        return reservationService.view(reservation);
    }

    /**
     * Zmiana stanu pokoju przez recepcję (US10). Stan Zajęty ustawia wyłącznie zameldowanie.
     *
     * @param roomId identyfikator pokoju
     * @param state nowy stan
     * @return pokój po zmianie
     */
    @Transactional
    public Room changeRoomState(Long roomId, RoomState state) {
        if (state == RoomState.ZAJETY) {
            throw DomainException.badRequest("Stan Zajęty ustawia zameldowanie gościa");
        }
        Room room = lockRoom(roomId);
        if (room.getState() == RoomState.ZAJETY) {
            throw DomainException.rule("W pokoju jest zameldowany gość");
        }
        room.changeState(state);
        return room;
    }

    /**
     * Zmiana terminu lub pokoju (US12): tylko wolny pokój o tym samym lub wyższym standardzie,
     * nowa kwota z bieżącej stawki, wpis w historii z identyfikatorem pracownika.
     *
     * @param reservationId identyfikator rezerwacji
     * @param staffId identyfikator pracownika
     * @param request nowy pokój i termin
     * @return rezerwacja po zmianie
     */
    @Transactional
    public ReservationView modify(Long reservationId, Long staffId, ModifyReservationRequest request) {
        Reservation reservation = find(reservationId);
        DateRange range = stayDates.validateNew(request.checkIn(), request.checkOut());
        Room target = lockRoom(request.roomId());
        validateTarget(reservation, target);
        reservationService.ensureFree(target.getId(), range, reservation.getId());
        String before = describe(reservation.getRoom(), reservation.range());
        reservation.reschedule(target, range);
        String description = "Zmiana: " + before + " -> " + describe(target, range);
        changes.save(new ReservationChange(reservation.getId(), staffId, clock.instant(), description));
        return reservationService.view(reservation);
    }

    /**
     * Historia zmian rezerwacji.
     *
     * @param reservationId identyfikator rezerwacji
     * @return wpisy historii
     */
    @Transactional(readOnly = true)
    public List<ChangeView> history(Long reservationId) {
        find(reservationId);
        return changes.findByReservationIdOrderByChangedAtAsc(reservationId).stream()
                .map(c -> new ChangeView(c.getChangedBy(), c.getChangedAt(), c.getDescription()))
                .toList();
    }

    private void validateTarget(Reservation reservation, Room target) {
        if (!target.isBookable()) {
            throw DomainException.rule("Pokój docelowy jest niedostępny");
        }
        if (!target.getCategory().isAtLeast(reservation.getRoom().getCategory())) {
            throw DomainException.rule("Pokój docelowy ma niższy standard");
        }
        if (reservation.getGuests() > target.getMaxGuests()) {
            throw DomainException.rule("Pokój docelowy ma za małą pojemność");
        }
    }

    private static String describe(Room room, DateRange range) {
        return "pokój " + room.getNumber() + ", " + range;
    }

    private Reservation find(Long id) {
        return reservations.findById(id).orElseThrow(() -> DomainException.notFound("Nie znaleziono rezerwacji"));
    }

    private Room lockRoom(Long id) {
        return rooms.findByIdForUpdate(id).orElseThrow(() -> DomainException.notFound("Nie znaleziono pokoju"));
    }
}
