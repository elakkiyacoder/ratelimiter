package com.elakkiya.ratelimiter.config;

import com.elakkiya.ratelimiter.algorithm.InMemoryTokenBucket;
import com.elakkiya.ratelimiter.core.RateLimiter;
import io.lettuce.core.dynamic.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RateLimiterConfig {

    @Bean
    public RateLimiter rateLimiter(
            @Value("${ratelimiter.capacity:10}") long capacity,
            @Value("${ratelimiter.refill-per-second:5}") double refillPerSecond){
        return new InMemoryTokenBucket(capacity, refillPerSecond);
    }
}
