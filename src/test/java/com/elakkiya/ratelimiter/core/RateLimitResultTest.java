package com.elakkiya.ratelimiter.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitResultTest {

    @Test
    void allowedResultHasNoRetryDelay() {
        RateLimitResult r = RateLimitResult.allowed(10, 9);
        assertTrue(r.allowed());
        assertEquals(9, r.remaining());
        assertEquals(0, r.retryAfterMillis());
    }

    @Test
    void rejectedResultHasZeroRemaining() {
        RateLimitResult r = RateLimitResult.rejected(10, 1500);
        assertFalse(r.allowed());
        assertEquals(0, r.remaining());
    }

    @Test
    void retryAfterSecondsRoundsUp() {
        assertEquals(2, RateLimitResult.rejected(10, 1001).retryAfterSeconds());
        assertEquals(1, RateLimitResult.rejected(10, 1000).retryAfterSeconds());
        assertEquals(1, RateLimitResult.rejected(10, 1).retryAfterSeconds());
    }
}