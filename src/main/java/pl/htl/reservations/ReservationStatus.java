package pl.htl.reservations;

import java.util.Set;

/**
 * Status rezerwacji (US07, US09, US11).
 */
public enum ReservationStatus {
    POTWIERDZONA,
    ZAMELDOWANA,
    ZAKONCZONA,
    ANULOWANA;

    /**
     * Statusy, które zajmują pokój w terminie.
     */
    public static final Set<ReservationStatus> BLOCKING = Set.of(POTWIERDZONA, ZAMELDOWANA);
}
