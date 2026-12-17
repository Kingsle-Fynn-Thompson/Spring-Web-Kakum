package com.kakum.lodge;

import com.kakum.lodge.repository.BookingRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BookingOverlapTest {

    // Seeded data: cabin 2 is booked 20 Dec to 23 Dec 2026
    private final BookingRepository repo = new BookingRepository();

    private static LocalDate dec(int day) { return LocalDate.of(2026, 12, day); }

    @Test
    void datesInsideAnExistingBookingOverlap() {
        assertThat(repo.findOverlapping(2L, dec(21), dec(22))).hasSize(1);
    }

    @Test
    void partialOverlapAtTheEndOverlaps() {
        assertThat(repo.findOverlapping(2L, dec(22), dec(24))).hasSize(1);
    }

    @Test
    void partialOverlapAtTheStartOverlaps() {
        assertThat(repo.findOverlapping(2L, dec(18), dec(21))).hasSize(1);
    }

    @Test
    void datesThatContainAnExistingBookingOverlap() {
        assertThat(repo.findOverlapping(2L, dec(19), dec(25))).hasSize(1);
    }

    @Test
    void identicalDatesOverlap() {
        assertThat(repo.findOverlapping(2L, dec(20), dec(23))).hasSize(1);
    }

    @Test
    void arrivingOnTheDayAnotherGuestLeavesIsAllowed() {
        assertThat(repo.findOverlapping(2L, dec(23), dec(25))).isEmpty();
    }

    @Test
    void leavingOnTheDayAnotherGuestArrivesIsAllowed() {
        assertThat(repo.findOverlapping(2L, dec(18), dec(20))).isEmpty();
    }

    @Test
    void aDifferentCabinIsNotAffected() {
        assertThat(repo.findOverlapping(3L, dec(20), dec(23))).isEmpty();
    }
}