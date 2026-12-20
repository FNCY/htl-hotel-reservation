package pl.htl.reservations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import pl.htl.common.DomainException;
import pl.htl.offer.Room;

/**
 * Rezerwacja pokoju z danymi głównego gościa.
 */
@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;

    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;

    @Column(nullable = false)
    private int guests;

    @Column(name = "guest_first_name", nullable = false)
    private String guestFirstName;

    @Column(name = "guest_last_name", nullable = false)
    private String guestLastName;

    @Column(name = "guest_phone", nullable = false)
    private String guestPhone;

    @Column(name = "total_price", nullable = false)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "checked_in_by")
    private Long checkedInBy;

    @Column(name = "checked_out_at")
    private Instant checkedOutAt;

    protected Reservation() {
    }

    /**
     * Tworzy potwierdzoną rezerwację (US07, kryterium 2).
     *
     * @param number numer HTL-RRRR-XXXXX
     * @param room pokój
     * @param clientId identyfikator klienta
     * @param stay termin i dane gościa
     * @param createdAt czas utworzenia
     */
    public Reservation(String number, Room room, Long clientId, Stay stay, Instant createdAt) {
        this.number = number;
        this.room = room;
        this.clientId = clientId;
        this.checkIn = stay.range().checkIn();
        this.checkOut = stay.range().checkOut();
        this.guests = stay.guests();
        this.guestFirstName = stay.guest().firstName();
        this.guestLastName = stay.guest().lastName();
        this.guestPhone = stay.guest().phone();
        this.totalPrice = Pricing.total(room.getPricePerNight(), stay.range());
        this.status = ReservationStatus.POTWIERDZONA;
        this.createdAt = createdAt;
    }

    /**
     * Termin pobytu.
     *
     * @return termin
     */
    public DateRange range() {
        return new DateRange(checkIn, checkOut);
    }

    /**
     * Anuluje rezerwację.
     */
    public void cancel() {
        requireStatus(ReservationStatus.POTWIERDZONA, "Anulować można tylko potwierdzoną rezerwację");
        status = ReservationStatus.ANULOWANA;
    }

    /**
     * Rejestruje zameldowanie (US09, kryterium 1).
     *
     * @param at czas zameldowania
     * @param staffId identyfikator recepcjonisty
     */
    public void markCheckedIn(Instant at, Long staffId) {
        requireStatus(ReservationStatus.POTWIERDZONA, "Zameldować można tylko potwierdzoną rezerwację");
        status = ReservationStatus.ZAMELDOWANA;
        checkedInAt = at;
        checkedInBy = staffId;
    }

    /**
     * Rejestruje wymeldowanie i płatność w recepcji (US09, kryterium 3).
     *
     * @param at czas wymeldowania
     * @param method forma płatności
     */
    public void markCheckedOut(Instant at, PaymentMethod method) {
        requireStatus(ReservationStatus.ZAMELDOWANA, "Wymeldować można tylko zameldowanego gościa");
        status = ReservationStatus.ZAKONCZONA;
        paymentMethod = method;
        checkedOutAt = at;
    }

    /**
     * Zmienia pokój lub termin i przelicza kwotę (US12, kryterium 2).
     *
     * @param newRoom pokój
     * @param newRange termin
     */
    public void reschedule(Room newRoom, DateRange newRange) {
        requireStatus(ReservationStatus.POTWIERDZONA, "Zmienić można tylko potwierdzoną rezerwację");
        room = newRoom;
        checkIn = newRange.checkIn();
        checkOut = newRange.checkOut();
        totalPrice = Pricing.total(newRoom.getPricePerNight(), newRange);
    }

    private void requireStatus(ReservationStatus expected, String message) {
        if (status != expected) {
            throw DomainException.rule(message);
        }
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public Room getRoom() {
        return room;
    }

    public Long getClientId() {
        return clientId;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public int getGuests() {
        return guests;
    }

    public String getGuestFirstName() {
        return guestFirstName;
    }

    public String getGuestLastName() {
        return guestLastName;
    }

    public String getGuestPhone() {
        return guestPhone;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public Instant getCheckedInAt() {
        return checkedInAt;
    }

    public Long getCheckedInBy() {
        return checkedInBy;
    }

    public Instant getCheckedOutAt() {
        return checkedOutAt;
    }

    /**
     * Dane głównego gościa.
     *
     * @param firstName imię
     * @param lastName nazwisko
     * @param phone dziewięciocyfrowy numer telefonu
     */
    public record Guest(String firstName, String lastName, String phone) {
    }

    /**
     * Termin, liczba gości i gość główny.
     *
     * @param range termin
     * @param guests liczba gości
     * @param guest gość główny
     */
    public record Stay(DateRange range, int guests, Guest guest) {
    }
}
