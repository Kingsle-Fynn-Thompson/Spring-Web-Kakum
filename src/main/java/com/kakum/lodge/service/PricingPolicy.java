package com.kakum.lodge.service;

import com.kakum.lodge.model.Cabin;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface PricingPolicy {

    record Quote(BigDecimal nightlyRate, BigDecimal totalPrice) {}

    Quote quote(Cabin cabin, LocalDate checkIn, LocalDate checkOut);
}