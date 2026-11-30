package com.servibrief;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import org.springframework.stereotype.Component;

@Component
public class PasswordResetRateLimiter {
    private static final int MAX_KEYS = 10_000;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int IP_LIMIT = 20;
    private static final int EMAIL_LIMIT = 5;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public synchronized boolean allow(String ipAddress, String emailHash) {
        Instant now = Instant.now();
        if (windows.size() >= MAX_KEYS - 1) {
            windows.entrySet().removeIf(entry -> entry.getValue().windowStart().plus(WINDOW).isBefore(now));
        }
        if (windows.size() >= MAX_KEYS - 1) return false;
        return increment("ip:" + ipAddress, IP_LIMIT, now)
                && increment("email:" + emailHash, EMAIL_LIMIT, now);
    }

    private boolean increment(String key, int limit, Instant now) {
        UnaryOperator<Window> update = current -> {
            if (current == null || current.windowStart().plus(WINDOW).isBefore(now)) {
                return new Window(now, 1);
            }
            return new Window(current.windowStart(), current.count() + 1);
        };
        return windows.compute(key, (ignored, current) -> update.apply(current)).count() <= limit;
    }

    private record Window(Instant windowStart, int count) {}
}
