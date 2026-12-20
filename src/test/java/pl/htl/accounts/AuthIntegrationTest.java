package pl.htl.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import pl.htl.support.IntegrationTest;

/**
 * US01, US02, US04 oraz TC-01, TC-02, TC-03 i izolacja ról (HTTP 403).
 */
class AuthIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "jan.kowalski@example.com";

    @Test
    void registersClientWithDefaultRole() throws Exception {
        register("Jan.Kowalski@Example.com", CLIENT_PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("KLIENT"));
        String hash = jdbc.queryForObject("select password_hash from users where email = ?", String.class, EMAIL);
        assertThat(hash).startsWith("$argon2id$");
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        register(EMAIL, CLIENT_PASSWORD).andExpect(status().isCreated());
        register(EMAIL.toUpperCase(), CLIENT_PASSWORD).andExpect(status().isConflict());
    }

    @Test
    void tc03RejectsWeakPasswordWithoutSavingRecord() throws Exception {
        register("nowy.klient@example.com", "haslo123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("10 znaków")));
        Integer count = jdbc.queryForObject("select count(*) from users where email = 'nowy.klient@example.com'",
                Integer.class);
        assertThat(count).isZero();
    }

    @Test
    void tc01LoginReturnsJwtValidForSixtyMinutes() throws Exception {
        register(EMAIL, CLIENT_PASSWORD).andExpect(status().isCreated());
        login(EMAIL, CLIENT_PASSWORD, status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.role").value("KLIENT"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600));
    }

    @Test
    void tc02FifthFailedLoginLocksAccountForFifteenMinutes() throws Exception {
        register(EMAIL, CLIENT_PASSWORD).andExpect(status().isCreated());
        for (int attempt = 1; attempt <= 5; attempt++) {
            login(EMAIL, "Zle-Haslo-123!", status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Nieprawidłowy e-mail lub hasło"));
        }
        login(EMAIL, CLIENT_PASSWORD, status().isLocked());

        clock.advance(Duration.ofMinutes(15));
        login(EMAIL, CLIENT_PASSWORD, status().isOk());
    }

    @Test
    void unknownEmailGetsSameMessageAsWrongPassword() throws Exception {
        login("nie.ma@example.com", CLIENT_PASSWORD, status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Nieprawidłowy e-mail lub hasło"));
    }

    @Test
    void rolesAreIsolatedWith403() throws Exception {
        String client = registerClient(EMAIL);
        String receptionist = receptionistToken("anna.nowak@htl.example");

        mvc.perform(get("/api/admin/rooms")).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/admin/rooms"), client)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/reception/rooms"), client)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/admin/rooms"), receptionist)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/reception/rooms"), receptionist)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/reservations"), receptionist)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/reservations"), client)).andExpect(status().isOk());
    }

    @Test
    void deactivatedReceptionistLosesAccessImmediately() throws Exception {
        String receptionist = receptionistToken("anna.nowak@htl.example");
        Long id = jdbc.queryForObject("select id from users where email = 'anna.nowak@htl.example'", Long.class);

        mvc.perform(auth(post("/api/admin/staff/" + id + "/deactivate"), adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(auth(get("/api/reception/rooms"), receptionist)).andExpect(status().isUnauthorized());
        login("anna.nowak@htl.example", CLIENT_PASSWORD, status().isUnauthorized());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        String client = registerClient(EMAIL);
        clock.advance(Duration.ofMinutes(61));
        mvc.perform(auth(get("/api/reservations"), client)).andExpect(status().isUnauthorized());
    }

    @Test
    void adminAccountWasCreatedAtStartup() throws Exception {
        String token = adminToken();
        assertThat((String) JsonPath.read(
                mvc.perform(auth(get("/api/admin/rooms"), token)).andReturn().getResponse().getContentAsString(),
                "$.length()").toString()).isNotNull();
    }

    private ResultActions register(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json("{'email':'%s','password':'%s'}", email, password)));
    }

    private ResultActions login(String email, String password,
            org.springframework.test.web.servlet.ResultMatcher expected) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json("{'email':'%s','password':'%s'}", email, password)))
                .andExpect(expected);
    }
}
