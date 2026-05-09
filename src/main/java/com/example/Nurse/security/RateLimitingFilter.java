package com.example.Nurse.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RateLimitingFilter extends OncePerRequestFilter {

    private final ConcurrentHashMap<String, LeakyBucket> buckets = new ConcurrentHashMap<>();

    // Allow 5 initial requests burst, recovering 1 request per second
    private static final int BUCKET_CAPACITY = 5;
    private static final int REFILL_RATE_PER_SEC = 1;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String requestURI = request.getRequestURI();
        
        // Apply leaky bucket rate limiting specifically to Auth API calls
        if (requestURI != null && requestURI.startsWith("/api/auth/")) {
            String clientIp = getClientIp(request);
            LeakyBucket bucket = buckets.computeIfAbsent(clientIp, k -> new LeakyBucket(BUCKET_CAPACITY, REFILL_RATE_PER_SEC));

            if (!bucket.tryConsume()) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"error\": \"Too many authentication attempts. Please slow down and try again later.\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null && !xfHeader.isEmpty()) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static class LeakyBucket {
        private final long capacity;
        private final long leakRatePerSecond;
        private long water;
        private long lastLeakTime;

        public LeakyBucket(long capacity, long leakRatePerSecond) {
            this.capacity = capacity;
            this.leakRatePerSecond = leakRatePerSecond;
            this.water = 0;
            this.lastLeakTime = System.currentTimeMillis();
        }

        public synchronized boolean tryConsume() {
            leak();
            // If the bucket isn't full, add a drop (consume a request)
            if (water < capacity) {
                water++;
                return true;
            }
            return false;
        }

        private void leak() {
            long now = System.currentTimeMillis();
            long elapsedMillis = now - lastLeakTime;
            long leakedAmount = (elapsedMillis * leakRatePerSecond) / 1000;

            if (leakedAmount > 0) {
                water = Math.max(0, water - leakedAmount);
                // Advance the time exactly by the amount that leaked, preserving fractional seconds
                lastLeakTime += (leakedAmount * 1000) / leakRatePerSecond;
            }
        }
    }
}
