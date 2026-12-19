package com.kakum.lodge.controller;

import com.kakum.lodge.dto.ApiError;
import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Cabin availability", description = "Check dates and price before booking")
@RestController
@RequestMapping("/api/cabins/{cabinId}/availability")
public class AvailabilityController {

    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) { this.service = service; }

    @Operation(summary = "Is the cabin free for these dates, and what would it cost?",
            description = "Uses the same overlap rule as booking. Booked ranges show dates only. "
                    + "The answer can go stale, so booking can still return 409.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Availability and price quote",
                    content = @Content(schema = @Schema(implementation = AvailabilityResponse.class))),
            @ApiResponse(responseCode = "400", description = "Missing, badly formatted or backwards dates",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Unknown cabin",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    @GetMapping
    public AvailabilityResponse check(
            @PathVariable Long cabinId,
            @Parameter(description = "Check-in date, like 2027-01-08", example = "2027-01-08")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Check-out date, like 2027-01-11", example = "2027-01-11")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.check(cabinId, from, to);
    }
}