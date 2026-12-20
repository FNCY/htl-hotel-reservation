package pl.htl.accounts;

import java.time.Clock;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.htl.accounts.AuthDtos.CreateStaffRequest;
import pl.htl.common.DomainException;

/**
 * Zarządzanie kontami personelu przez administratora (US04).
 */
@Service
public class StaffService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;

    /**
     * Tworzy serwis.
     *
     * @param users repozytorium kont
     * @param encoder koder haseł
     * @param clock zegar
     */
    public StaffService(UserRepository users, PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
    }

    /**
     * Tworzy konto z rolą RECEPCJONISTA.
     *
     * @param request dane pracownika
     * @return utworzone konto
     */
    @Transactional
    public UserAccount createReceptionist(CreateStaffRequest request) {
        PasswordPolicy.validate(request.password());
        String email = AuthService.normalize(request.email());
        if (users.findByEmail(email).isPresent()) {
            throw DomainException.conflict("Konto z tym adresem e-mail już istnieje");
        }
        UserAccount account = new UserAccount(email, encoder.encode(request.password()), Role.RECEPCJONISTA,
                clock.instant());
        account.setName(request.firstName(), request.lastName());
        return users.save(account);
    }

    /**
     * Dezaktywuje konto pracownika i unieważnia jego tokeny.
     *
     * @param id identyfikator konta
     * @return dezaktywowane konto
     */
    @Transactional
    public UserAccount deactivate(Long id) {
        UserAccount account = users.findById(id)
                .orElseThrow(() -> DomainException.notFound("Nie znaleziono konta"));
        if (account.getRole() != Role.RECEPCJONISTA) {
            throw DomainException.rule("Dezaktywować można tylko konto personelu recepcji");
        }
        account.deactivate();
        return account;
    }
}
