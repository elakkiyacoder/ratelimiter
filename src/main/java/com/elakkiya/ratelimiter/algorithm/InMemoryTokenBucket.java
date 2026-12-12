package com.elakkiya.ratelimiter.algorithm;

import com.elakkiya.ratelimiter.core.RateLimitResult;
import com.elakkiya.ratelimiter.core.RateLimiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public class InMemoryTokenBucket implements RateLimiter {

    private static final class Bucket{
        double tokens;
        long lastRefillMillis;
        Bucket(double tokens, long now){
            this.tokens = tokens;
            this.lastRefillMillis = now;
        }
    }

    private final long capacity;
    private final double refillPerSecond;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String,Bucket> buckets = new ConcurrentHashMap<>();

    public InMemoryTokenBucket(long capacity, double refillPerSecond){
        this(capacity, refillPerSecond, () -> System.nanoTime() / 1_000_000);
    }

    public InMemoryTokenBucket(long capacity, double refillPerSecond, LongSupplier clock){
        if(capacity <= 0 || refillPerSecond <= 0) {
            throw new IllegalArgumentException("capacity and refillPerSecond must be >0");
        }
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.clock = clock;
    }

    @Override
    public RateLimitResult check(String key) {
        Bucket b = buckets.computeIfAbsent(key, k -> new Bucket(capacity, clock.getAsLong()));
        synchronized (b) {
            long now = clock.getAsLong();
            double elapsedSec = Math.max(0,now - b.lastRefillMillis) / 1000.0;
            b.tokens = Math.min(capacity, b.tokens + elapsedSec * refillPerSecond);
            b.lastRefillMillis = now;

            if(b.tokens >= 1){
                b.tokens -= 1;
                return RateLimitResult.allowed(capacity, (long) Math.floor(b.tokens));
            }
            long waitMs = (long) Math.ceil((1 - b.tokens) / refillPerSecond * 1000);
            return RateLimitResult.rejected(capacity, waitMs);
        }
    }
}
