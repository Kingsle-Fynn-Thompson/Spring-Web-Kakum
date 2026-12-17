package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CabinBookingApiTest {

    @Autowired
    private MockMvc mockMvc;

    private static String body(String checkIn, String checkOut, int guests) {
        return """
                {"checkIn":"%s","checkOut":"%s","guests":%d,
                 "guestName":"Nana Asante","phone":"0277001122"}
                """.formatted(checkIn, checkOut, guests);
    }

    private ResultActions book(long cabinId, String key, String json) throws Exception {
        var request = post("/api/cabins/" + cabinId + "/bookings")
                .contentType(MediaType.APPLICATION_JSON).content(json);
        if (key != null) {
            request = request.header("Idempotency-Key", key);
        }
        return mockMvc.perform(request);
    }

    @Test
    void createsABooking() throws Exception {
        book(3, "key-1", body("2027-01-08", "2027-01-11", 5))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bookings/3")))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.nightlyRate").value(1200.00))
                .andExpect(jsonPath("$.totalPrice").value(3600.00));
    }

    @Test
    void theNewBookingCanBeReadWithTheExistingEndpoint() throws Exception {
        book(3, "key-1", body("2027-01-08", "2027-01-11", 5)).andExpect(status().isCreated());

        mockMvc.perform(get("/api/bookings/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cabinId").value(3))
                .andExpect(jsonPath("$.totalPrice").value(3600.00));
    }

    @Test
    void refusesOverlappingDatesWith409() throws Exception {
        // Cabin 2 is already booked 20 to 23 Dec 2026
        book(2, "key-1", body("2026-12-21", "2026-12-22", 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CABIN_UNAVAILABLE"));
    }

    @Test
    void allowsArrivingOnTheDayAnotherGuestLeaves() throws Exception {
        book(2, "key-1", body("2026-12-23", "2026-12-25", 2))
                .andExpect(status().isCreated());
    }

    @Test
    void unknownCabinReturns404() throws Exception {
        book(99, "key-1", body("2027-01-08", "2027-01-11", 2))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingKeyReturns400() throws Exception {
        book(3, null, body("2027-01-08", "2027-01-11", 2))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidBodyReturns400WithFieldDetail() throws Exception {
        String bad = """
                {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":0,
                 "guestName":"","phone":"0277001122"}
                """;
        book(3, "key-1", bad)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.guests").exists())
                .andExpect(jsonPath("$.fields.guestName").exists());
    }

    @Test
    void checkOutBeforeCheckInReturns400() throws Exception {
        book(3, "key-1", body("2027-01-11", "2027-01-08", 2))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reusingAKeyForADifferentRequestReturns409WithItsOwnCode() throws Exception {
        book(3, "key-1", body("2027-01-08", "2027-01-11", 2)).andExpect(status().isCreated());

        book(3, "key-1", body("2027-02-01", "2027-02-03", 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }
}