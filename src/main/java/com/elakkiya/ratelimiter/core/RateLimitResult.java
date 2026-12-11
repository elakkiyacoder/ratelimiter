package com.elakkiya.ratelimiter.core;

public record RateLimitResult(
        boolean allowed,
        long limit,
        long remaining,
        long retryAfterMillis) {

    public static RateLimitResult allowed(long limit,long remaining){
        return new RateLimitResult(true, limit,remaining, 0);
    }

    public static RateLimitResult rejected(long limit,long retryAfterMillis){
        return new RateLimitResult(false,limit,0,retryAfterMillis);
    }

    public long retryAfterSeconds(){
        return (retryAfterMillis + 999) / 1000;
    }
}
