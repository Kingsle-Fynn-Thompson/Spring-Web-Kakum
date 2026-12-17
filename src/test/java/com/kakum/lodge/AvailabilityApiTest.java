package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AvailabilityApiTest {

    @Autowired
    private MockMvc mockMvc;

    private String availability(long cabinId, String from, String to) throws Exception {
        return mockMvc.perform(get("/api/cabins/" + cabinId + "/availability")
                        .param("from", from).param("to", to))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void aFreeRangeIsAvailableAndPriced() throws Exception {
        mockMvc.perform(get("/api/cabins/3/availability").param("from", "2027-01-08").param("to", "2027-01-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.bookedRanges.length()").value(0))
                .andExpect(jsonPath("$.quote.totalPrice").value(3600.00));
    }

    @Test
    void aClashingRangeIsUnavailableAndShowsOnlyDates() throws Exception {
        // Cabin 2 is booked 20 to 23 Dec 2026
        mockMvc.perform(get("/api/cabins/2/availability").param("from", "2026-12-21").param("to", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.bookedRanges[0].checkIn").value("2026-12-20"))
                .andExpect(jsonPath("$.bookedRanges[0].checkOut").value("2026-12-23"))
                .andExpect(jsonPath("$.bookedRanges[0].guestName").doesNotExist());
    }

    @Test
    void arrivingOnTheDayAnotherGuestLeavesIsAvailable() throws Exception {
        mockMvc.perform(get("/api/cabins/2/availability").param("from", "2026-12-23").param("to", "2026-12-25"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void aCancelledBookingFreesItsDates() throws Exception {
        mockMvc.perform(delete("/api/bookings/1")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/cabins/2/availability").param("from", "2026-12-21").param("to", "2026-12-22"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void unknownCabinReturns404() throws Exception {
        mockMvc.perform(get("/api/cabins/99/availability").param("from", "2027-01-08").param("to", "2027-01-11"))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingDateReturns400() throws Exception {
        mockMvc.perform(get("/api/cabins/3/availability").param("to", "2027-01-11"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void backwardsRangeReturns400() throws Exception {
        mockMvc.perform(get("/api/cabins/3/availability").param("from", "2027-01-11").param("to", "2027-01-08"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void badDateFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/cabins/3/availability").param("from", "next friday").param("to", "2027-01-11"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    // The promise: if availability says free, booking succeeds; if it says taken, booking returns 409.
    @ParameterizedTest
    @CsvSource({
            "2026-12-21, 2026-12-22",
            "2026-12-23, 2026-12-25",
            "2026-12-18, 2026-12-20",
            "2026-12-19, 2026-12-25",
            "2026-12-22, 2026-12-24"
    })
    void availabilityAgreesWithBooking(String from, String to) throws Exception {
        boolean available = availability(2, from, to).contains("\"available\":true");

        String body = """
                {"checkIn":"%s","checkOut":"%s","guests":2,
                 "guestName":"Nana Asante","phone":"0277001122"}
                """.formatted(from, to);

        mockMvc.perform(post("/api/cabins/2/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "consistency-check")
                        .content(body))
                .andExpect(status().is(available ? 201 : 409));
    }
}