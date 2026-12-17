package com.kakum.lodge.dto;

import com.kakum.lodge.model.BookingStatus;

import java.time.Instant;
import java.util.List;

public record BookingHistoryResponse(Long bookingId, BookingStatus currentStatus, List<Event> events) {

    public record Event(String type, Instant at, BookingResponse booking) {}
}