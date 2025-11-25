package org.example;

import java.util.concurrent.TimeUnit;

/**
 * Demonstration of how the RateLimiter works with different configurations.
 */
public class RateLimiterDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== RateLimiter Demonstration ===\n");

        // Demo 1: 5 operations per second (200ms per operation)
        demo1_FivePerSecond();

        System.out.println("\n" + "=".repeat(60) + "\n");

        // Demo 2: 10 operations per 2 seconds (200ms per operation)
        demo2_TenPerTwoSeconds();

        System.out.println("\n" + "=".repeat(60) + "\n");

        // Demo 3: Checking available tokens
        demo3_CheckingAvailableTokens();
    }

    /**
     * Demo 1: 5 operations per second
     * Each operation should be ~200ms apart
     */
    private static void demo1_FivePerSecond() throws InterruptedException {
        System.out.println("Demo 1: 5 operations per second (200ms per operation)");
        System.out.println("-".repeat(60));

        RateLimiter limiter = new RateLimiter(5, 1000);
        long startTime = System.currentTimeMillis();

        for (int i = 1; i <= 8; i++) {
            long beforeAcquire = System.currentTimeMillis();
            limiter.acquire();
            long afterAcquire = System.currentTimeMillis();

            long elapsed = afterAcquire - startTime;
            long waitTime = afterAcquire - beforeAcquire;

            System.out.printf("Operation %d: elapsed=%4dms, waited=%3dms%n",
                            i, elapsed, waitTime);
        }

        long totalTime = System.currentTimeMillis() - startTime;
        System.out.printf("\nTotal time: %dms for 8 operations%n", totalTime);
        System.out.printf("Expected: ~1400ms (7 waits × 200ms)%n");
    }

    /**
     * Demo 2: 10 operations per 2 seconds
     * Each operation should be ~200ms apart (same as demo 1, different config)
     */
    private static void demo2_TenPerTwoSeconds() throws InterruptedException {
        System.out.println("Demo 2: 10 operations per 2 seconds (200ms per operation)");
        System.out.println("-".repeat(60));

        RateLimiter limiter = new RateLimiter(10, 2000);
        long startTime = System.currentTimeMillis();

        for (int i = 1; i <= 12; i++) {
            long beforeAcquire = System.currentTimeMillis();
            limiter.acquire();
            long afterAcquire = System.currentTimeMillis();

            long elapsed = afterAcquire - startTime;
            long waitTime = afterAcquire - beforeAcquire;

            System.out.printf("Operation %d: elapsed=%4dms, waited=%3dms%n",
                            i, elapsed, waitTime);
        }

        long totalTime = System.currentTimeMillis() - startTime;
        System.out.printf("\nTotal time: %dms for 12 operations%n", totalTime);
        System.out.printf("Expected: ~2200ms (11 waits × 200ms)%n");
    }

    /**
     * Demo 3: Checking available tokens during processing
     */
    private static void demo3_CheckingAvailableTokens() throws InterruptedException {
        System.out.println("Demo 3: Checking available tokens");
        System.out.println("-".repeat(60));

        // 4 operations per second (250ms per operation)
        RateLimiter limiter = new RateLimiter(4, 1000);

        System.out.println("Initial available tokens: " + limiter.getAvailableTokens());

        for (int i = 1; i <= 6; i++) {
            limiter.acquire();
            int available = limiter.getAvailableTokens();
            System.out.printf("After operation %d: %d tokens available%n", i, available);

            // Small delay to show tokens refreshing
            if (i == 3) {
                System.out.println("  (waiting 1 second...)");
                Thread.sleep(1000);
                available = limiter.getAvailableTokens();
                System.out.printf("  After 1s wait: %d tokens available%n", available);
            }
        }
    }

    /**
     * Bonus: Visual representation of rate limiting
     */
    public static void visualDemo() throws InterruptedException {
        System.out.println("\n=== Visual Demo: 3 operations per second ===\n");

        RateLimiter limiter = new RateLimiter(3, 1000);
        long startTime = System.currentTimeMillis();

        for (int i = 1; i <= 9; i++) {
            limiter.acquire();
            long elapsed = System.currentTimeMillis() - startTime;

            // Create visual bar
            int bars = (int)(elapsed / 100);  // One bar per 100ms
            String visual = "█".repeat(bars);

            System.out.printf("T%-2d [%4dms] %s%n", i, elapsed, visual);
        }

        System.out.println("\nEach █ represents ~100ms");
        System.out.println("Notice operations are evenly spaced ~333ms apart");
    }
}

