package org.example;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * Producer that generates trades and puts them into a queue.
 */
public class TradeProducer implements Runnable {
    private final BlockingQueue<Trade> queue;
    private final Supplier<Trade> tradeGenerator;
    private final AtomicBoolean running;
    private final long productionDelayMs;

    public TradeProducer(BlockingQueue<Trade> queue,
                        Supplier<Trade> tradeGenerator,
                        AtomicBoolean running,
                        long productionDelayMs) {
        this.queue = queue;
        this.tradeGenerator = tradeGenerator;
        this.running = running;
        this.productionDelayMs = productionDelayMs;
    }

    @Override
    public void run() {
        try {
            while (running.get()) {
                Trade trade = tradeGenerator.get();
                queue.put(trade);

                if (productionDelayMs > 0) {
                    Thread.sleep(productionDelayMs);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Producer interrupted: " + e.getMessage());
        }
    }
}

