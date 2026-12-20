package pl.htl.security;

import pl.htl.accounts.Role;

/**
 * Zalogowany użytkownik zapisany w kontekście bezpieczeństwa.
 *
 * @param id identyfikator konta
 * @param role rola
 */
public record AuthenticatedUser(Long id, Role role) {
}
