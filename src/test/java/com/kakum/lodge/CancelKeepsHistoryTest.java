package com.kakum.lodge;

import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingStatus;
import com.kakum.lodge.repository.BookingEventRepository;
import com.kakum.lodge.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CancelKeepsHistoryTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BookingRepository bookings;
    @Autowired private BookingEventRepository events;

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
    void deleteStillReturns204AndALaterGetReturns404() throws Exception {
        book("key-1").andExpect(status().isCreated());

        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/bookings/3")).andExpect(status().isNotFound());
    }

    @Test
    void theCancelledBookingIsKeptWithItsPrice() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        Booking kept = bookings.findById(3L).orElseThrow();
        assertThat(kept.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(kept.getTotalPrice()).isEqualByComparingTo("3600.00");
    }

    @Test
    void historyShowsCreatedThenCancelled() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        var history = events.findByBookingId(3L);
        assertThat(history).extracting(BookingEventRepository.Event::type)
                .containsExactly(BookingEventRepository.Type.CREATED, BookingEventRepository.Type.CANCELLED);
        assertThat(history.get(0).snapshot().getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(history.get(1).snapshot().getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void aCancelledBookingIsHiddenFromTheList() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/bookings")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void aCancelledBookingNoLongerBlocksItsDates() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        book("key-2").andExpect(status().isCreated());
    }

    @Test
    void cancellingTwiceReturns404TheSecondTime() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNotFound());
    }

    @Test
    void aRetryAfterCancellationReplaysTheOriginalBookingAsCancelled() throws Exception {
        book("key-1").andExpect(status().isCreated());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        book("key-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(bookings.findByCabinId(3L)).hasSize(1);
    }

    @Test
    void anUpdateKeepsThePriceOfABookingMadeThroughTheNewEndpoint() throws Exception {
        book("key-1").andExpect(status().isCreated());

        mockMvc.perform(put("/api/bookings/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cabinId":3,"checkIn":"2027-01-08","checkOut":"2027-01-11",
                                 "guests":4,"guestName":"Nana Asante","phone":"0277001122"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guests").value(4))
                .andExpect(jsonPath("$.totalPrice").value(3600.00));
    }
}