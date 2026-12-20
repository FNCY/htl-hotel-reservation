package pl.htl.accounts;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Dostęp do kont użytkowników.
 */
public interface UserRepository extends JpaRepository<UserAccount, Long> {

    /**
     * Wyszukuje konto po znormalizowanym adresie e-mail.
     *
     * @param email adres e-mail
     * @return konto, jeśli istnieje
     */
    Optional<UserAccount> findByEmail(String email);

    /**
     * Czy istnieje konto o danej roli.
     *
     * @param role rola
     * @return true, gdy istnieje
     */
    boolean existsByRole(Role role);
}
