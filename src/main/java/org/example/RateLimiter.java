package org.example;

import java.util.concurrent.TimeUnit;

/**
 * Token bucket rate limiter implementation.
 * Allows a maximum number of operations per time interval.
 */
public class RateLimiter {
    private final int maxTokens;
    private final long intervalMs;
    private final long nanosPerToken;
    private long nextFreeTokenNanos;

    public RateLimiter(int maxTokens, long intervalMs) {
        this.maxTokens = maxTokens;
        this.intervalMs = intervalMs;
        this.nanosPerToken = TimeUnit.MILLISECONDS.toNanos(intervalMs) / maxTokens;
        this.nextFreeTokenNanos = System.nanoTime();
    }

    /**
     * Acquires a permit to process one trade.
     * Blocks if rate limit is exceeded until tokens are available.
     */
    public synchronized void acquire() throws InterruptedException {
        long nowNanos = System.nanoTime();

        if (nextFreeTokenNanos > nowNanos) {
            long waitNanos = nextFreeTokenNanos - nowNanos;
            TimeUnit.NANOSECONDS.sleep(waitNanos);
        }

        nextFreeTokenNanos = Math.max(nextFreeTokenNanos, System.nanoTime()) + nanosPerToken;
    }

    public synchronized int getAvailableTokens() {
        long nowNanos = System.nanoTime();
        if (nextFreeTokenNanos <= nowNanos) {
            return maxTokens;
        }
        long nanosToWait = nextFreeTokenNanos - nowNanos;
        long tokensUsed = (nanosToWait / nanosPerToken) + 1;
        return Math.max(0, (int)(maxTokens - tokensUsed));
    }
}

