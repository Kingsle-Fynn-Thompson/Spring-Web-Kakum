package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Booking {
    private final Long id;
    private final Long cabinId;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int guests;
    private final String guestName;
    private final String phone;
    private final BookingStatus status;
    private final BigDecimal nightlyRate;
    private final BigDecimal totalPrice;

    // The original constructor, kept so existing code and tests still compile.
    public Booking(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                   int guests, String guestName, String phone) {
        this(id, cabinId, checkIn, checkOut, guests, guestName, phone,
                BookingStatus.CONFIRMED, null, null);
    }

    public Booking(Long id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                   int guests, String guestName, String phone,
                   BookingStatus status, BigDecimal nightlyRate, BigDecimal totalPrice) {
        this.id = id;
        this.cabinId = cabinId;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.guestName = guestName;
        this.phone = phone;
        this.status = status;
        this.nightlyRate = nightlyRate;
        this.totalPrice = totalPrice;
    }

    public Long getId() { return id; }
    public Long getCabinId() { return cabinId; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public int getGuests() { return guests; }
    public String getGuestName() { return guestName; }
    public String getPhone() { return phone; }
    public BookingStatus getStatus() { return status; }
    public BigDecimal getNightlyRate() { return nightlyRate; }
    public BigDecimal getTotalPrice() { return totalPrice; }
}