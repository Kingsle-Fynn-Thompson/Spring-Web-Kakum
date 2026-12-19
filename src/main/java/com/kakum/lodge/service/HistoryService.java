package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingHistoryResponse;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.repository.BookingEventRepository;
import com.kakum.lodge.repository.BookingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HistoryService {

    private final BookingRepository bookings;
    private final BookingEventRepository events;

    public HistoryService(BookingRepository bookings, BookingEventRepository events) {
        this.bookings = bookings;
        this.events = events;
    }

    public BookingHistoryResponse history(Long bookingId) {
        // Unlike the normal lookup, this also finds cancelled bookings.
        Booking current = bookings.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking " + bookingId + " not found"));

        List<BookingHistoryResponse.Event> list = events.findByBookingId(bookingId).stream()
                .map(e -> new BookingHistoryResponse.Event(
                        e.type().name(), e.at(), BookingResponse.from(e.snapshot())))
                .toList();

        return new BookingHistoryResponse(bookingId, current.getStatus(), list);
    }
}