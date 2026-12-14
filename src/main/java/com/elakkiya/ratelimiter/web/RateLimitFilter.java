package com.elakkiya.ratelimiter.web;

import com.elakkiya.ratelimiter.core.RateLimitResult;
import com.elakkiya.ratelimiter.core.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";

    private final RateLimiter limiter;

    public RateLimitFilter(RateLimiter limiter){
        this.limiter = limiter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request){
        String path = request.getRequestURI();
        return path.startsWith("/actuator") || path.startsWith("/api/ratelimit");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        RateLimitResult result = limiter.check(resolveKey(request));

        response.setHeader("X-RateLimit-Limit", String.valueOf(result.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));
        response.setHeader("X-RateLimit-Reset",
                String.valueOf(RateLimitHeaders.resetEpochSeconds(result)));

        if (!result.allowed()) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(result.retryAfterSeconds()));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"error\":\"rate_limit_exceeded\",\"retryAfterSeconds\":"
                            + result.retryAfterSeconds() + "}");
            return;
        }
        chain.doFilter(request, response);
    }

    private String resolveKey(HttpServletRequest request){
        String apiKey = request.getHeader(API_KEY_HEADER);
        if(apiKey != null && !apiKey.isBlank()){
            return "apiKey:" + apiKey;
        }
        return "ip:" + request.getRemoteAddr();
    }
}
