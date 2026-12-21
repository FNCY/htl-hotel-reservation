package pl.htl.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Izolacja ról na prawdziwym serwerze HTTP. MockMvc nie wykonuje przekazania na /error,
 * dlatego błąd 401 zamiast 403 wyszedł dopiero po uruchomieniu aplikacji (audyt, znalezisko A10).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class HttpRoleIsolationTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void clientGetsForbiddenNotUnauthorizedOnAdminApi() throws Exception {
        String credentials = "{\"email\":\"http.klient@example.com\",\"password\":\"Klient-Haslo-1!\"}";
        assertThat(post("/api/auth/register", credentials).statusCode()).isEqualTo(201);
        String body = post("/api/auth/login", credentials).body();
        String token = body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");

        HttpResponse<String> asClient = get("/api/admin/rooms", token);
        HttpResponse<String> anonymous = get("/api/admin/rooms", null);

        assertThat(asClient.statusCode()).isEqualTo(403);
        assertThat(anonymous.statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
