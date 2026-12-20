package pl.htl.offer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Obiekty żądań i odpowiedzi modułu oferty.
 */
public final class RoomDtos {

    private RoomDtos() {
    }

    /**
     * Dane pokoju z formularza administratora (US03).
     *
     * @param number unikalny numer pokoju
     * @param category kategoria
     * @param maxGuests maksymalna liczba gości 1–6
     * @param pricePerNight cena za dobę większa niż 0,00 PLN
     * @param areaM2 metraż
     * @param amenities udogodnienia
     * @param photoUrls adresy zdjęć
     */
    public record RoomRequest(
            @NotBlank @Size(max = 10) String number,
            @NotNull RoomCategory category,
            @Min(1) @Max(6) int maxGuests,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 8, fraction = 2)
            BigDecimal pricePerNight,
            @Positive Integer areaM2,
            List<@NotBlank String> amenities,
            List<@NotBlank String> photoUrls) {

        /**
         * Zastępuje brakujące listy pustymi i kopiuje je, aby rekord był niezmienny.
         */
        public RoomRequest {
            amenities = amenities == null ? List.of() : List.copyOf(amenities);
            photoUrls = photoUrls == null ? List.of() : List.copyOf(photoUrls);
        }
    }

    /**
     * Pozycja listy wyników wyszukiwarki.
     *
     * @param id identyfikator
     * @param number numer pokoju
     * @param category kategoria
     * @param maxGuests pojemność
     * @param pricePerNight cena za dobę
     * @param totalPrice koszt pobytu w wybranym terminie
     */
    public record RoomSummary(Long id, String number, RoomCategory category, int maxGuests,
            BigDecimal pricePerNight, BigDecimal totalPrice) {
    }

    /**
     * Karta pokoju (US06).
     *
     * @param id identyfikator
     * @param number numer pokoju
     * @param category kategoria
     * @param maxGuests pojemność
     * @param areaM2 metraż
     * @param amenities udogodnienia
     * @param photoUrls adresy zdjęć
     * @param pricePerNight cena za dobę
     * @param nights liczba dób w wybranym terminie albo null
     * @param totalPrice koszt pobytu albo null
     */
    public record RoomCard(Long id, String number, RoomCategory category, int maxGuests, Integer areaM2,
            List<String> amenities, List<String> photoUrls, BigDecimal pricePerNight, Long nights,
            BigDecimal totalPrice) {

        /**
         * Kopiuje listy, aby rekord był niezmienny.
         */
        public RoomCard {
            amenities = List.copyOf(amenities);
            photoUrls = List.copyOf(photoUrls);
        }
    }

    /**
     * Pokój w widoku administratora i recepcji.
     *
     * @param id identyfikator
     * @param number numer
     * @param category kategoria
     * @param maxGuests pojemność
     * @param pricePerNight cena za dobę
     * @param active czy pokój jest w ofercie
     * @param state stan pokoju
     */
    public record RoomAdminView(Long id, String number, RoomCategory category, int maxGuests,
            BigDecimal pricePerNight, boolean active, RoomState state) {

        /**
         * Mapuje encję.
         *
         * @param room pokój
         * @return widok
         */
        public static RoomAdminView of(Room room) {
            return new RoomAdminView(room.getId(), room.getNumber(), room.getCategory(), room.getMaxGuests(),
                    room.getPricePerNight(), room.isActive(), room.getState());
        }
    }
}
