package com.kakum.lodge.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(Long cabinId, LocalDate from, LocalDate to, boolean available,
                                   List<DateRange> bookedRanges, Quote quote) {

    public record DateRange(LocalDate checkIn, LocalDate checkOut) {}

    public record Quote(BigDecimal nightlyRate, BigDecimal totalPrice) {}
}