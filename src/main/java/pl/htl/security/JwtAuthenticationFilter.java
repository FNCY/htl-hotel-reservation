package pl.htl.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pl.htl.accounts.UserAccount;
import pl.htl.accounts.UserRepository;

/**
 * Odczytuje token Bearer i ustawia zalogowanego użytkownika. Token konta nieaktywnego
 * albo wydany przed dezaktywacją jest odrzucany (US04).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final JwtService jwt;
    private final UserRepository users;

    /**
     * Tworzy filtr.
     *
     * @param jwt serwis tokenów
     * @param users repozytorium kont
     */
    public JwtAuthenticationFilter(JwtService jwt, UserRepository users) {
        this.jwt = jwt;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER)) {
            jwt.verify(header.substring(BEARER.length()))
                    .filter(this::isCurrent)
                    .ifPresent(this::authenticate);
        }
        chain.doFilter(request, response);
    }

    private boolean isCurrent(JwtService.TokenData data) {
        return users.findById(data.userId())
                .filter(UserAccount::isActive)
                .filter(account -> account.getTokenVersion() == data.version())
                .isPresent();
    }

    private void authenticate(JwtService.TokenData data) {
        AuthenticatedUser principal = new AuthenticatedUser(data.userId(), data.role());
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + data.role()));
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
