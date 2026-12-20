package pl.htl.accounts;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
     * Wyszukuje konto z blokadą zapisu wiersza. Równoległe próby logowania na to samo konto
     * wykonują się kolejno, więc licznik nieudanych prób nie gubi aktualizacji (audyt, znalezisko A1).
     *
     * @param email adres e-mail
     * @return konto, jeśli istnieje
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.email = :email")
    Optional<UserAccount> findByEmailForUpdate(@Param("email") String email);

    /**
     * Czy istnieje konto o danej roli.
     *
     * @param role rola
     * @return true, gdy istnieje
     */
    boolean existsByRole(Role role);
}
