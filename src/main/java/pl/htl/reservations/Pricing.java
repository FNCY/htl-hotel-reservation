package pl.htl.reservations;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Wyliczenie kwoty pobytu: stawka za dobę razy liczba dób (US06, US07, US12).
 */
public final class Pricing {

    private static final int MONEY_SCALE = 2;

    private Pricing() {
    }

    /**
     * Kwota pobytu z dokładnością do grosza.
     *
     * @param pricePerNight stawka za dobę
     * @param range termin
     * @return kwota do zapłaty
     */
    public static BigDecimal total(BigDecimal pricePerNight, DateRange range) {
        return pricePerNight.multiply(BigDecimal.valueOf(range.nights())).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
