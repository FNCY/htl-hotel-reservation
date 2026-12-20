package pl.htl.offer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import pl.htl.support.IntegrationTest;

/**
 * Edycja pokoi i kont personelu, reguły recepcji oraz obsługa błędnych żądań (testy dopisane po audycie).
 */
class AdminAndErrorHandlingIntegrationTest extends IntegrationTest {

    @Test
    void adminUpdatesRoomOfferButNotItsNumber() throws Exception {
        long id = createRoom("301", "DWUOSOBOWY", 2, "300.00");
        String update = json("{'number':'301','category':'APARTAMENT','maxGuests':4,'pricePerNight':450.50}");
        mvc.perform(auth(put("/api/admin/rooms/" + id), adminToken()).contentType(MediaType.APPLICATION_JSON)
                .content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("APARTAMENT"))
                .andExpect(jsonPath("$.pricePerNight").value(450.50));

        String renumber = json("{'number':'399','category':'APARTAMENT','maxGuests':4,'pricePerNight':450}");
        mvc.perform(auth(put("/api/admin/rooms/" + id), adminToken()).contentType(MediaType.APPLICATION_JSON)
                .content(renumber)).andExpect(status().isBadRequest());
        mvc.perform(auth(put("/api/admin/rooms/999999"), adminToken()).contentType(MediaType.APPLICATION_JSON)
                .content(update)).andExpect(status().isNotFound());
    }

    @Test
    void roomCardWithoutDatesHasNoTotalAndRemovedRoomIsHidden() throws Exception {
        long id = createRoom("302", "JEDNOOSOBOWY", 1, "199.99");
        mvc.perform(get("/api/rooms/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").doesNotExist())
                .andExpect(jsonPath("$.totalPrice").doesNotExist());
        mvc.perform(auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/api/admin/rooms/" + id), adminToken())).andExpect(status().isNoContent());
        mvc.perform(get("/api/rooms/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void onlyReceptionAccountsCanBeDeactivated() throws Exception {
        registerClient("jan.kowalski@example.com");
        Long clientId = jdbc.queryForObject("select id from users where email = 'jan.kowalski@example.com'",
                Long.class);
        mvc.perform(auth(post("/api/admin/staff/" + clientId + "/deactivate"), adminToken()))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(auth(post("/api/admin/staff/999999/deactivate"), adminToken()))
                .andExpect(status().isNotFound());
        String duplicate = json("{'email':'jan.kowalski@example.com','firstName':'J','lastName':'K',"
                + "'password':'%s'}", CLIENT_PASSWORD);
        mvc.perform(auth(post("/api/admin/staff"), adminToken()).contentType(MediaType.APPLICATION_JSON)
                .content(duplicate)).andExpect(status().isConflict());
    }

    @Test
    void receptionRejectsInvalidTransitions() throws Exception {
        long room = createRoom("303", "DWUOSOBOWY", 2, "300.00");
        String client = registerClient("jan.kowalski@example.com");
        String receptionist = receptionistToken("anna.nowak@htl.example");
        long id = reserveOk(client, room, TODAY, TODAY.plusDays(1));

        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-out"), receptionist)
                .contentType(MediaType.APPLICATION_JSON).content(json("{'paymentMethod':'GOTOWKA'}")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(auth(post("/api/reception/reservations/" + id + "/check-in"), receptionist))
                .andExpect(status().isOk());
        mvc.perform(auth(put("/api/reception/rooms/" + room + "/state"), receptionist)
                .contentType(MediaType.APPLICATION_JSON).content(json("{'state':'CZYSTY'}")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(auth(get("/api/reception/reservations/999999/history"), receptionist))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedRequestsReturnBadRequestWithoutDetails() throws Exception {
        String client = registerClient("jan.kowalski@example.com");
        mvc.perform(auth(post("/api/reservations"), client).contentType(MediaType.APPLICATION_JSON)
                .content("{nie-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Niepoprawne żądanie"));
        mvc.perform(get("/api/rooms").param("checkIn", TODAY.plusDays(1).toString())
                .param("checkOut", TODAY.plusDays(2).toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/rooms").param("checkIn", "jutro").param("checkOut", "pojutrze").param("guests", "2"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void openApiDocumentIsPublished() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/reservations']").exists());
    }
}
