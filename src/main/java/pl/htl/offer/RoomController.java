package pl.htl.offer;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.htl.offer.RoomDtos.RoomAdminView;
import pl.htl.offer.RoomDtos.RoomCard;
import pl.htl.offer.RoomDtos.RoomRequest;
import pl.htl.offer.RoomDtos.RoomSummary;

/**
 * Endpointy oferty: publiczna wyszukiwarka i karta pokoju, panel administratora.
 */
@RestController
public class RoomController {

    private final RoomService service;

    /**
     * Tworzy kontroler.
     *
     * @param service serwis pokoi
     */
    public RoomController(RoomService service) {
        this.service = service;
    }

    /**
     * Wyszukiwarka wolnych pokoi (US05).
     *
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @param guests liczba gości
     * @return wolne pokoje
     */
    @GetMapping("/api/rooms")
    public List<RoomSummary> search(
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate checkOut,
            @RequestParam int guests) {
        return service.search(checkIn, checkOut, guests);
    }

    /**
     * Karta pokoju (US06).
     *
     * @param id identyfikator
     * @param checkIn data przyjazdu (opcjonalnie)
     * @param checkOut data wyjazdu (opcjonalnie)
     * @return karta pokoju
     */
    @GetMapping("/api/rooms/{id}")
    public RoomCard card(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate checkIn,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate checkOut) {
        return service.card(id, checkIn, checkOut);
    }

    /**
     * Lista pokoi w panelu administratora.
     *
     * @return pokoje
     */
    @GetMapping("/api/admin/rooms")
    public List<RoomAdminView> list() {
        return service.all().stream().map(RoomAdminView::of).toList();
    }

    /**
     * Dodanie pokoju (US03).
     *
     * @param request dane pokoju
     * @return pokój
     */
    @PostMapping("/api/admin/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomAdminView create(@Valid @RequestBody RoomRequest request) {
        return RoomAdminView.of(service.create(request));
    }

    /**
     * Edycja pokoju (US03).
     *
     * @param id identyfikator
     * @param request dane pokoju
     * @return pokój
     */
    @PutMapping("/api/admin/rooms/{id}")
    public RoomAdminView update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return RoomAdminView.of(service.update(id, request));
    }

    /**
     * Wycofanie pokoju z oferty (US03).
     *
     * @param id identyfikator
     */
    @DeleteMapping("/api/admin/rooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        service.remove(id);
    }
}
