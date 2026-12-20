package pl.htl.offer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.htl.common.DomainException;
import pl.htl.offer.RoomDtos.RoomCard;
import pl.htl.offer.RoomDtos.RoomRequest;
import pl.htl.offer.RoomDtos.RoomSummary;
import pl.htl.reservations.DateRange;
import pl.htl.reservations.Pricing;
import pl.htl.reservations.ReservationRepository;
import pl.htl.reservations.ReservationStatus;
import pl.htl.reservations.StayDates;

/**
 * Baza pokoi (US03), wyszukiwarka (US05) i karta pokoju (US06).
 */
@Service
public class RoomService {

    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final StayDates stayDates;

    /**
     * Tworzy serwis.
     *
     * @param rooms repozytorium pokoi
     * @param reservations repozytorium rezerwacji
     * @param stayDates walidacja terminów
     */
    public RoomService(RoomRepository rooms, ReservationRepository reservations, StayDates stayDates) {
        this.rooms = rooms;
        this.reservations = reservations;
        this.stayDates = stayDates;
    }

    /**
     * Dodaje pokój.
     *
     * @param request dane pokoju
     * @return zapisany pokój
     */
    @Transactional
    public Room create(RoomRequest request) {
        if (rooms.existsByNumber(request.number())) {
            throw DomainException.conflict("Pokój o tym numerze już istnieje");
        }
        Room room = new Room(request.number(), request.category(), request.maxGuests(), request.pricePerNight());
        room.updateOffer(request.category(), request.maxGuests(), request.pricePerNight(), request.areaM2(),
                request.amenitiesOrEmpty(), request.photosOrEmpty());
        return rooms.save(room);
    }

    /**
     * Edytuje dane oferty pokoju. Numer pokoju się nie zmienia.
     *
     * @param id identyfikator
     * @param request dane pokoju
     * @return pokój po zmianie
     */
    @Transactional
    public Room update(Long id, RoomRequest request) {
        Room room = get(id);
        if (!room.getNumber().equals(request.number())) {
            throw DomainException.badRequest("Numeru pokoju nie można zmienić");
        }
        room.updateOffer(request.category(), request.maxGuests(), request.pricePerNight(), request.areaM2(),
                request.amenitiesOrEmpty(), request.photosOrEmpty());
        return room;
    }

    /**
     * Wycofuje pokój z oferty. Blokuje operację, gdy pokój ma aktywne lub przyszłe rezerwacje (US03, kryterium 3).
     *
     * @param id identyfikator
     */
    @Transactional
    public void remove(Long id) {
        Room room = get(id);
        if (reservations.existsByRoomIdAndStatusIn(id, ReservationStatus.BLOCKING)) {
            throw DomainException.conflict("Pokój ma aktywne lub przyszłe rezerwacje");
        }
        room.deactivate();
    }

    /**
     * Wolne pokoje w terminie (US05).
     *
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @param guests liczba gości
     * @return wyniki z kosztem pobytu
     */
    @Transactional(readOnly = true)
    public List<RoomSummary> search(LocalDate checkIn, LocalDate checkOut, int guests) {
        DateRange range = stayDates.validateNew(checkIn, checkOut);
        if (guests < 1) {
            throw DomainException.badRequest("Liczba gości musi być większa od zera");
        }
        return rooms.findAvailable(checkIn, checkOut, guests, ReservationStatus.BLOCKING).stream()
                .map(r -> new RoomSummary(r.getId(), r.getNumber(), r.getCategory(), r.getMaxGuests(),
                        r.getPricePerNight(), Pricing.total(r.getPricePerNight(), range)))
                .toList();
    }

    /**
     * Karta pokoju z kosztem pobytu, gdy podano termin (US06).
     *
     * @param id identyfikator
     * @param checkIn data przyjazdu albo null
     * @param checkOut data wyjazdu albo null
     * @return karta pokoju
     */
    @Transactional(readOnly = true)
    public RoomCard card(Long id, LocalDate checkIn, LocalDate checkOut) {
        Room room = rooms.findById(id).filter(Room::isActive)
                .orElseThrow(() -> DomainException.notFound("Nie znaleziono pokoju"));
        Long nights = null;
        BigDecimal total = null;
        if (checkIn != null && checkOut != null) {
            DateRange range = DateRange.of(checkIn, checkOut);
            nights = range.nights();
            total = Pricing.total(room.getPricePerNight(), range);
        }
        return new RoomCard(room.getId(), room.getNumber(), room.getCategory(), room.getMaxGuests(),
                room.getAreaM2(), room.getAmenities(), room.getPhotoUrls(), room.getPricePerNight(), nights, total);
    }

    /**
     * Wszystkie pokoje do panelu administratora i recepcji.
     *
     * @return pokoje
     */
    @Transactional(readOnly = true)
    public List<Room> all() {
        return rooms.findAll();
    }

    private Room get(Long id) {
        return rooms.findById(id).orElseThrow(() -> DomainException.notFound("Nie znaleziono pokoju"));
    }
}
