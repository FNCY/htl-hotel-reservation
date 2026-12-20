package pl.htl.accounts;

import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.htl.common.HtlProperties;

/**
 * Tworzy pierwsze konto administratora ze zmiennych HTL_ADMIN_EMAIL i HTL_ADMIN_PASSWORD,
 * gdy w bazie nie ma żadnego administratora.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final HtlProperties.BootstrapAdmin admin;

    /**
     * Tworzy komponent.
     *
     * @param users repozytorium kont
     * @param encoder koder haseł
     * @param clock zegar
     * @param properties parametry aplikacji
     */
    public AdminBootstrap(UserRepository users, PasswordEncoder encoder, Clock clock, HtlProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
        this.admin = properties.bootstrapAdmin();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (admin == null || isBlank(admin.email()) || isBlank(admin.password())) {
            return;
        }
        if (users.existsByRole(Role.ADMINISTRATOR)) {
            return;
        }
        PasswordPolicy.validate(admin.password());
        users.save(new UserAccount(AuthService.normalize(admin.email()), encoder.encode(admin.password()),
                Role.ADMINISTRATOR, clock.instant()));
        LOG.info("Utworzono konto administratora");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
