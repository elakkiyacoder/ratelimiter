package com.elakkiya.ratelimiter.core;

public interface RateLimiter {
    RateLimitResult check(String key);
}
