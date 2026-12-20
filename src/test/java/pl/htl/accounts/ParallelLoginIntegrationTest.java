package pl.htl.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import pl.htl.support.IntegrationTest;

/**
 * Atak równoległymi próbami hasła nie może ominąć limitu 5 prób (US02, kryterium 2).
 */
class ParallelLoginIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "ofiara@example.com";
    private static final int ATTEMPTS = 10;

    @Test
    void parallelWrongPasswordsStillLockTheAccount() throws Exception {
        registerClient(EMAIL);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(ATTEMPTS);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < ATTEMPTS; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(json("{'email':'%s','password':'Zle-Haslo-123!'}", EMAIL)))
                            .andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> result : results) {
                result.get();
            }
        } finally {
            pool.shutdownNow();
        }
        Object lockedUntil = jdbc.queryForObject("select locked_until from users where email = ?", Object.class,
                EMAIL);
        assertThat(lockedUntil).as("konto zablokowane po %d równoległych błędnych próbach", ATTEMPTS).isNotNull();
    }
}
