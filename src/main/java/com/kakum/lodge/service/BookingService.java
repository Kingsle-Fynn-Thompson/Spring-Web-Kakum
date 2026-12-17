package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.dto.CreateBookingRequest;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.ConflictException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingStatus;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.repository.BookingEventRepository;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.repository.IdempotencyRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    public record BookingResult(BookingResponse booking, boolean replayed) {}

    private final BookingRepository bookings;
    private final CabinRepository cabins;
    private final IdempotencyRepository idempotencyKeys;
    private final BookingEventRepository events;
    private final PricingPolicy pricing;

    // One lock around "check, then save", so two requests cannot both pass the overlap check.
    private final Object bookingLock = new Object();

    public BookingService(BookingRepository bookings, CabinRepository cabins,
                          IdempotencyRepository idempotencyKeys, BookingEventRepository events,
                          PricingPolicy pricing) {
        this.bookings = bookings;
        this.cabins = cabins;
        this.idempotencyKeys = idempotencyKeys;
        this.events = events;
        this.pricing = pricing;
    }

    public List<BookingResponse> list(Long cabinId) {
        List<Booking> found = cabinId == null ? bookings.findAll() : bookings.findByCabinId(cabinId);
        return found.stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .map(BookingService::toResponse).toList();
    }

    public BookingResponse get(Long id) { return toResponse(find(id)); }

    public BookingResponse create(BookingRequest r) {
        checkRequest(r);
        Booking saved = bookings.save(new Booking(null, r.cabinId(), r.checkIn(), r.checkOut(),
                r.guests(), r.guestName(), r.phone()));
        return toResponse(saved);
    }

    // The retry-safe booking flow.
    public BookingResult book(Long cabinId, String idempotencyKey, CreateBookingRequest r) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("The Idempotency-Key header is required");
        }
        String fingerprint = fingerprint(cabinId, r);

        synchronized (bookingLock) {
            Optional<IdempotencyRepository.Entry> seen = idempotencyKeys.find(idempotencyKey);
            if (seen.isPresent()) {
                if (!seen.get().fingerprint().equals(fingerprint)) {
                    throw new ConflictException("IDEMPOTENCY_KEY_REUSED",
                            "This Idempotency-Key was already used for a different request");
                }
                // Replay what happened, even if the booking was cancelled since.
                Booking original = bookings.findById(seen.get().bookingId())
                        .orElseThrow(() -> new NotFoundException("Booking not found"));
                return new BookingResult(toResponse(original), true);
            }

            Cabin cabin = cabins.findById(cabinId)
                    .orElseThrow(() -> new NotFoundException("Cabin " + cabinId + " not found"));
            if (!r.checkOut().isAfter(r.checkIn())) {
                throw new BadRequestException("Check-out must be after check-in");
            }
            if (!bookings.findOverlapping(cabinId, r.checkIn(), r.checkOut()).isEmpty()) {
                throw new ConflictException("CABIN_UNAVAILABLE",
                        "Cabin " + cabinId + " is already booked for those dates");
            }

            PricingPolicy.Quote quote = pricing.quote(cabin, r.checkIn(), r.checkOut());
            Booking saved = bookings.save(new Booking(null, cabinId, r.checkIn(), r.checkOut(),
                    r.guests(), r.guestName(), r.phone(),
                    BookingStatus.CONFIRMED, quote.nightlyRate(), quote.totalPrice()));
            events.append(saved.getId(), BookingEventRepository.Type.CREATED, saved);
            idempotencyKeys.save(idempotencyKey,
                    new IdempotencyRepository.Entry(fingerprint, saved.getId()));
            return new BookingResult(toResponse(saved), false);
        }
    }

    public BookingResponse update(Long id, BookingRequest r) {
        Booking existing = find(id);
        checkRequest(r);
        // Keeps the status and the price the booking was made at.
        Booking saved = bookings.save(new Booking(id, r.cabinId(), r.checkIn(), r.checkOut(),
                r.guests(), r.guestName(), r.phone(),
                existing.getStatus(), existing.getNightlyRate(), existing.getTotalPrice()));
        return toResponse(saved);
    }

    // "Delete" now cancels: the record and its price are kept, and the event is logged.
    public void delete(Long id) {
        synchronized (bookingLock) {
            Booking existing = find(id);
            Booking cancelled = bookings.save(new Booking(existing.getId(), existing.getCabinId(),
                    existing.getCheckIn(), existing.getCheckOut(), existing.getGuests(),
                    existing.getGuestName(), existing.getPhone(),
                    BookingStatus.CANCELLED, existing.getNightlyRate(), existing.getTotalPrice()));
            events.append(id, BookingEventRepository.Type.CANCELLED, cancelled);
        }
    }

    private static String fingerprint(Long cabinId, CreateBookingRequest r) {
        return String.join("|", String.valueOf(cabinId), String.valueOf(r.checkIn()),
                String.valueOf(r.checkOut()), String.valueOf(r.guests()), r.guestName(), r.phone());
    }

    private void checkRequest(BookingRequest r) {
        if (!cabins.existsById(r.cabinId())) {
            throw new NotFoundException("Cabin " + r.cabinId() + " not found");
        }
        if (!r.checkOut().isAfter(r.checkIn())) {
            throw new BadRequestException("Check-out must be after check-in");
        }
    }

    // A cancelled booking is treated as gone for readers, exactly as after the old hard delete.
    private Booking find(Long id) {
        return bookings.findById(id)
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    static BookingResponse toResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getCabinId(), b.getCheckIn(), b.getCheckOut(),
                b.getGuests(), b.getGuestName(), b.getPhone(),
                b.getStatus(), b.getNightlyRate(), b.getTotalPrice());
    }
}