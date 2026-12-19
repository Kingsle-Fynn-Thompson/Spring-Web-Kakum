package com.kakum.lodge.repository;

import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers each Idempotency-Key with its request fingerprint and booking id.
 * Retention decision: kept in memory for the life of the process, with no expiry, because
 * this lab has no database or clock policy. A real deployment would persist keys and expire
 * them (for example after 24 hours).
 */

@Repository
public class IdempotencyRepository {

    public record Entry(String fingerprint, Long bookingId) {}

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public Optional<Entry> find(String key) {
        return Optional.ofNullable(entries.get(key));
    }

    public void save(String key, Entry entry) {
        entries.put(key, entry);
    }
}