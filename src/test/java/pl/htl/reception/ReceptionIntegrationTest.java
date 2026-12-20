package pl.htl.reception;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import pl.htl.support.IntegrationTest;

/**
 * US09, US10, US12 oraz TC-07.
 */
class ReceptionIntegrationTest extends IntegrationTest {

    private long room101;
    private long room102;
    private long room103;
    private String client;
    private String receptionist;
    private Long receptionistId;

    @BeforeEach
    void setUp() throws Exception {
        room101 = createRoom("101", "DWUOSOBOWY", 2, "300.00");
        room102 = createRoom("102", "APARTAMENT", 4, "550.00");
        room103 = createRoom("103", "JEDNOOSOBOWY", 2, "200.00");
        client = registerClient("jan.kowalski@example.com");
        receptionist = receptionistToken("anna.nowak@htl.example");
        receptionistId = jdbc.queryForObject("select id from users where email = 'anna.nowak@htl.example'",
                Long.class);
    }

    @Test
    void checkInAndCheckOutUpdateReservationAndRoom() throws Exception {
        long id = reserveOk(client, room101, TODAY, TODAY.plusDays(2));

        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-in"), receptionist))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ZAMELDOWANA"));
        roomState(room101, "ZAJETY");
        Long checkedInBy = jdbc.queryForObject("select checked_in_by from reservations where id = ?", Long.class, id);
        org.assertj.core.api.Assertions.assertThat(checkedInBy).isEqualTo(receptionistId);

        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-out"), receptionist)
                .contentType(MediaType.APPLICATION_JSON).content(json("{'paymentMethod':'KARTA'}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ZAKONCZONA"));
        roomState(room101, "WYMAGAJACY_SPRZATANIA");
    }

    @Test
    void tc07CheckInToUncleanRoomIsBlocked() throws Exception {
        long id = reserveOk(client, room101, TODAY, TODAY.plusDays(2));
        setState(room101, "WYMAGAJACY_SPRZATANIA").andExpect(status().isOk());

        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-in"), receptionist))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("nie jest gotowy")));
        mvc.perform(auth(get("/api/reception/reservations").param("day", TODAY.toString()), receptionist))
                .andExpect(jsonPath("$[0].status").value("POTWIERDZONA"));
    }

    @Test
    void checkInBeforeArrivalDayIsBlocked() throws Exception {
        long id = reserveOk(client, room101, TODAY.plusDays(1), TODAY.plusDays(2));
        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-in"), receptionist))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void checkInOfCancelledReservationIsBlocked() throws Exception {
        long id = reserveOk(client, room101, TODAY.plusDays(5), TODAY.plusDays(6));
        mvc.perform(auth(post("/api/reservations/" + id + "/cancel"), client)).andExpect(status().isOk());
        clock.advance(java.time.Duration.ofDays(5));
        String freshToken = login("anna.nowak@htl.example", CLIENT_PASSWORD);
        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-in"), freshToken))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void roomOutOfServiceDisappearsFromSearch() throws Exception {
        setState(room101, "WYLACZONY_Z_UZYTKU").andExpect(status().isOk());
        mvc.perform(get("/api/rooms").param("checkIn", TODAY.plusDays(7).toString())
                .param("checkOut", TODAY.plusDays(8).toString()).param("guests", "2"))
                .andExpect(jsonPath("$[*].number", contains("103", "102")));
        setState(room101, "ZAJETY").andExpect(status().isBadRequest());
    }

    @Test
    void modificationToHigherStandardRecalculatesPriceAndRecordsStaff() throws Exception {
        long id = reserveOk(client, room101, TODAY.plusDays(7), TODAY.plusDays(10));

        modify(id, room102, TODAY.plusDays(7), TODAY.plusDays(9))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomNumber").value("102"))
                .andExpect(jsonPath("$.totalPrice").value(1100.00));

        mvc.perform(auth(get("/api/reception/reservations/" + id + "/history"), receptionist))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].changedBy").value(receptionistId))
                .andExpect(jsonPath("$[0].description").value(containsString("pokój 101")));
    }

    @Test
    void modificationToLowerStandardOrTakenDatesIsRejected() throws Exception {
        long id = reserveOk(client, room101, TODAY.plusDays(7), TODAY.plusDays(10));
        reserveOk(client, room102, TODAY.plusDays(8), TODAY.plusDays(9));

        modify(id, room103, TODAY.plusDays(7), TODAY.plusDays(10)).andExpect(status().isUnprocessableEntity());
        modify(id, room102, TODAY.plusDays(7), TODAY.plusDays(10)).andExpect(status().isConflict());
        modify(id, room101, TODAY.plusDays(6), TODAY.plusDays(10)).andExpect(status().isOk());
    }

    private ResultActions modify(long id, long roomId, java.time.LocalDate in, java.time.LocalDate out)
            throws Exception {
        return mvc.perform(auth(put("/api/reception/reservations/" + id), receptionist)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("{'roomId':%d,'checkIn':'%s','checkOut':'%s'}", roomId, in, out)));
    }

    private ResultActions setState(long roomId, String state) throws Exception {
        return mvc.perform(auth(put("/api/reception/rooms/" + roomId + "/state"), receptionist)
                .contentType(MediaType.APPLICATION_JSON).content(json("{'state':'%s'}", state)));
    }

    private void roomState(long roomId, String expected) {
        String state = jdbc.queryForObject("select state from rooms where id = ?", String.class, roomId);
        org.assertj.core.api.Assertions.assertThat(state).isEqualTo(expected);
    }
}
