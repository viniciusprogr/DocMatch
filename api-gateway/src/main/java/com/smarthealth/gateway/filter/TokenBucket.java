package com.smarthealth.gateway.filter;

import java.time.Duration;

/** Token bucket thread-safe com reposição contínua. */
final class TokenBucket {

    private final int capacity;
    private final double tokensPerNano;
    private double tokens;
    private long lastRefillNanos;

    TokenBucket(int capacity, Duration refillPeriod, long nowNanos) {
        this.capacity = capacity;
        this.tokensPerNano = (double) capacity / refillPeriod.toNanos();
        this.tokens = capacity;
        this.lastRefillNanos = nowNanos;
    }

    /** @return tokens restantes após consumir um, ou -1 se o limite foi atingido */
    synchronized long tryConsume(long nowNanos) {
        refill(nowNanos);
        if (tokens < 1) {
            return -1;
        }
        tokens -= 1;
        return (long) Math.floor(tokens);
    }

    /** Segundos até haver um token disponível. */
    synchronized long secondsUntilNextToken(long nowNanos) {
        refill(nowNanos);
        if (tokens >= 1) {
            return 0;
        }
        double nanos = (1 - tokens) / tokensPerNano;
        return Math.max(1, (long) Math.ceil(nanos / 1_000_000_000.0));
    }

    private void refill(long nowNanos) {
        long elapsed = Math.max(0, nowNanos - lastRefillNanos);
        tokens = Math.min(capacity, tokens + elapsed * tokensPerNano);
        lastRefillNanos = nowNanos;
    }
}
