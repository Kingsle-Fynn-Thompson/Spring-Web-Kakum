package com.kakum.lodge.service;

import com.kakum.lodge.model.Cabin;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class FlatRatePricingPolicy implements PricingPolicy {

    @Override
    public Quote quote(Cabin cabin, LocalDate checkIn, LocalDate checkOut) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal total = cabin.getNightlyRate().multiply(BigDecimal.valueOf(nights));
        return new Quote(cabin.getNightlyRate(), total);
    }
}