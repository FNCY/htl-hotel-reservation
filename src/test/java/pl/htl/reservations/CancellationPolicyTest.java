package pl.htl.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import pl.htl.common.HtlProperties;

/**
 * TC-08 i TC-09: granica 48 godzin przed 14:00 czasu polskiego, niezależnie od strefy serwera (HTL-45).
 */
class CancellationPolicyTest {

    private static final TimeZone ORIGINAL = TimeZone.getDefault();

    private final CancellationPolicy policy = new CancellationPolicy(new HtlProperties("Europe/Warsaw", null,
            new HtlProperties.Reservations(14, 48), null, null));

    @AfterEach
    void restoreTimeZone() {
        TimeZone.setDefault(ORIGINAL);
    }

    @Test
    void winterDeadlineIsFortyEightHoursBeforeFourteenWarsawTime() {
        LocalDate checkIn = LocalDate.of(2027, 1, 17);
        // 17.01 14:00 CET = 13:00 UTC, minus 48 h = 15.01 13:00 UTC
        assertThat(policy.deadline(checkIn).toInstant()).isEqualTo(Instant.parse("2027-01-15T13:00:00Z"));
        assertThat(policy.allowsSelfCancellation(checkIn, Instant.parse("2027-01-15T12:59:59Z"))).isTrue();
        assertThat(policy.allowsSelfCancellation(checkIn, Instant.parse("2027-01-15T13:00:00Z"))).isFalse();
    }

    @Test
    void summerDeadlineUsesDaylightSavingTime() {
        LocalDate checkIn = LocalDate.of(2027, 7, 17);
        // 17.07 14:00 CEST = 12:00 UTC
        assertThat(policy.deadline(checkIn).toInstant()).isEqualTo(Instant.parse("2027-07-15T12:00:00Z"));
    }

    @Test
    void seventyTwoHoursBeforeArrivalAllowsCancellation() {
        LocalDate checkIn = LocalDate.of(2027, 1, 17);
        Instant seventyTwoHoursBefore = Instant.parse("2027-01-14T13:00:00Z");
        assertThat(policy.allowsSelfCancellation(checkIn, seventyTwoHoursBefore)).isTrue();
    }

    @Test
    void resultDoesNotDependOnServerTimeZone() {
        LocalDate checkIn = LocalDate.of(2027, 1, 17);
        Instant justBefore = Instant.parse("2027-01-15T12:59:00Z");
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        boolean utcServer = policy.allowsSelfCancellation(checkIn, justBefore);
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
        boolean newYorkServer = policy.allowsSelfCancellation(checkIn, justBefore);
        assertThat(utcServer).isTrue();
        assertThat(newYorkServer).isTrue();
    }
}
