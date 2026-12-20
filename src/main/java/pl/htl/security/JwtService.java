package pl.htl.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;
import pl.htl.accounts.Role;
import pl.htl.accounts.UserAccount;
import pl.htl.common.HtlProperties;

/**
 * Wydawanie i weryfikacja tokenów JWT (US02: ważność 60 minut).
 */
@Service
public final class JwtService {

    static final int MIN_SECRET_LENGTH = 32;
    private static final String ROLE_CLAIM = "role";
    private static final String VERSION_CLAIM = "ver";

    private final SecretKey key;
    private final Clock clock;
    private final Duration validity;

    /**
     * Tworzy serwis. Klucz pochodzi wyłącznie ze zmiennej JWT_SECRET.
     *
     * @param properties parametry aplikacji
     * @param clock zegar
     */
    public JwtService(HtlProperties properties, Clock clock) {
        String secret = properties.security().jwtSecret();
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException("JWT_SECRET musi mieć co najmniej 32 znaki");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.clock = clock;
        this.validity = Duration.ofMinutes(properties.security().jwtValidityMinutes());
    }

    /**
     * Wydaje token dla konta.
     *
     * @param account konto
     * @return podpisany token
     */
    public String issue(UserAccount account) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(account.getId()))
                .claim(ROLE_CLAIM, account.getRole().name())
                .claim(VERSION_CLAIM, account.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(validity)))
                .signWith(key)
                .compact();
    }

    /**
     * Weryfikuje podpis i ważność tokenu.
     *
     * @param token token
     * @return dane tokenu albo pusto, gdy token jest nieważny
     */
    public Optional<TokenData> verify(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long id = Long.valueOf(claims.getSubject());
            Role role = Role.valueOf(claims.get(ROLE_CLAIM, String.class));
            int version = claims.get(VERSION_CLAIM, Integer.class);
            return Optional.of(new TokenData(id, role, version));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    /**
     * Zawartość zweryfikowanego tokenu.
     *
     * @param userId identyfikator konta
     * @param role rola
     * @param version wersja tokenu konta
     */
    public record TokenData(Long userId, Role role, int version) {
    }
}
