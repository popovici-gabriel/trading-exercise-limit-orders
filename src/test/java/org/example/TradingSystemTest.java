package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TradingSystemTest {

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void testBasicProducerConsumer() throws InterruptedException {
        TradingConfig config = TradingConfig.builder()
                .maxTradesPerInterval(10)
                .interval(1, TimeUnit.SECONDS)
                .build();

        TradingSystem system = new TradingSystem(config, 100);
        AtomicInteger produced = new AtomicInteger(0);
        AtomicInteger consumed = new AtomicInteger(0);

        system.start(
                () -> createTestTrade(produced.incrementAndGet()),
                trade -> consumed.incrementAndGet(),
                100 // 100ms between trades
        );

        // Let it run for 3 seconds
        Thread.sleep(3000);
        system.stop();

        assertTrue(produced.get() > 0, "Should have produced trades");
        assertTrue(consumed.get() > 0, "Should have consumed trades");
        System.out.println("Produced: " + produced.get() + ", Consumed: " + consumed.get());
    }

    @Test
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void testRateLimiting() throws InterruptedException {
        // Configure: 10 trades per 2 seconds = 5 trades/sec
        TradingConfig config = TradingConfig.builder()
                .maxTradesPerInterval(10)
                .interval(2, TimeUnit.SECONDS)
                .build();

        TradingSystem system = new TradingSystem(config, 100);
        AtomicInteger consumed = new AtomicInteger(0);
        AtomicInteger produced = new AtomicInteger(0);
        long startTime = System.currentTimeMillis();

        system.start(
                () -> {
                    produced.incrementAndGet();
                    return createTestTrade(produced.get());
                },
                trade -> {
                    consumed.incrementAndGet();
                    long elapsed = System.currentTimeMillis() - startTime;
                    if (consumed.get() % 5 == 0) {
                        System.out.println("Consumed trade #" + consumed.get() +
                                         " at " + elapsed + "ms");
                    }
                },
                10 // Fast production: 10ms between trades
        );

        // Run for 5 seconds
        Thread.sleep(5000);
        system.stop();

        int totalProduced = produced.get();
        int totalConsumed = consumed.get();

        System.out.println("Rate limit test: produced " + totalProduced +
                         ", consumed " + totalConsumed + " trades in 5 seconds");

        // With fast production (every 10ms), we should have produced many more than consumed
        assertTrue(totalProduced > totalConsumed,
                "Should produce faster than consume due to rate limiting");

        // Consumer should be rate limited and process significantly fewer trades
        assertTrue(totalConsumed < totalProduced / 2,
                "Rate limiting should reduce consumption significantly");
    }

    @Test
    void testConfigValidation() {
        assertThrows(IllegalArgumentException.class, () ->
                TradingConfig.builder()
                        .maxTradesPerInterval(0)
                        .build()
        );

        assertThrows(IllegalArgumentException.class, () ->
                TradingConfig.builder()
                        .intervalMs(0)
                        .build()
        );
    }

    @Test
    void testSystemStateTransitions() throws InterruptedException {
        TradingConfig config = TradingConfig.builder()
                .maxTradesPerInterval(100)
                .interval(1, TimeUnit.MINUTES)
                .build();

        TradingSystem system = new TradingSystem(config);

        assertFalse(system.isRunning(), "System should not be running initially");

        system.start(
                () -> createTestTrade(1),
                trade -> {},
                100
        );

        assertTrue(system.isRunning(), "System should be running after start");

        system.stop();

        assertFalse(system.isRunning(), "System should not be running after stop");
    }

    @Test
    void testMultipleStartThrowsException() {
        TradingConfig config = TradingConfig.builder().build();
        TradingSystem system = new TradingSystem(config);

        system.start(() -> createTestTrade(1), trade -> {}, 100);

        assertThrows(IllegalStateException.class, () ->
                system.start(() -> createTestTrade(1), trade -> {}, 100)
        );

        try {
            system.stop();
        } catch (InterruptedException e) {
            fail("Stop should not be interrupted");
        }
    }

    private Trade createTestTrade(int id) {
        return new Trade(
                "TRADE-" + id,
                Instant.now(),
                BigDecimal.valueOf(100.0),
                BigDecimal.valueOf(10.0),
                Side.BUY
        );
    }
}

