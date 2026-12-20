package pl.htl.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserAccountTest {

    private static final Instant NOW = Instant.parse("2027-01-10T08:00:00Z");
    private static final Duration LOCK = Duration.ofMinutes(15);

    @Test
    void locksAccountForFifteenMinutesAfterFifthFailure() {
        UserAccount account = new UserAccount("jan@example.com", "hash", Role.KLIENT, NOW);
        for (int i = 0; i < 4; i++) {
            account.registerFailedLogin(NOW, 5, LOCK);
        }
        assertThat(account.isLockedAt(NOW)).isFalse();

        account.registerFailedLogin(NOW, 5, LOCK);

        assertThat(account.isLockedAt(NOW)).isTrue();
        assertThat(account.isLockedAt(NOW.plus(LOCK).minusSeconds(1))).isTrue();
        assertThat(account.isLockedAt(NOW.plus(LOCK))).isFalse();
    }

    @Test
    void successfulLoginResetsCounter() {
        UserAccount account = new UserAccount("jan@example.com", "hash", Role.KLIENT, NOW);
        account.registerFailedLogin(NOW, 5, LOCK);
        account.registerSuccessfulLogin();
        assertThat(account.getFailedLoginAttempts()).isZero();
    }

    @Test
    void deactivationInvalidatesIssuedTokens() {
        UserAccount account = new UserAccount("anna@htl.example", "hash", Role.RECEPCJONISTA, NOW);
        int before = account.getTokenVersion();
        account.deactivate();
        assertThat(account.isActive()).isFalse();
        assertThat(account.getTokenVersion()).isEqualTo(before + 1);
    }
}
