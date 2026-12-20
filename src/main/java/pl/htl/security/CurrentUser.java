package pl.htl.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import pl.htl.common.DomainException;

/**
 * Dostęp do zalogowanego użytkownika w kontrolerach.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /**
     * Identyfikator zalogowanego użytkownika.
     *
     * @return identyfikator konta
     */
    public static Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            throw DomainException.unauthorized("Wymagane logowanie");
        }
        return user.id();
    }
}
