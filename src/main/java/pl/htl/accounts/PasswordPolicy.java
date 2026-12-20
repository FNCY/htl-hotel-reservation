package pl.htl.accounts;

import pl.htl.common.DomainException;

/**
 * Polityka siły hasła (US01, kryterium 1): co najmniej 10 znaków, wielka litera, cyfra i znak specjalny.
 */
public final class PasswordPolicy {

    static final int MIN_LENGTH = 10;

    private PasswordPolicy() {
    }

    /**
     * Sprawdza hasło.
     *
     * @param rawPassword hasło w postaci jawnej
     * @throws DomainException 400, gdy hasło nie spełnia polityki
     */
    public static void validate(String rawPassword) {
        if (!isStrong(rawPassword)) {
            throw DomainException.badRequest(
                    "Hasło musi mieć co najmniej 10 znaków, wielką literę, cyfrę i znak specjalny");
        }
    }

    /**
     * Czy hasło spełnia politykę.
     *
     * @param rawPassword hasło w postaci jawnej
     * @return true, gdy spełnia
     */
    public static boolean isStrong(String rawPassword) {
        return rawPassword != null
                && rawPassword.length() >= MIN_LENGTH
                && rawPassword.chars().anyMatch(Character::isUpperCase)
                && rawPassword.chars().anyMatch(Character::isDigit)
                && rawPassword.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
    }
}
