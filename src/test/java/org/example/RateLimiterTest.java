package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void testBasicRateLimiting() throws InterruptedException {
        RateLimiter limiter = new RateLimiter(5, 1000); // 5 tokens per second = 200ms per token

        long startTime = System.currentTimeMillis();

        // Consume 5 tokens - each one waits 200ms from the previous
        for (int i = 0; i < 5; i++) {
            limiter.acquire();
        }

        long firstBatchTime = System.currentTimeMillis() - startTime;
        // Should take about 800ms (4 waits of 200ms each, first token is immediate)
        assertTrue(firstBatchTime >= 750 && firstBatchTime < 950,
                "Expected ~800ms, got " + firstBatchTime + "ms");

        // 6th token should wait another 200ms
        limiter.acquire();
        long secondBatchTime = System.currentTimeMillis() - startTime;
        assertTrue(secondBatchTime >= 950 && secondBatchTime < 1150,
                "Expected ~1000ms, got " + secondBatchTime + "ms");
    }

    @Test
    void testTokenRefill() throws InterruptedException {
        RateLimiter limiter = new RateLimiter(3, 900); // 3 tokens per 900ms (300ms per token)

        long startTime = System.currentTimeMillis();

        // Consume all 3 tokens
        limiter.acquire(); // Should be immediate
        limiter.acquire(); // Should wait ~300ms
        limiter.acquire(); // Should wait ~300ms more

        long elapsed = System.currentTimeMillis() - startTime;

        // Total should be around 600ms (2 waits of 300ms each)
        assertTrue(elapsed >= 550 && elapsed < 750,
                "Expected ~600ms, got " + elapsed + "ms");
    }

    @Test
    @Timeout(value = 3, unit = TimeUnit.SECONDS)
    void testConsecutiveIntervals() throws InterruptedException {
        RateLimiter limiter = new RateLimiter(4, 1000); // 4 tokens per 1000ms = 250ms per token

        long startTime = System.currentTimeMillis();

        // Acquire 4 tokens
        limiter.acquire(); // Immediate
        limiter.acquire(); // Wait ~250ms
        limiter.acquire(); // Wait ~250ms
        limiter.acquire(); // Wait ~250ms

        long elapsed = System.currentTimeMillis() - startTime;
        // Should take about 750ms (3 waits of 250ms each)
        assertTrue(elapsed >= 700 && elapsed < 900,
                "Should take ~750ms, took " + elapsed + "ms");
    }
}

