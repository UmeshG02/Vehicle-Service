package com.autocare360.security;

import com.autocare360.config.AppProperties;
import com.autocare360.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * In-memory sliding-window rate limiter protecting login endpoints from brute-force attempts.
 */
@Component
public class LoginRateLimiter {

    private final int maxAttempts;
    private final long windowSeconds;
    private final ConcurrentHashMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public LoginRateLimiter(AppProperties properties) {
        this.maxAttempts = properties.getRateLimit().getLoginMaxAttempts();
        this.windowSeconds = properties.getRateLimit().getLoginWindowSeconds();
    }

    public void checkAllowed(String key) {
        Instant cutoff = Instant.now().minusSeconds(windowSeconds);
        Deque<Instant> queue = attempts.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
        while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
            queue.pollFirst();
        }
        if (queue.size() >= maxAttempts) {
            throw new TooManyRequestsException("Too many failed login attempts. Please wait a few minutes and try again.");
        }
    }

    public void recordFailure(String key) {
        attempts.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>()).addLast(Instant.now());
    }

    public void reset(String key) {
        attempts.remove(key);
    }
}
