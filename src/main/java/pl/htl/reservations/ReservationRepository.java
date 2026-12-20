package pl.htl.reservations;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Dostęp do rezerwacji.
 */
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * Czy pokój ma rezerwację w jednym ze statusów.
     *
     * @param roomId identyfikator pokoju
     * @param statuses statusy
     * @return true, gdy istnieje
     */
    boolean existsByRoomIdAndStatusIn(Long roomId, Collection<ReservationStatus> statuses);

    /**
     * Czy pokój ma inną rezerwację zajmującą choć jedną noc terminu.
     *
     * @param roomId identyfikator pokoju
     * @param checkIn data przyjazdu
     * @param checkOut data wyjazdu
     * @param excludeId rezerwacja pomijana przy sprawdzaniu (0 dla nowej)
     * @param blocking statusy zajmujące termin
     * @return true, gdy termin koliduje
     */
    @Query("""
            select count(r) > 0 from Reservation r
            where r.room.id = :roomId
              and r.id <> :excludeId
              and r.status in :blocking
              and r.checkIn < :checkOut
              and r.checkOut > :checkIn
            """)
    boolean existsOverlap(@Param("roomId") Long roomId, @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut, @Param("excludeId") Long excludeId,
            @Param("blocking") Collection<ReservationStatus> blocking);

    /**
     * Rezerwacje klienta, najnowszy przyjazd pierwszy.
     *
     * @param clientId identyfikator klienta
     * @return rezerwacje
     */
    List<Reservation> findByClientIdOrderByCheckInDesc(Long clientId);

    /**
     * Rezerwacja należąca do klienta.
     *
     * @param id identyfikator rezerwacji
     * @param clientId identyfikator klienta
     * @return rezerwacja
     */
    Optional<Reservation> findByIdAndClientId(Long id, Long clientId);

    /**
     * Nieanulowane rezerwacje obejmujące dzień: przyjazdy, pobyty w toku i wyjazdy (panel recepcji).
     *
     * @param day dzień
     * @return rezerwacje
     */
    @Query("""
            select r from Reservation r
            where r.status <> pl.htl.reservations.ReservationStatus.ANULOWANA
              and r.checkIn <= :day and r.checkOut >= :day
            order by r.checkIn, r.number
            """)
    List<Reservation> findCovering(@Param("day") LocalDate day);

    /**
     * Kolejna wartość sekwencji numerów rezerwacji.
     *
     * @return wartość sekwencji
     */
    @Query(value = "select nextval('reservation_number_seq')", nativeQuery = true)
    long nextNumber();
}
