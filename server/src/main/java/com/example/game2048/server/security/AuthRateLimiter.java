package com.example.game2048.server.security;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class AuthRateLimiter {
    private static final long WINDOW = 60_000_000_000L;
    private final int perAddress;
    private final int global;
    private final int maxAddresses;
    private final LongSupplier ticker;
    private final Map<String, Integer> counts = new HashMap<>();
    private long started;
    private int total;

    public AuthRateLimiter(int perAddress, int global, int maxAddresses) {
        this(perAddress, global, maxAddresses, System::nanoTime);
    }

    AuthRateLimiter(int perAddress, int global, int maxAddresses, LongSupplier ticker) {
        if (perAddress < 1 || global < perAddress || maxAddresses < 1 || maxAddresses > 100_000) {
            throw new IllegalArgumentException("Invalid authentication rate limits");
        }
        this.perAddress = perAddress;
        this.global = global;
        this.maxAddresses = maxAddresses;
        this.ticker = Objects.requireNonNull(ticker);
        this.started = ticker.getAsLong();
    }

    public synchronized long retryAfterSeconds(String address) {
        long now = ticker.getAsLong();
        long elapsed = now - started;
        if (elapsed >= WINDOW) {
            counts.clear();
            total = 0;
            started = now;
            elapsed = 0;
        }
        int count = counts.getOrDefault(address, 0);
        if (total >= global || count >= perAddress ||
                (count == 0 && counts.size() >= maxAddresses)) {
            return Math.max(1, (WINDOW - elapsed + 999_999_999L) / 1_000_000_000L);
        }
        counts.put(address, count + 1);
        total++;
        return 0;
    }
}
