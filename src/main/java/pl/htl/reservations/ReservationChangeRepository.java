package pl.htl.reservations;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Dostęp do historii zmian rezerwacji.
 */
public interface ReservationChangeRepository extends JpaRepository<ReservationChange, Long> {

    /**
     * Historia zmian rezerwacji w kolejności zapisu.
     *
     * @param reservationId identyfikator rezerwacji
     * @return wpisy historii
     */
    List<ReservationChange> findByReservationIdOrderByChangedAtAsc(Long reservationId);
}
