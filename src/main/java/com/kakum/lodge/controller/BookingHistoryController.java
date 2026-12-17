package com.kakum.lodge.controller;

import com.kakum.lodge.dto.BookingHistoryResponse;
import com.kakum.lodge.service.HistoryService;
import com.kakum.lodge.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Booking history", description = "Reconstruct what happened to a booking")
@RestController
@RequestMapping("/api/bookings/{id}/history")
public class BookingHistoryController {

    private final HistoryService service;

    public BookingHistoryController(HistoryService service) { this.service = service; }

    @Operation(summary = "A booking's history, including after cancellation",
            description = "Returns the current status and the recorded events in order, each with the "
                    + "booking as it was at that moment. Bookings made through the old POST have no "
                    + "CREATED event.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The booking's history",
                    content = @Content(schema = @Schema(implementation = BookingHistoryResponse.class))),
            @ApiResponse(responseCode = "404", description = "The booking never existed",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public BookingHistoryResponse history(@PathVariable Long id) {
        return service.history(id);
    }
}