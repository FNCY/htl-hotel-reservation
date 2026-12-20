package pl.htl.reservations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Wpis historii zmian rezerwacji z identyfikatorem pracownika (US12, kryterium 2).
 */
@Entity
@Table(name = "reservation_changes")
public class ReservationChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_id", nullable = false)
    private Long reservationId;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(nullable = false)
    private String description;

    protected ReservationChange() {
    }

    /**
     * Tworzy wpis.
     *
     * @param reservationId identyfikator rezerwacji
     * @param changedBy identyfikator pracownika
     * @param changedAt czas zmiany
     * @param description opis zmiany
     */
    public ReservationChange(Long reservationId, Long changedBy, Instant changedAt, String description) {
        this.reservationId = reservationId;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public Long getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getDescription() {
        return description;
    }
}
