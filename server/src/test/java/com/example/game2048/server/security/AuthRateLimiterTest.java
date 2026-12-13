package com.example.game2048.server.security;

import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

class AuthRateLimiterTest {
    private final AtomicLong time = new AtomicLong();

    @Test void limitsOneAddressAndAllowsAnother() {
        var limiter = new AuthRateLimiter(2, 10, 10, time::get);
        assertEquals(0, limiter.retryAfterSeconds("a"));
        assertEquals(0, limiter.retryAfterSeconds("a"));
        assertEquals(60, limiter.retryAfterSeconds("a"));
        assertEquals(0, limiter.retryAfterSeconds("b"));
    }

    @Test void resetsAfterWindowAndRoundsRetryUp() {
        var limiter = new AuthRateLimiter(1, 10, 10, time::get);
        assertEquals(0, limiter.retryAfterSeconds("a"));
        time.set(59_900_000_000L);
        assertEquals(1, limiter.retryAfterSeconds("a"));
        time.set(60_000_000_000L);
        assertEquals(0, limiter.retryAfterSeconds("a"));
    }

    @Test void enforcesGlobalLimit() {
        var limiter = new AuthRateLimiter(2, 3, 10, time::get);
        assertEquals(0, limiter.retryAfterSeconds("a"));
        assertEquals(0, limiter.retryAfterSeconds("b"));
        assertEquals(0, limiter.retryAfterSeconds("c"));
        assertEquals(60, limiter.retryAfterSeconds("d"));
    }

    @Test void boundsMemoryWithoutEvictingActiveAddresses() {
        var limiter = new AuthRateLimiter(2, 10, 1, time::get);
        assertEquals(0, limiter.retryAfterSeconds("a"));
        assertEquals(60, limiter.retryAfterSeconds("b"));
        assertEquals(0, limiter.retryAfterSeconds("a"));
        assertEquals(60, limiter.retryAfterSeconds("a"));
    }

    @Test void parallelCallsCannotExceedLimit() {
        var limiter = new AuthRateLimiter(10, 100, 100, time::get);
        assertEquals(10, IntStream.range(0, 100).parallel()
                .filter(i -> limiter.retryAfterSeconds("a") == 0).count());
    }

    @Test void rejectsInvalidLimits() {
        assertThrows(IllegalArgumentException.class, () -> new AuthRateLimiter(0, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new AuthRateLimiter(11, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new AuthRateLimiter(1, 10, 0));
    }
}
