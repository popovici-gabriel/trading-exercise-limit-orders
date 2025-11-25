package org.example;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Rate-limited consumer that processes trades from a queue.
 * Enforces a configurable rate limit (e.g., 100 trades per minute).
 */
public class RateLimitedTradeConsumer implements Runnable {
    private final BlockingQueue<Trade> queue;
    private final Consumer<Trade> tradeProcessor;
    private final AtomicBoolean running;
    private final RateLimiter rateLimiter;

    public RateLimitedTradeConsumer(BlockingQueue<Trade> queue,
                                   Consumer<Trade> tradeProcessor,
                                   AtomicBoolean running,
                                   int maxTradesPerInterval,
                                   long intervalMs) {
        this.queue = queue;
        this.tradeProcessor = tradeProcessor;
        this.running = running;
        this.rateLimiter = new RateLimiter(maxTradesPerInterval, intervalMs);
    }

    @Override
    public void run() {
        try {
            while (running.get() || !queue.isEmpty()) {
                Trade trade = queue.poll(100, TimeUnit.MILLISECONDS);

                if (trade != null) {
                    rateLimiter.acquire();
                    tradeProcessor.accept(trade);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Consumer interrupted: " + e.getMessage());
        }
    }
}

