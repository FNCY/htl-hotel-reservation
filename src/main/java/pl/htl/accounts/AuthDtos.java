package pl.htl.accounts;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Obiekty żądań i odpowiedzi modułu kont.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    /**
     * Rejestracja klienta.
     *
     * @param email adres e-mail
     * @param password hasło
     */
    public record RegisterRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    /**
     * Logowanie.
     *
     * @param email adres e-mail
     * @param password hasło
     */
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    /**
     * Wynik logowania.
     *
     * @param token token JWT
     * @param role rola użytkownika
     * @param expiresInSeconds czas ważności tokenu
     */
    public record LoginResponse(String token, Role role, long expiresInSeconds) {
    }

    /**
     * Utworzenie konta recepcjonisty przez administratora.
     *
     * @param email służbowy adres e-mail
     * @param firstName imię
     * @param lastName nazwisko
     * @param password hasło startowe
     */
    public record CreateStaffRequest(
            @NotBlank @Email String email,
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank String password) {
    }

    /**
     * Dane konta w odpowiedzi.
     *
     * @param id identyfikator
     * @param email adres e-mail
     * @param role rola
     * @param active czy konto jest aktywne
     */
    public record AccountResponse(Long id, String email, Role role, boolean active) {

        /**
         * Mapuje encję na odpowiedź.
         *
         * @param account konto
         * @return odpowiedź
         */
        public static AccountResponse of(UserAccount account) {
            return new AccountResponse(account.getId(), account.getEmail(), account.getRole(), account.isActive());
        }
    }
}
