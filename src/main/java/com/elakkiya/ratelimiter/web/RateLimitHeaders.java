package com.elakkiya.ratelimiter.web;

import com.elakkiya.ratelimiter.core.RateLimitResult;

public class RateLimitHeaders {
    private RateLimitHeaders() {}

    static long resetEpochSeconds(RateLimitResult result){
        long resetMillis = System.currentTimeMillis() + result.retryAfterMillis();
        return (resetMillis + 999) / 1000;
    }
}
