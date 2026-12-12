package com.elakkiya.ratelimiter.algorithm;

import com.elakkiya.ratelimiter.core.RateLimitResult;
import com.elakkiya.ratelimiter.core.RateLimiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public class SlidingWindowCounterLimiter implements RateLimiter {

    private static final class Window {
        long start;
        long curr;
        long prev;
    }

    private final long limit;
    private final long windowMs;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public SlidingWindowCounterLimiter(long limit, long windowMs){
        this(limit, windowMs, () -> System.nanoTime() / 1_000_000);
    }

    public SlidingWindowCounterLimiter(long limit, long windowMs, LongSupplier clock){
        if(limit <= 0 || windowMs <= 0) {
            throw new IllegalArgumentException("Limit and windowMs must be > 0");
        }
        this.limit = limit;
        this.windowMs = windowMs;
        this.clock = clock;
    }
    
    @Override
    public RateLimitResult check(String key) {
        Window w = windows.computeIfAbsent(key, k -> new Window());
        synchronized (w) {
            long now = clock.getAsLong();
            long currentStart = now - (now % windowMs);

            // roll the window forward if needed
            if (currentStart != w.start) {
                w.prev = (currentStart - w.start == windowMs) ? w.curr : 0; // gap of 2+ windows => prev is empty
                w.curr = 0;
                w.start = currentStart;
            }

            double weight = 1.0 - (double) (now - w.start) / windowMs;
            double estimated = w.prev * weight + w.curr;

            if (estimated + 1 <= limit) {
                w.curr++;
                long remaining = Math.max(0, (long) Math.floor(limit - (estimated + 1)));
                return RateLimitResult.allowed(limit, remaining);
            }
            return RateLimitResult.rejected(limit, retryAfterMillis(w, now));
        }
    }

    private long retryAfterMillis(Window w, long now) {
        double targetTime;
        if (w.prev > 0 && w.curr + 1 <= limit) {
            double neededWeight = (double) (limit - w.curr - 1) / w.prev;
            targetTime = w.start + (1 - neededWeight) * windowMs;
        } else {
            double neededWeight = (double) (limit - 1) / w.curr;
            targetTime = w.start + windowMs + (1 - neededWeight) * windowMs;
        }
        return Math.max(1, (long) Math.ceil(targetTime - now));
    }
}
