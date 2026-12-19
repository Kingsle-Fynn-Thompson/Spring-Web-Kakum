package com.kakum.lodge.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(Instant timestamp, int status, String error, String message,
                       Map<String, String> fields,
                       @Schema(description = "Machine-readable reason, present on some 409 responses",
                               allowableValues = {"CABIN_UNAVAILABLE", "IDEMPOTENCY_KEY_REUSED"})
                       String code) {}