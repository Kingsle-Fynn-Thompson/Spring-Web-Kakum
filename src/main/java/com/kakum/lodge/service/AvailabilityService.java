package com.kakum.lodge.service;

import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class AvailabilityService {

    private final CabinRepository cabins;
    private final BookingRepository bookings;
    private final PricingPolicy pricing;

    public AvailabilityService(CabinRepository cabins, BookingRepository bookings, PricingPolicy pricing) {
        this.cabins = cabins;
        this.bookings = bookings;
        this.pricing = pricing;
    }

    public AvailabilityResponse check(Long cabinId, String from, String to) {
        Cabin cabin = cabins.findById(cabinId)
                .orElseThrow(() -> new NotFoundException("Cabin " + cabinId + " not found"));
        LocalDate checkIn = parse("from", from);
        LocalDate checkOut = parse("to", to);
        if (!checkOut.isAfter(checkIn)) {
            throw new BadRequestException("'to' must be after 'from'");
        }

        // The same overlap rule the booking flow uses, so the two can never disagree.
        List<Booking> clashes = bookings.findOverlapping(cabinId, checkIn, checkOut);
        List<AvailabilityResponse.DateRange> ranges = clashes.stream()
                .map(b -> new AvailabilityResponse.DateRange(b.getCheckIn(), b.getCheckOut()))
                .toList();

        PricingPolicy.Quote quote = pricing.quote(cabin, checkIn, checkOut);
        return new AvailabilityResponse(cabinId, checkIn, checkOut, clashes.isEmpty(), ranges,
                new AvailabilityResponse.Quote(quote.nightlyRate(), quote.totalPrice()));
    }

    private static LocalDate parse(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("'" + name + "' is required, as a date like 2027-01-08");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("'" + name + "' must be a date like 2027-01-08");
        }
    }
}