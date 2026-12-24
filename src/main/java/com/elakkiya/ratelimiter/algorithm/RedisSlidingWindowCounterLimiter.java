package com.elakkiya.ratelimiter.algorithm;

import com.elakkiya.ratelimiter.core.RateLimitResult;
import com.elakkiya.ratelimiter.core.RateLimiter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

public class RedisSlidingWindowCounterLimiter implements RateLimiter {

    private static final String KEY_PREFIX = "rl:sw:";

    private final StringRedisTemplate redis;
    private final long limit;
    private final long windowMs;
    private final DefaultRedisScript<List> script;

    public RedisSlidingWindowCounterLimiter(StringRedisTemplate redis, long limit, long windowMs) {
        if (limit <= 0 || windowMs <= 0) {
            throw new IllegalArgumentException("limit and windowMs must be > 0");
        }
        this.redis = redis;
        this.limit = limit;
        this.windowMs = windowMs;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/sliding_window_counter.lua"));
        this.script.setResultType(List.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public RateLimitResult check(String key) {
        List<Long> r = (List<Long>) redis.execute(
                script,
                List.of(KEY_PREFIX + key),
                String.valueOf(limit),
                String.valueOf(windowMs));

        if (r == null || r.size() != 3) {
            throw new IllegalStateException("Unexpected script result: " + r);
        }
        return r.get(0) == 1
                ? RateLimitResult.allowed(limit, r.get(1))
                : RateLimitResult.rejected(limit, r.get(2));
    }
}