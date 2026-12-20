package pl.htl.common;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parametry biznesowe i techniczne aplikacji z sekcji {@code htl} w application.yml.
 *
 * @param timezone strefa czasowa reguł biznesowych (Europe/Warsaw)
 * @param security parametry uwierzytelniania
 * @param reservations reguły rezerwacji
 * @param mail parametry wysyłki poczty
 * @param bootstrapAdmin konto administratora tworzone przy pierwszym starcie
 */
@ConfigurationProperties(prefix = "htl")
public record HtlProperties(
        String timezone,
        Security security,
        Reservations reservations,
        Mail mail,
        BootstrapAdmin bootstrapAdmin) {

    /**
     * Strefa czasowa jako {@link ZoneId}.
     *
     * @return strefa reguł biznesowych
     */
    public ZoneId zone() {
        return ZoneId.of(timezone);
    }

    /**
     * Parametry uwierzytelniania.
     *
     * @param jwtSecret klucz podpisu tokenów (co najmniej 32 znaki)
     * @param jwtValidityMinutes ważność tokenu w minutach
     * @param maxFailedLogins liczba błędnych logowań przed blokadą
     * @param lockMinutes czas blokady konta w minutach
     */
    public record Security(String jwtSecret, int jwtValidityMinutes, int maxFailedLogins, int lockMinutes) {
    }

    /**
     * Reguły rezerwacji.
     *
     * @param checkInHour godzina zameldowania
     * @param freeCancellationHours minimalny czas do zameldowania, w którym anulowanie jest bezpłatne
     */
    public record Reservations(int checkInHour, int freeCancellationHours) {
    }

    /**
     * Parametry wysyłki poczty.
     *
     * @param from adres nadawcy
     * @param maxRetries liczba ponowień po nieudanej pierwszej próbie (US08: 3)
     * @param retryDelayMinutes odstęp między próbami w minutach (US08: 5)
     */
    public record Mail(String from, int maxRetries, int retryDelayMinutes) {
    }

    /**
     * Konto administratora tworzone, gdy w bazie nie ma żadnego administratora.
     *
     * @param email adres administratora
     * @param password hasło administratora
     */
    public record BootstrapAdmin(String email, String password) {
    }
}
