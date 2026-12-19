package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ErrorShapeTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void malformedJsonReturns400InTheStandardShape() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ this is not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void aNonNumericIdReturns400InTheStandardShape() throws Exception {
        mockMvc.perform(get("/api/bookings/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("'id'")));
    }

    @Test
    void aBadDateIsReportedBeforeAnUnknownCabin() throws Exception {
        mockMvc.perform(get("/api/cabins/99/availability")
                        .param("from", "next friday").param("to", "2027-01-11"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anInvalidPhoneIsRejectedWithFieldDetail() throws Exception {
        String body = """
                {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,
                 "guestName":"Nana Asante","phone":"abc"}
                """;
        mockMvc.perform(post("/api/cabins/3/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "key-1")
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.phone").exists());
    }
}