package pl.htl.reception;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.htl.offer.RoomDtos.RoomAdminView;
import pl.htl.offer.RoomService;
import pl.htl.reception.ReceptionDtos.ChangeView;
import pl.htl.reception.ReceptionDtos.CheckOutRequest;
import pl.htl.reception.ReceptionDtos.ModifyReservationRequest;
import pl.htl.reception.ReceptionDtos.RoomStateRequest;
import pl.htl.reservations.ReservationDtos.ReservationView;
import pl.htl.security.CurrentUser;

/**
 * Endpointy panelu recepcji (role RECEPCJONISTA i ADMINISTRATOR).
 */
@RestController
@RequestMapping("/api/reception")
public class ReceptionController {

    private final ReceptionService reception;
    private final RoomService rooms;

    /**
     * Tworzy kontroler.
     *
     * @param reception serwis recepcji
     * @param rooms serwis pokoi
     */
    public ReceptionController(ReceptionService reception, RoomService rooms) {
        this.reception = reception;
        this.rooms = rooms;
    }

    /**
     * Rezerwacje obejmujące dzień.
     *
     * @param day dzień
     * @return rezerwacje
     */
    @GetMapping("/reservations")
    public List<ReservationView> day(@RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate day) {
        return reception.day(day);
    }

    /**
     * Zameldowanie (US09).
     *
     * @param id identyfikator rezerwacji
     * @return rezerwacja
     */
    @PostMapping("/reservations/{id}/check-in")
    public ReservationView checkIn(@PathVariable Long id) {
        return reception.checkIn(id, CurrentUser.id());
    }

    /**
     * Wymeldowanie (US09).
     *
     * @param id identyfikator rezerwacji
     * @param request forma płatności
     * @return rezerwacja
     */
    @PostMapping("/reservations/{id}/check-out")
    public ReservationView checkOut(@PathVariable Long id, @Valid @RequestBody CheckOutRequest request) {
        return reception.checkOut(id, request.paymentMethod());
    }

    /**
     * Zmiana terminu lub pokoju (US12).
     *
     * @param id identyfikator rezerwacji
     * @param request nowy pokój i termin
     * @return rezerwacja
     */
    @PutMapping("/reservations/{id}")
    public ReservationView modify(@PathVariable Long id, @Valid @RequestBody ModifyReservationRequest request) {
        return reception.modify(id, CurrentUser.id(), request);
    }

    /**
     * Historia zmian rezerwacji (US12).
     *
     * @param id identyfikator rezerwacji
     * @return wpisy historii
     */
    @GetMapping("/reservations/{id}/history")
    public List<ChangeView> history(@PathVariable Long id) {
        return reception.history(id);
    }

    /**
     * Grafik pokoi ze stanami.
     *
     * @return pokoje
     */
    @GetMapping("/rooms")
    public List<RoomAdminView> rooms() {
        return rooms.all().stream().map(RoomAdminView::of).toList();
    }

    /**
     * Zmiana stanu pokoju (US10).
     *
     * @param id identyfikator pokoju
     * @param request nowy stan
     * @return pokój
     */
    @PutMapping("/rooms/{id}/state")
    public RoomAdminView changeState(@PathVariable Long id, @Valid @RequestBody RoomStateRequest request) {
        return RoomAdminView.of(reception.changeRoomState(id, request.state()));
    }
}
