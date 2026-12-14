package com.elakkiya.ratelimiter.web;

import com.elakkiya.ratelimiter.core.RateLimitResult;
import com.elakkiya.ratelimiter.core.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/ratelimit")
public class RateLimitController {

    private final RateLimiter limiter;

    public RateLimitController(RateLimiter limiter) {
        this.limiter = limiter;
    }

    @PostMapping("/check")
    public CheckResponse check(@Valid @RequestBody CheckRequest request) {
        RateLimitResult result = limiter.check(request.key());
        long resetEpochSeconds = RateLimitHeaders.resetEpochSeconds(result);
        return new CheckResponse(
                result.allowed(),
                result.limit(),
                result.remaining(),
                result.retryAfterSeconds(),
                resetEpochSeconds);
    }
}
