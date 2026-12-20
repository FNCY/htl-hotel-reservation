package pl.htl.reservations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import pl.htl.common.DomainException;

class DateRangeTest {

    private static final LocalDate D17 = LocalDate.of(2027, 1, 17);
    private static final LocalDate D20 = LocalDate.of(2027, 1, 20);

    @Test
    void countsNights() {
        assertThat(DateRange.of(D17, D20).nights()).isEqualTo(3);
    }

    @Test
    void rejectsCheckOutNotAfterCheckIn() {
        assertThatThrownBy(() -> DateRange.of(D20, D20)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DateRange.of(D20, D17)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DateRange.of(null, D17)).isInstanceOf(DomainException.class);
    }

    @Test
    void sameDayChangeoverIsNotAnOverlap() {
        DateRange first = DateRange.of(D17, D20);
        DateRange next = DateRange.of(D20, D20.plusDays(2));
        assertThat(first.overlaps(next)).isFalse();
        assertThat(next.overlaps(first)).isFalse();
    }

    @Test
    void detectsSharedNight() {
        DateRange first = DateRange.of(D17, D20);
        assertThat(first.overlaps(DateRange.of(D17.minusDays(1), D17.plusDays(1)))).isTrue();
        assertThat(first.overlaps(DateRange.of(D17.plusDays(1), D17.plusDays(2)))).isTrue();
    }

    @Test
    void pricingMultipliesNightlyRateAndRoundsToGrosz() {
        assertThat(Pricing.total(new BigDecimal("249.99"), DateRange.of(D17, D20)))
                .isEqualByComparingTo("749.97");
        assertThat(Pricing.total(new BigDecimal("300"), DateRange.of(D17, D20)).scale()).isEqualTo(2);
    }

    @Test
    void formatsReservationNumber() {
        assertThat(ReservationNumbers.format(2027, 7)).isEqualTo("HTL-2027-00007");
        assertThat(ReservationNumbers.format(2027, 12345)).matches("HTL-\\d{4}-\\d{5}");
    }
}
