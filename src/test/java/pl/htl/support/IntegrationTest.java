package pl.htl.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import pl.htl.notifications.MailQueue;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Baza testów integracyjnych: pełny kontekst Spring, baza H2 w trybie PostgreSQL z migracjami Flyway,
 * zegar ustawiony na 10.01.2027 09:00 czasu polskiego.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTest.ClockOverride.class)
public abstract class IntegrationTest {

    protected static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    protected static final Instant START = ZonedDateTime.of(2027, 1, 10, 9, 0, 0, 0, WARSAW).toInstant();
    protected static final LocalDate TODAY = LocalDate.of(2027, 1, 10);
    protected static final String ADMIN_EMAIL = "admin@htl.example";
    protected static final String ADMIN_PASSWORD = "Admin-Haslo-2026!";
    protected static final String CLIENT_PASSWORD = "Klient-Haslo-1!";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected JdbcTemplate jdbc;

    @MockitoBean
    protected JavaMailSender mailSender;

    @Autowired
    private MailQueue mailQueue;

    @BeforeEach
    void resetState() {
        clock.set(START);
        jdbc.update("delete from reservation_changes");
        jdbc.update("delete from reservations");
        jdbc.update("delete from rooms");
        jdbc.update("delete from users where role <> 'ADMINISTRATOR'");
        jdbc.update("update users set failed_login_attempts = 0, locked_until = null");
        mailQueue.sendDue();
        Mockito.clearInvocations(mailSender);
    }

    protected String adminToken() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    protected String registerClient(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json("{'email':'%s','password':'%s'}", email, CLIENT_PASSWORD)))
                .andExpect(status().isCreated());
        return login(email, CLIENT_PASSWORD);
    }

    protected String receptionistToken(String email) throws Exception {
        String body = json("{'email':'%s','firstName':'Anna','lastName':'Nowak','password':'%s'}",
                email, CLIENT_PASSWORD);
        mvc.perform(post("/api/admin/staff").header(HttpHeaders.AUTHORIZATION, bearer(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return login(email, CLIENT_PASSWORD);
    }

    protected String login(String email, String password) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json("{'email':'%s','password':'%s'}", email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    protected long createRoom(String number, String category, int maxGuests, String price) throws Exception {
        String body = json("{'number':'%s','category':'%s','maxGuests':%d,'pricePerNight':%s,'areaM2':24,"
                + "'amenities':['Wi-Fi','Klimatyzacja'],'photoUrls':['/img/1.jpg','/img/2.jpg','/img/3.jpg']}",
                number, category, maxGuests, price);
        String response = mvc.perform(post("/api/admin/rooms").header(HttpHeaders.AUTHORIZATION, bearer(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    protected ResultActions reserve(String token, long roomId, LocalDate checkIn, LocalDate checkOut, int guests)
            throws Exception {
        String body = json("{'roomId':%d,'checkIn':'%s','checkOut':'%s','guests':%d,"
                + "'guestFirstName':'Jan','guestLastName':'Kowalski','guestPhone':'600100200'}",
                roomId, checkIn, checkOut, guests);
        return mvc.perform(post("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected long reserveOk(String token, long roomId, LocalDate checkIn, LocalDate checkOut) throws Exception {
        String response = reserve(token, roomId, checkIn, checkOut, 1).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    protected static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, bearer(token));
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected static String json(String template, Object... args) {
        return String.format(template, args).replace('\'', '"');
    }

    /**
     * Podmienia zegar aplikacji na zegar sterowany przez test.
     */
    @TestConfiguration
    static class ClockOverride {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(START, WARSAW);
        }
    }
}
