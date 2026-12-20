package pl.htl.offer;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.htl.reservations.ReservationStatus;

/**
 * Dostęp do pokoi.
 */
public interface RoomRepository extends JpaRepository<Room, Long> {

    /**
     * Czy istnieje pokój o danym numerze.
     *
     * @param number numer pokoju
     * @return true, gdy istnieje
     */
    boolean existsByNumber(String number);

    /**
     * Pobiera pokój z blokadą zapisu wiersza. Dwie równoległe rezerwacje tego samego pokoju
     * wykonują się kolejno, więc druga widzi zapis pierwszej (US07, TC-05).
     *
     * @param id identyfikator pokoju
     * @return pokój
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    /**
     * Wolne pokoje dla terminu i liczby gości (US05).
     *
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @param guests liczba gości
     * @param blocking statusy rezerwacji, które zajmują termin
     * @return pokoje posortowane po cenie i numerze
     */
    @Query("""
            select r from Room r
            where r.active = true
              and r.state <> pl.htl.offer.RoomState.WYLACZONY_Z_UZYTKU
              and r.maxGuests >= :guests
              and not exists (
                  select 1 from Reservation res
                  where res.room = r
                    and res.status in :blocking
                    and res.checkIn < :checkOut
                    and res.checkOut > :checkIn)
            order by r.pricePerNight, r.number
            """)
    List<Room> findAvailable(@Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
            @Param("guests") int guests, @Param("blocking") Collection<ReservationStatus> blocking);
}
