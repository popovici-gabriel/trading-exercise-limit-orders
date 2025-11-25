package org.example;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Main application demonstrating the producer-consumer trading system with rate limiting.
 */
public class Main {
    private static final AtomicLong tradeCounter = new AtomicLong(0);
    private static final AtomicLong processedCounter = new AtomicLong(0);

    public static void main(String[] args) throws InterruptedException {
        // Configure the trading system: 100 trades per minute (default)
        TradingConfig config = TradingConfig.builder()
                .maxTradesPerInterval(100)
                .interval(1, TimeUnit.MINUTES)
                .build();

        // Alternative configuration: 10 trades per 10 seconds
        // TradingConfig config = TradingConfig.builder()
        //         .maxTradesPerInterval(10)
        //         .interval(10, TimeUnit.SECONDS)
        //         .build();

        TradingSystem tradingSystem = new TradingSystem(config);

        // Start the system with a trade generator and processor
        tradingSystem.start(
                Main::generateRandomTrade,      // Producer: generates trades
                Main::processTrade,              // Consumer: processes trades
                50                               // Generate a trade every 50ms
        );

        // Run for 30 seconds
        System.out.println("Trading system will run for 30 seconds...");
        Thread.sleep(30000);

        // Stop the system
        tradingSystem.stop();

        // Print statistics
        System.out.println("\n=== Statistics ===");
        System.out.println("Total trades generated: " + tradeCounter.get());
        System.out.println("Total trades processed: " + processedCounter.get());
        System.out.println("Trades remaining in queue: " + tradingSystem.getQueueSize());
    }

    /**
     * Generates a random trade (Producer function).
     */
    private static Trade generateRandomTrade() {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        String tradeId = UUID.randomUUID().toString();
        Instant timestamp = Instant.now();
        BigDecimal price = BigDecimal.valueOf(random.nextDouble(50.0, 150.0));
        BigDecimal volume = BigDecimal.valueOf(random.nextDouble(1.0, 100.0));
        Side side = random.nextBoolean() ? Side.BUY : Side.SELL;

        long count = tradeCounter.incrementAndGet();
        if (count % 100 == 0) {
            System.out.println("Generated " + count + " trades");
        }

        return new Trade(tradeId, timestamp, price, volume, side);
    }

    /**
     * Processes a trade (Consumer function).
     */
    private static void processTrade(Trade trade) {
        long count = processedCounter.incrementAndGet();

        // Simulate trade processing
        if (count % 10 == 0) {
            System.out.println("Processed trade #" + count + ": " +
                             trade.side() + " " +
                             trade.volume() + " @ " +
                             trade.price());
        }
    }
}

