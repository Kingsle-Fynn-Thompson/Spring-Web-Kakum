package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingHistoryApiTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String CABIN_3_JANUARY = """
            {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;

    private ResultActions book(String key) throws Exception {
        return mockMvc.perform(post("/api/cabins/3/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", key)
                .content(CABIN_3_JANUARY));
    }

    @Test
    void historyShowsCreatedThenCancelledInOrder() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/bookings/3/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(3))
                .andExpect(jsonPath("$.currentStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.events.length()").value(2))
                .andExpect(jsonPath("$.events[0].type").value("CREATED"))
                .andExpect(jsonPath("$.events[0].booking.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.events[0].booking.totalPrice").value(3600.00))
                .andExpect(jsonPath("$.events[1].type").value("CANCELLED"))
                .andExpect(jsonPath("$.events[1].booking.status").value("CANCELLED"));
    }

    @Test
    void aLiveBookingShowsItsCreation() throws Exception {
        book("key-1").andExpect(status().isCreated());

        mockMvc.perform(get("/api/bookings/3/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].type").value("CREATED"));
    }

    @Test
    void historyIsStillReadableAfterTheBookingIsGoneFromNormalReads() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/bookings/3")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/bookings/3/history")).andExpect(status().isOk());
    }

    @Test
    void aRetryDoesNotAddAnEvent() throws Exception {
        book("key-1").andExpect(status().isCreated());
        book("key-1").andExpect(status().isOk());
        book("key-1").andExpect(status().isOk());

        mockMvc.perform(get("/api/bookings/3/history"))
                .andExpect(jsonPath("$.events.length()").value(1));
    }

    @Test
    void anUnknownBookingReturns404() throws Exception {
        mockMvc.perform(get("/api/bookings/99/history"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aSeededBookingHasNoEventsYet() throws Exception {
        mockMvc.perform(get("/api/bookings/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.events.length()").value(0));
    }

    @Test
    void theSpecDocumentsTheHistoryEndpoint() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/bookings/{id}/history'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/bookings/{id}/history'].get.responses['404']").exists());
    }
}