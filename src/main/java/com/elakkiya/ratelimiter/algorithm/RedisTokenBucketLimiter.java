package com.elakkiya.ratelimiter.algorithm;

import com.elakkiya.ratelimiter.core.RateLimitResult;
import com.elakkiya.ratelimiter.core.RateLimiter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

public class RedisTokenBucketLimiter implements RateLimiter {

    private static final String KEY_PREFIX = "rl:tb:";

    private final StringRedisTemplate redis;
    private final long capacity;
    private final double refillPerSecond;
    private final DefaultRedisScript<List> script;

    public RedisTokenBucketLimiter(StringRedisTemplate redis, long capacity, double refillPerSecond) {
        if (capacity <= 0 || refillPerSecond <= 0) {
            throw new IllegalArgumentException("capacity and refillPerSecond must be > 0");
        }
        this.redis = redis;
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.script.setResultType(List.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public RateLimitResult check(String key) {
        List<Long> r = (List<Long>) redis.execute(
                script,
                List.of(KEY_PREFIX + key),
                String.valueOf(capacity),
                String.valueOf(refillPerSecond));

        if (r == null || r.size() != 3) {
            throw new IllegalStateException("Unexpected script result: " + r);
        }
        return r.get(0) == 1
                ? RateLimitResult.allowed(capacity, r.get(1))
                : RateLimitResult.rejected(capacity, r.get(2));
    }
}