package pl.htl.accounts;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;

/**
 * Konto użytkownika: klient, recepcjonista lub administrator.
 */
@Entity
@Table(name = "users")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserAccount() {
    }

    /**
     * Tworzy konto.
     *
     * @param email znormalizowany adres e-mail
     * @param passwordHash skrót hasła Argon2id
     * @param role rola
     * @param createdAt czas utworzenia
     */
    public UserAccount(String email, String passwordHash, Role role, Instant createdAt) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = createdAt;
    }

    /**
     * Czy konto jest zablokowane po błędnych logowaniach w danej chwili.
     *
     * @param now bieżący czas
     * @return true, gdy blokada trwa
     */
    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /**
     * Zapisuje nieudane logowanie; po osiągnięciu limitu blokuje konto.
     *
     * @param now bieżący czas
     * @param maxAttempts limit prób
     * @param lockDuration czas blokady
     */
    public void registerFailedLogin(Instant now, int maxAttempts, Duration lockDuration) {
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedLoginAttempts = 0;
        }
    }

    /**
     * Zeruje licznik po udanym logowaniu.
     */
    public void registerSuccessfulLogin() {
        failedLoginAttempts = 0;
        lockedUntil = null;
    }

    /**
     * Dezaktywuje konto i unieważnia wydane tokeny (US04, kryterium 3).
     */
    public void deactivate() {
        active = false;
        tokenVersion++;
    }

    /**
     * Ustawia imię i nazwisko.
     *
     * @param first imię
     * @param last nazwisko
     */
    public void setName(String first, String last) {
        this.firstName = first;
        this.lastName = last;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }
}
