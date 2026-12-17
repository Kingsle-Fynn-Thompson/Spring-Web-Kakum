package com.kakum.lodge.repository;

import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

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