package com.kakum.lodge;

import com.kakum.lodge.dto.CreateBookingRequest;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingStatus;
import com.kakum.lodge.repository.BookingRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BookingDataTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private static final LocalDate IN = LocalDate.of(2027, 1, 8);
    private static final LocalDate OUT = LocalDate.of(2027, 1, 11);

    private static java.util.List<String> invalidFields(CreateBookingRequest r) {
        return validator.validate(r).stream()
                .map(v -> v.getPropertyPath().toString()).distinct().toList();
    }

    @Test
    void aCompleteRequestIsValid() {
        assertThat(invalidFields(new CreateBookingRequest(IN, OUT, 2, "Nana Asante", "0277001122")))
                .isEmpty();
    }

    @Test
    void missingDatesAreRejected() {
        assertThat(invalidFields(new CreateBookingRequest(null, null, 2, "Nana Asante", "0277001122")))
                .containsExactlyInAnyOrder("checkIn", "checkOut");
    }

    @Test
    void zeroGuestsIsRejected() {
        assertThat(invalidFields(new CreateBookingRequest(IN, OUT, 0, "Nana Asante", "0277001122")))
                .containsExactly("guests");
    }

    @Test
    void blankNameAndPhoneAreRejected() {
        assertThat(invalidFields(new CreateBookingRequest(IN, OUT, 2, " ", "")))
                .containsExactlyInAnyOrder("guestName", "phone");
    }

    @Test
    void savingKeepsStatusAndPrice() {
        BookingRepository repo = new BookingRepository();
        Booking saved = repo.save(new Booking(null, 3L, IN, OUT, 2, "Nana Asante", "0277001122",
                BookingStatus.CONFIRMED, new BigDecimal("150.00"), new BigDecimal("450.00")));

        Booking found = repo.findById(saved.getId()).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(found.getNightlyRate()).isEqualByComparingTo("150.00");
        assertThat(found.getTotalPrice()).isEqualByComparingTo("450.00");
    }

    @Test
    void oldStyleBookingsAreConfirmedWithNoPrice() {
        Booking old = new Booking(null, 3L, IN, OUT, 2, "Nana Asante", "0277001122");

        assertThat(old.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(old.getTotalPrice()).isNull();
    }
}