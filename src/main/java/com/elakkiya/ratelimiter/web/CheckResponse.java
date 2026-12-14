package com.elakkiya.ratelimiter.web;

public record CheckResponse(
        boolean allowed,
        long limit,
        long remaining,
        long retryAfterSeconds,
        long resetEpochSeconds){}
