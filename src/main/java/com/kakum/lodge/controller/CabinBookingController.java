package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.dto.CreateBookingRequest;
import com.kakum.lodge.service.BookingService;
import com.kakum.lodge.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Cabin bookings", description = "Book a cabin, safely, even when a request is retried")
@RestController
@RequestMapping("/api/cabins/{cabinId}/bookings")
public class CabinBookingController {

    private final BookingService service;

    public CabinBookingController(BookingService service) { this.service = service; }

    @Operation(summary = "Book a cabin (safe to retry)",
            description = "Creates a booking for the cabin and date range. The client sends a unique "
                    + "Idempotency-Key and reuses it on every retry of the same attempt. Dates are "
                    + "half-open: the check-in day counts and the check-out day does not.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Booking created",
                    headers = @Header(name = "Location", description = "URI of the new booking",
                            schema = @Schema(type = "string")),
                    content = @Content(schema = @Schema(implementation = BookingResponse.class))),
            @ApiResponse(responseCode = "200",
                    description = "Replay: the same key was sent with the same request. "
                            + "The original booking is returned and nothing new is created.",
                    headers = {
                            @Header(name = "Location", description = "URI of the original booking",
                                    schema = @Schema(type = "string")),
                            @Header(name = "Idempotent-Replayed", description = "Always true on a replay",
                                    schema = @Schema(type = "string"))},
                    content = @Content(schema = @Schema(implementation = BookingResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Invalid input, check-out not after check-in, or missing Idempotency-Key. "
                            + "Field problems are listed in 'fields'.",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Unknown cabin",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409",
                    description = "code CABIN_UNAVAILABLE: the cabin is already booked for overlapping dates. "
                            + "code IDEMPOTENCY_KEY_REUSED: the key was already used for a different request.",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @PostMapping
    public ResponseEntity<BookingResponse> book(
            @PathVariable Long cabinId,
            @Parameter(description = "A unique value (such as a UUID) for this booking attempt. "
                    + "Reuse it when retrying.", required = true,
                    example = "7c1e2f4a-3b5d-4c6e-8f90-1a2b3c4d5e6f")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateBookingRequest request) {

        BookingService.BookingResult result = service.book(cabinId, idempotencyKey, request);

        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/bookings/{id}").buildAndExpand(result.booking().id()).toUri();

        if (result.replayed()) {
            return ResponseEntity.ok().location(location)
                    .header("Idempotent-Replayed", "true").body(result.booking());
        }
        return ResponseEntity.created(location).body(result.booking());
    }
}