package com.elakkiya.ratelimiter.config;

import com.elakkiya.ratelimiter.algorithm.InMemoryTokenBucket;
import com.elakkiya.ratelimiter.algorithm.RedisTokenBucketLimiter;
import com.elakkiya.ratelimiter.algorithm.SlidingWindowCounterLimiter;
import com.elakkiya.ratelimiter.core.RateLimiter;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class RateLimiterConfig {

    @Bean
    public RateLimiter rateLimiter(
            @Value("${ratelimiter.backend:memory}") String backend,
            @Value("${ratelimiter.algorithm:token-bucket}") String algorithm,
            @Value("${ratelimiter.capacity:10}") long capacity,
            @Value("${ratelimiter.refill-per-second:5}") double refillPerSecond,
            @Value("${ratelimiter.window-ms:60000}") long windowMs,
            ObjectProvider<StringRedisTemplate> redis) {

        boolean useRedis = backend.equals("redis");
        return switch (algorithm) {
            case "token-bucket" -> useRedis
                    ? new RedisTokenBucketLimiter(redis.getObject(), capacity, refillPerSecond)
                    : new InMemoryTokenBucket(capacity, refillPerSecond);
            case "sliding-window" -> useRedis
                    ? new RedisSlidingWindowCounterLimiter(redis.getObject(), capacity, windowMs)
                    : new SlidingWindowCounterLimiter(capacity, windowMs);
            default -> throw new IllegalArgumentException("Unknown algorithm: " + algorithm);
        };
    }
}
