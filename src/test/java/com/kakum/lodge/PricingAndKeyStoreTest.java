package com.kakum.lodge;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.repository.IdempotencyRepository;
import com.kakum.lodge.repository.IdempotencyRepository.Entry;
import com.kakum.lodge.service.FlatRatePricingPolicy;
import com.kakum.lodge.service.PricingPolicy.Quote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PricingAndKeyStoreTest {

    private final Cabin forestFamily = new Cabin(3L, "Forest Family", 6, new BigDecimal("1200.00"));
    private final FlatRatePricingPolicy pricing = new FlatRatePricingPolicy();

    @Test
    void threeNightsCostThreeTimesTheNightlyRate() {
        Quote quote = pricing.quote(forestFamily, LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 11));

        assertThat(quote.nightlyRate()).isEqualByComparingTo("1200.00");
        assertThat(quote.totalPrice()).isEqualByComparingTo("3600.00");
    }

    @Test
    void oneNightCostsOneNightlyRate() {
        Quote quote = pricing.quote(forestFamily, LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 9));

        assertThat(quote.totalPrice()).isEqualByComparingTo("1200.00");
    }

    @Test
    void anUnknownKeyIsNotFound() {
        assertThat(new IdempotencyRepository().find("never-used")).isEmpty();
    }

    @Test
    void aSavedKeyIsFoundWithItsFingerprintAndBookingId() {
        IdempotencyRepository keys = new IdempotencyRepository();
        keys.save("key-1", new Entry("fingerprint-a", 7L));

        Entry found = keys.find("key-1").orElseThrow();
        assertThat(found.fingerprint()).isEqualTo("fingerprint-a");
        assertThat(found.bookingId()).isEqualTo(7L);
    }

    @Test
    void differentKeysAreKeptSeparate() {
        IdempotencyRepository keys = new IdempotencyRepository();
        keys.save("key-1", new Entry("fingerprint-a", 7L));
        keys.save("key-2", new Entry("fingerprint-b", 8L));

        assertThat(keys.find("key-1").orElseThrow().bookingId()).isEqualTo(7L);
        assertThat(keys.find("key-2").orElseThrow().bookingId()).isEqualTo(8L);
    }
}