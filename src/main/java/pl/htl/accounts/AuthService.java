package pl.htl.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.htl.accounts.AuthDtos.LoginRequest;
import pl.htl.accounts.AuthDtos.LoginResponse;
import pl.htl.accounts.AuthDtos.RegisterRequest;
import pl.htl.common.DomainException;
import pl.htl.common.HtlProperties;
import pl.htl.security.JwtService;

/**
 * Rejestracja i logowanie (US01, US02).
 */
@Service
public class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);
    private static final String INVALID_CREDENTIALS = "Nieprawidłowy e-mail lub hasło";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock clock;
    private final HtlProperties.Security security;
    private final String dummyHash;

    /**
     * Tworzy serwis.
     *
     * @param users repozytorium kont
     * @param encoder koder haseł Argon2id
     * @param jwt serwis tokenów
     * @param clock zegar
     * @param properties parametry aplikacji
     */
    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, Clock clock,
            HtlProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.clock = clock;
        this.security = properties.security();
        this.dummyHash = encoder.encode("Wyrownanie-Czasu-1!");
    }

    /**
     * Rejestruje klienta z domyślną rolą KLIENT.
     *
     * @param request dane rejestracji
     * @return utworzone konto
     */
    @Transactional
    public UserAccount register(RegisterRequest request) {
        PasswordPolicy.validate(request.password());
        String email = normalize(request.email());
        if (users.findByEmail(email).isPresent()) {
            throw DomainException.conflict("Konto z tym adresem e-mail już istnieje");
        }
        UserAccount account = new UserAccount(email, encoder.encode(request.password()), Role.KLIENT,
                clock.instant());
        try {
            return users.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            throw DomainException.conflict("Konto z tym adresem e-mail już istnieje");
        }
    }

    /**
     * Loguje użytkownika. Czas odpowiedzi nie zależy od istnienia konta.
     *
     * @param request dane logowania
     * @return token JWT
     */
    @Transactional(noRollbackFor = DomainException.class)
    public LoginResponse login(LoginRequest request) {
        Instant now = clock.instant();
        Optional<UserAccount> found = users.findByEmailForUpdate(normalize(request.email()));
        String hash = found.map(UserAccount::getPasswordHash).orElse(dummyHash);
        boolean matches = encoder.matches(request.password(), hash);
        UserAccount account = found.filter(UserAccount::isActive)
                .orElseThrow(() -> DomainException.unauthorized(INVALID_CREDENTIALS));
        if (account.isLockedAt(now)) {
            throw DomainException.locked("Konto zablokowane na 15 minut po 5 nieudanych próbach");
        }
        if (!matches) {
            account.registerFailedLogin(now, security.maxFailedLogins(), Duration.ofMinutes(security.lockMinutes()));
            LOG.warn("Nieudane logowanie dla konta id={}", account.getId());
            throw DomainException.unauthorized(INVALID_CREDENTIALS);
        }
        account.registerSuccessfulLogin();
        long validity = Duration.ofMinutes(security.jwtValidityMinutes()).toSeconds();
        return new LoginResponse(jwt.issue(account), account.getRole(), validity);
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
