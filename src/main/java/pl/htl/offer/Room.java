package pl.htl.offer;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;

/**
 * Pokój hotelowy z ceną bazową za dobę (US03).
 */
@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoomCategory category;

    @Column(name = "max_guests", nullable = false)
    private int maxGuests;

    @Column(name = "price_per_night", nullable = false)
    private BigDecimal pricePerNight;

    @Column(name = "area_m2")
    private Integer areaM2;

    @Convert(converter = StringListConverter.class)
    private List<String> amenities;

    @Convert(converter = StringListConverter.class)
    @Column(name = "photo_urls")
    private List<String> photoUrls;

    @Column(nullable = false)
    private boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoomState state = RoomState.CZYSTY;

    protected Room() {
    }

    /**
     * Tworzy pokój.
     *
     * @param number unikalny numer
     * @param category kategoria
     * @param maxGuests maksymalna liczba gości (1–6)
     * @param pricePerNight cena za dobę
     */
    public Room(String number, RoomCategory category, int maxGuests, BigDecimal pricePerNight) {
        this.number = number;
        this.category = category;
        this.maxGuests = maxGuests;
        this.pricePerNight = pricePerNight;
    }

    /**
     * Czy pokój można zaproponować w wyszukiwarce i zarezerwować.
     *
     * @return true, gdy pokój jest aktywny i nie jest wyłączony z użytku
     */
    public boolean isBookable() {
        return active && state != RoomState.WYLACZONY_Z_UZYTKU;
    }

    /**
     * Aktualizuje dane oferty.
     *
     * @param newCategory kategoria
     * @param newMaxGuests maksymalna liczba gości
     * @param newPrice cena za dobę
     * @param newArea metraż
     * @param newAmenities udogodnienia
     * @param newPhotos adresy zdjęć
     */
    public void updateOffer(RoomCategory newCategory, int newMaxGuests, BigDecimal newPrice, Integer newArea,
            List<String> newAmenities, List<String> newPhotos) {
        this.category = newCategory;
        this.maxGuests = newMaxGuests;
        this.pricePerNight = newPrice;
        this.areaM2 = newArea;
        this.amenities = List.copyOf(newAmenities);
        this.photoUrls = List.copyOf(newPhotos);
    }

    /**
     * Wycofuje pokój z oferty bez usuwania historii rezerwacji.
     */
    public void deactivate() {
        this.active = false;
    }

    /**
     * Ustawia stan pokoju.
     *
     * @param newState nowy stan
     */
    public void changeState(RoomState newState) {
        this.state = newState;
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public RoomCategory getCategory() {
        return category;
    }

    public int getMaxGuests() {
        return maxGuests;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public Integer getAreaM2() {
        return areaM2;
    }

    public List<String> getAmenities() {
        return amenities == null ? List.of() : List.copyOf(amenities);
    }

    public List<String> getPhotoUrls() {
        return photoUrls == null ? List.of() : List.copyOf(photoUrls);
    }

    public boolean isActive() {
        return active;
    }

    public RoomState getState() {
        return state;
    }
}
