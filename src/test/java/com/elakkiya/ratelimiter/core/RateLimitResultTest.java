package com.elakkiya.ratelimiter.core;

import com.elakkiya.ratelimiter.FakeClock;
import com.elakkiya.ratelimiter.algorithm.InMemoryTokenBucket;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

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

    @Test
    void neverAllowsMoreThanCapacityUnderConcurrency() throws Exception {
        InMemoryTokenBucket limiter = new InMemoryTokenBucket(50, 1, new FakeClock());
        int threads = 100, callsPerThread = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger allowed = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                start.await();
                for (int i = 0; i < callsPerThread; i++) {
                    if (limiter.check("user1").allowed()) allowed.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) f.get();
        pool.shutdown();

        assertEquals(50, allowed.get());   // exactly capacity, never more
    }
}