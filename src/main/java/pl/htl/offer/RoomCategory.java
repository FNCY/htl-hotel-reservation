package pl.htl.offer;

/**
 * Kategoria (standard) pokoju (US03). Kolejność stałych wyznacza standard: późniejsza stała to wyższy standard,
 * co wykorzystuje zmiana pokoju w US12.
 */
public enum RoomCategory {
    JEDNOOSOBOWY,
    DWUOSOBOWY,
    APARTAMENT;

    /**
     * Czy ta kategoria ma ten sam lub wyższy standard niż wskazana.
     *
     * @param other kategoria porównywana
     * @return true, gdy standard jest równy lub wyższy
     */
    public boolean isAtLeast(RoomCategory other) {
        return compareTo(other) >= 0;
    }
}
