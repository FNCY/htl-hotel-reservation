package pl.htl.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import pl.htl.accounts.Role;
import pl.htl.accounts.UserAccount;
import pl.htl.common.HtlProperties;
import pl.htl.support.MutableClock;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789-abcdefghij";

    private final MutableClock clock = new MutableClock(Instant.parse("2027-01-10T08:00:00Z"), ZoneId.of("UTC"));
    private final JwtService jwt = new JwtService(properties(SECRET), clock);

    @Test
    void tokenIsValidForSixtyMinutes() {
        UserAccount account = account();
        String token = jwt.issue(account);

        assertThat(jwt.verify(token)).hasValueSatisfying(data -> {
            assertThat(data.userId()).isEqualTo(42L);
            assertThat(data.role()).isEqualTo(Role.KLIENT);
        });
        clock.advance(Duration.ofMinutes(59));
        assertThat(jwt.verify(token)).isPresent();
        clock.advance(Duration.ofMinutes(2));
        assertThat(jwt.verify(token)).isEmpty();
    }

    @Test
    void rejectsTokenSignedWithOtherKey() {
        JwtService other = new JwtService(properties("other-secret-0123456789-abcdefghijklm"), clock);
        assertThat(jwt.verify(other.issue(account()))).isEmpty();
        assertThat(jwt.verify("nie-jest-tokenem")).isEmpty();
    }

    @Test
    void refusesToStartWithShortSecret() {
        assertThatThrownBy(() -> new JwtService(properties("krotki"), clock))
                .isInstanceOf(IllegalStateException.class);
    }

    private static UserAccount account() {
        UserAccount account = new UserAccount("jan@example.com", "hash", Role.KLIENT, Instant.EPOCH);
        ReflectionTestUtils.setField(account, "id", 42L);
        return account;
    }

    private static HtlProperties properties(String secret) {
        return new HtlProperties("UTC", new HtlProperties.Security(secret, 60, 5, 15), null, null, null);
    }
}
