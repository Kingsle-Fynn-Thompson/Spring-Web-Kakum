package com.kakum.lodge.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.kakum.lodge.model.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BookingResponse(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                              int guests, String guestName, String phone,
                              BookingStatus status, BigDecimal nightlyRate, BigDecimal totalPrice) {
}