package pl.htl.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Zegar testowy z ręcznie ustawianym czasem.
 */
public final class MutableClock extends Clock {

    private volatile Instant now;
    private final ZoneId zone;

    /**
     * Tworzy zegar.
     *
     * @param start czas początkowy
     * @param zone strefa
     */
    public MutableClock(Instant start, ZoneId zone) {
        this.now = start;
        this.zone = zone;
    }

    /**
     * Ustawia czas.
     *
     * @param instant nowy czas
     */
    public void set(Instant instant) {
        this.now = instant;
    }

    /**
     * Przesuwa czas do przodu.
     *
     * @param duration przesunięcie
     */
    public void advance(Duration duration) {
        this.now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId newZone) {
        return new MutableClock(now, newZone);
    }

    @Override
    public Instant instant() {
        return now;
    }
}
