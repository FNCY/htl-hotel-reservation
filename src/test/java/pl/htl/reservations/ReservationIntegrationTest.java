package pl.htl.reservations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import pl.htl.notifications.MailQueue;
import pl.htl.support.IntegrationTest;

/**
 * US05, US06, US07, US08, US11 oraz TC-04, TC-05, TC-06, TC-08.
 */
class ReservationIntegrationTest extends IntegrationTest {

    private static final LocalDate IN = TODAY.plusDays(7);
    private static final LocalDate OUT = TODAY.plusDays(10);

    @Autowired
    private MailQueue mailQueue;

    private long room101;
    private long room102;
    private String client;

    @BeforeEach
    void setUp() throws Exception {
        room101 = createRoom("101", "DWUOSOBOWY", 2, "300.00");
        room102 = createRoom("102", "APARTAMENT", 4, "550.00");
        createRoom("103", "JEDNOOSOBOWY", 1, "200.00");
        client = registerClient("jan.kowalski@example.com");
    }

    @Test
    void tc04SearchReturnsOnlyRoomsWithEnoughCapacityAndPrice() throws Exception {
        search(IN, OUT, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].number", contains("101", "102")))
                .andExpect(jsonPath("$[0].totalPrice").value(900.00))
                .andExpect(jsonPath("$[1].totalPrice").value(1650.00));
    }

    @Test
    void searchRejectsPastArrivalAndWrongOrder() throws Exception {
        search(TODAY.minusDays(1), OUT, 2).andExpect(status().isBadRequest());
        search(OUT, OUT, 2).andExpect(status().isBadRequest());
        search(OUT, IN, 2).andExpect(status().isBadRequest());
    }

    @Test
    void roomCardShowsPhotosAmenitiesAndStayCost() throws Exception {
        mvc.perform(get("/api/rooms/" + room101).param("checkIn", IN.toString()).param("checkOut", OUT.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrls", hasSize(3)))
                .andExpect(jsonPath("$.amenities", contains("Wi-Fi", "Klimatyzacja")))
                .andExpect(jsonPath("$.areaM2").value(24))
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.totalPrice").value(900.00));
    }

    @Test
    void createsConfirmedReservationAndRemovesRoomFromSearch() throws Exception {
        reserve(client, room101, IN, OUT, 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("HTL-2027-\\d{5}")))
                .andExpect(jsonPath("$.status").value("POTWIERDZONA"))
                .andExpect(jsonPath("$.totalPrice").value(900.00))
                .andExpect(jsonPath("$.selfCancellable").value(true));

        search(IN, OUT, 2).andExpect(jsonPath("$[*].number", contains("102")));
    }

    @Test
    void rejectsOverlapButAllowsSameDayChangeover() throws Exception {
        reserveOk(client, room101, IN, OUT);
        reserve(client, room101, IN.plusDays(1), OUT.plusDays(1), 1).andExpect(status().isConflict());
        reserve(client, room101, OUT, OUT.plusDays(2), 1).andExpect(status().isCreated());
    }

    @Test
    void missingGuestDataHighlightsRequiredFields() throws Exception {
        String body = json("{'roomId':%d,'checkIn':'%s','checkOut':'%s','guests':1,"
                + "'guestFirstName':'','guestLastName':'Kowalski','guestPhone':'12345'}", room101, IN, OUT);
        mvc.perform(post("/api/reservations").header(HttpHeaders.AUTHORIZATION, bearer(client))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields", contains("guestFirstName", "guestPhone")));
        assertThat(jdbc.queryForObject("select count(*) from reservations", Integer.class)).isZero();
    }

    @Test
    void rejectsMoreGuestsThanRoomCapacity() throws Exception {
        reserve(client, room101, IN, OUT, 3).andExpect(status().isBadRequest());
    }

    @Test
    void tc05ConcurrentRequestsForSameRoomCreateOnlyOneReservation() throws Exception {
        String second = registerClient("ewa.nowak@example.com");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (String token : List.of(client, second)) {
                Callable<Integer> call = () -> {
                    start.await();
                    return reserve(token, room101, IN, OUT, 2).andReturn().getResponse().getStatus();
                };
                results.add(pool.submit(call));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdownNow();
        }
        Integer saved = jdbc.queryForObject("select count(*) from reservations where room_id = ?", Integer.class,
                room101);
        assertThat(saved).isEqualTo(1);
    }

    @Test
    void tc06ConfirmationEmailContainsReservationDetails() throws Exception {
        reserveOk(client, room101, IN, OUT);
        String number = jdbc.queryForObject("select number from reservations", String.class);

        mailQueue.sendDue();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage mail = captor.getValue();
        assertThat(mail.getTo()).containsExactly("jan.kowalski@example.com");
        assertThat(mail.getSubject()).contains(number);
        assertThat(mail.getText()).contains(number, "101", "DWUOSOBOWY", "17.01.2027", "20.01.2027",
                "900.00 PLN", "Bezpłatne anulowanie: do 15.01.2027 14:00");
    }

    @Test
    void tc08ClientCancelsMoreThanFortyEightHoursBefore() throws Exception {
        long id = reserveOk(client, room101, IN, OUT);

        mvc.perform(auth(post("/api/reservations/" + id + "/cancel"), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANULOWANA"));

        search(IN, OUT, 2).andExpect(jsonPath("$[*].number", contains("101", "102")));
    }

    @Test
    void cancellationInsideFortyEightHoursIsBlocked() throws Exception {
        long id = reserveOk(client, room101, TODAY.plusDays(1), TODAY.plusDays(3));

        mvc.perform(auth(post("/api/reservations/" + id + "/cancel"), client))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(auth(get("/api/reservations/" + id), client))
                .andExpect(jsonPath("$.status").value("POTWIERDZONA"))
                .andExpect(jsonPath("$.selfCancellable").value(false));
    }

    @Test
    void clientCannotSeeOrCancelSomeoneElsesReservation() throws Exception {
        long id = reserveOk(client, room101, IN, OUT);
        String other = registerClient("ewa.nowak@example.com");

        mvc.perform(auth(get("/api/reservations/" + id), other)).andExpect(status().isNotFound());
        mvc.perform(auth(post("/api/reservations/" + id + "/cancel"), other)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/reservations"), other)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void adminCannotRemoveRoomWithActiveReservation() throws Exception {
        reserveOk(client, room101, IN, OUT);
        mvc.perform(auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/api/admin/rooms/" + room101), adminToken()))
                .andExpect(status().isConflict());
        mvc.perform(auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/api/admin/rooms/" + room102), adminToken()))
                .andExpect(status().isNoContent());
        search(IN, OUT, 2).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void adminCannotCreateRoomWithDuplicateNumberOrZeroPrice() throws Exception {
        String duplicate = json("{'number':'101','category':'DWUOSOBOWY','maxGuests':2,'pricePerNight':100}");
        String zeroPrice = json("{'number':'201','category':'DWUOSOBOWY','maxGuests':2,'pricePerNight':0}");
        String tooMany = json("{'number':'202','category':'APARTAMENT','maxGuests':7,'pricePerNight':100}");
        for (String body : List.of(zeroPrice, tooMany)) {
            mvc.perform(auth(post("/api/admin/rooms"), adminToken()).contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andExpect(status().isBadRequest());
        }
        mvc.perform(auth(post("/api/admin/rooms"), adminToken()).contentType(MediaType.APPLICATION_JSON)
                .content(duplicate)).andExpect(status().isConflict());
    }

    private org.springframework.test.web.servlet.ResultActions search(LocalDate in, LocalDate out, int guests)
            throws Exception {
        return mvc.perform(get("/api/rooms").param("checkIn", in.toString()).param("checkOut", out.toString())
                .param("guests", String.valueOf(guests)));
    }
}
