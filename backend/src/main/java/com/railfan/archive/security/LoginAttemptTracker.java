package com.railfan.archive.security;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Counts failed logins per key (use "username|ip") and blocks the key for a while.
 * In memory: it resets when the server restarts, which is fine for a single instance.
 */
public class LoginAttemptTracker {

    private record Entry(int count, long firstFailureAt) {}

    private final int maxAttempts;
    private final long windowMillis;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    public LoginAttemptTracker(int maxAttempts, long windowMillis) {
        this(maxAttempts, windowMillis, System::currentTimeMillis);
    }

    public LoginAttemptTracker(int maxAttempts, long windowMillis, LongSupplier clock) {
        this.maxAttempts = maxAttempts;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public boolean isBlocked(String key) {
        Entry e = entries.get(key);
        if (e == null) return false;
        if (clock.getAsLong() - e.firstFailureAt() >= windowMillis) {
            entries.remove(key, e);
            return false;
        }
        return e.count() >= maxAttempts;
    }

    public void recordFailure(String key) {
        long now = clock.getAsLong();
        if (entries.size() > 10_000) {
            entries.values().removeIf(e -> now - e.firstFailureAt() >= windowMillis);
        }
        entries.merge(key, new Entry(1, now), (old, fresh) ->
            now - old.firstFailureAt() >= windowMillis ? fresh : new Entry(old.count() + 1, old.firstFailureAt()));
    }

    public void reset(String key) {
        entries.remove(key);
    }
}
