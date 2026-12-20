package pl.htl.accounts;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.htl.accounts.AuthDtos.AccountResponse;
import pl.htl.accounts.AuthDtos.CreateStaffRequest;
import pl.htl.accounts.AuthDtos.LoginRequest;
import pl.htl.accounts.AuthDtos.LoginResponse;
import pl.htl.accounts.AuthDtos.RegisterRequest;

/**
 * Endpointy kont: rejestracja, logowanie, konta personelu.
 */
@RestController
public class AuthController {

    private final AuthService auth;
    private final StaffService staff;

    /**
     * Tworzy kontroler.
     *
     * @param auth serwis uwierzytelniania
     * @param staff serwis kont personelu
     */
    public AuthController(AuthService auth, StaffService staff) {
        this.auth = auth;
        this.staff = staff;
    }

    /**
     * Rejestracja klienta (US01).
     *
     * @param request dane
     * @return utworzone konto
     */
    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        return AccountResponse.of(auth.register(request));
    }

    /**
     * Logowanie (US02).
     *
     * @param request dane logowania
     * @return token
     */
    @PostMapping("/api/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    /**
     * Utworzenie konta recepcjonisty (US04).
     *
     * @param request dane pracownika
     * @return utworzone konto
     */
    @PostMapping("/api/admin/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createStaff(@Valid @RequestBody CreateStaffRequest request) {
        return AccountResponse.of(staff.createReceptionist(request));
    }

    /**
     * Dezaktywacja konta recepcjonisty (US04).
     *
     * @param id identyfikator konta
     * @return konto po zmianie
     */
    @PostMapping("/api/admin/staff/{id}/deactivate")
    public AccountResponse deactivate(@PathVariable Long id) {
        return AccountResponse.of(staff.deactivate(id));
    }
}
