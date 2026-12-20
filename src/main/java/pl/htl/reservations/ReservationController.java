package pl.htl.reservations;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.htl.reservations.ReservationDtos.CreateReservationRequest;
import pl.htl.reservations.ReservationDtos.ReservationView;
import pl.htl.security.CurrentUser;

/**
 * Endpointy rezerwacji zalogowanego klienta.
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    /**
     * Tworzy kontroler.
     *
     * @param service serwis rezerwacji
     */
    public ReservationController(ReservationService service) {
        this.service = service;
    }

    /**
     * Złożenie rezerwacji (US07).
     *
     * @param request formularz
     * @return rezerwacja
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationView create(@Valid @RequestBody CreateReservationRequest request) {
        return service.create(CurrentUser.id(), request);
    }

    /**
     * Lista rezerwacji klienta.
     *
     * @return rezerwacje
     */
    @GetMapping
    public List<ReservationView> list() {
        return service.listForClient(CurrentUser.id());
    }

    /**
     * Szczegóły rezerwacji klienta.
     *
     * @param id identyfikator
     * @return rezerwacja
     */
    @GetMapping("/{id}")
    public ReservationView get(@PathVariable Long id) {
        return service.getForClient(CurrentUser.id(), id);
    }

    /**
     * Samodzielne anulowanie (US11).
     *
     * @param id identyfikator
     * @return rezerwacja po anulowaniu
     */
    @PostMapping("/{id}/cancel")
    public ReservationView cancel(@PathVariable Long id) {
        return service.cancel(CurrentUser.id(), id);
    }
}
