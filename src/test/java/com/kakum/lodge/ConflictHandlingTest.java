package com.kakum.lodge;

import com.kakum.lodge.exception.ConflictException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConflictHandlingTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void overlapConflictReturns409WithItsCode() {
        var response = handler.conflict(
                new ConflictException("CABIN_UNAVAILABLE", "Cabin 2 is already booked for those dates"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().code()).isEqualTo("CABIN_UNAVAILABLE");
        assertThat(response.getBody().message()).contains("already booked");
    }

    @Test
    void keyReuseConflictCarriesItsOwnCode() {
        var response = handler.conflict(
                new ConflictException("IDEMPOTENCY_KEY_REUSED", "Key already used for a different request"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().code()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
    }

    @Test
    void existingErrorsHaveNoCode() {
        var response = handler.notFound(new NotFoundException("Cabin 99 not found"));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().code()).isNull();
    }
}