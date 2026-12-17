package com.kakum.lodge.repository;

import com.kakum.lodge.model.Booking;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class BookingEventRepository {

    public enum Type { CREATED, CANCELLED }

    public record Event(Long bookingId, Type type, Instant at, Booking snapshot) {}

    private final List<Event> events = new CopyOnWriteArrayList<>();

    public void append(Long bookingId, Type type, Booking snapshot) {
        events.add(new Event(bookingId, type, Instant.now(), snapshot));
    }

    public List<Event> findByBookingId(Long bookingId) {
        return events.stream().filter(e -> e.bookingId().equals(bookingId)).toList();
    }
}