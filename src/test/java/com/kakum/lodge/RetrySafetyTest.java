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
class RetrySafetyTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String CABIN_3_JANUARY = """
            {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;

    // Cabin 2 is already booked 20 to 23 Dec 2026 (seeded booking 1)
    private static final String CABIN_2_CLASH = """
            {"checkIn":"2026-12-21","checkOut":"2026-12-22","guests":2,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;

    private ResultActions book(long cabinId, String key, String json) throws Exception {
        return mockMvc.perform(post("/api/cabins/" + cabinId + "/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", key)
                .content(json));
    }

    @Test
    void sameKeyTwiceReturns200WithTheOriginalBooking() throws Exception {
        book(3, "key-1", CABIN_3_JANUARY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3));

        book(3, "key-1", CABIN_3_JANUARY)
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(header().string("Location", endsWith("/api/bookings/3")))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.totalPrice").value(3600.00));
    }

    @Test
    void aRetryDoesNotCreateAnotherBooking() throws Exception {
        book(3, "key-1", CABIN_3_JANUARY).andExpect(status().isCreated());
        book(3, "key-1", CABIN_3_JANUARY).andExpect(status().isOk());
        book(3, "key-1", CABIN_3_JANUARY).andExpect(status().isOk());

        // 2 seeded bookings plus exactly one new one
        mockMvc.perform(get("/api/bookings"))
                .andExpect(jsonPath("$.length()").value(3));
        mockMvc.perform(get("/api/bookings/4"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aDifferentGuestWantingTheSameDatesIsRefused() throws Exception {
        book(3, "key-1", CABIN_3_JANUARY).andExpect(status().isCreated());

        book(3, "key-2", CABIN_3_JANUARY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CABIN_UNAVAILABLE"));

        mockMvc.perform(get("/api/bookings"))
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void aRefusedRequestCreatesNothingAndIsRefusedAgainOnRetry() throws Exception {
        book(2, "key-1", CABIN_2_CLASH).andExpect(status().isConflict());
        book(2, "key-1", CABIN_2_CLASH).andExpect(status().isConflict());

        mockMvc.perform(get("/api/bookings"))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void aFailedAttemptDoesNotConsumeTheKey() throws Exception {
        book(2, "key-1", CABIN_2_CLASH).andExpect(status().isConflict());

        // The dates are freed up (seeded booking 1 is deleted)
        mockMvc.perform(delete("/api/bookings/1")).andExpect(status().isNoContent());

        // The same key now succeeds, because the first attempt created nothing
        book(2, "key-1", CABIN_2_CLASH).andExpect(status().isCreated());
    }
}