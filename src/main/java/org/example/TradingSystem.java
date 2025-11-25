package org.example;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Trading system that implements producer-consumer pattern with rate limiting.
 */
public class TradingSystem {
    private final BlockingQueue<Trade> tradeQueue;
    private final TradingConfig config;
    private final AtomicBoolean running;
    private Thread producerThread;
    private Thread consumerThread;

    public TradingSystem(TradingConfig config, int queueCapacity) {
        this.config = config;
        this.tradeQueue = new LinkedBlockingQueue<>(queueCapacity);
        this.running = new AtomicBoolean(false);
    }

    public TradingSystem(TradingConfig config) {
        this(config, 1000); // Default queue capacity
    }

    /**
     * Starts the trading system with the given trade generator and processor.
     *
     * @param tradeGenerator Supplier that generates trades (producer)
     * @param tradeProcessor Consumer that processes trades (consumer)
     * @param productionDelayMs Delay between trade generation (0 for no delay)
     */
    public void start(Supplier<Trade> tradeGenerator,
                     Consumer<Trade> tradeProcessor,
                     long productionDelayMs) {
        if (running.get()) {
            throw new IllegalStateException("Trading system is already running");
        }

        running.set(true);

        // Start producer thread
        TradeProducer producer = new TradeProducer(
            tradeQueue,
            tradeGenerator,
            running,
            productionDelayMs
        );
        producerThread = new Thread(producer, "TradeProducer");
        producerThread.start();

        // Start consumer thread with rate limiting
        RateLimitedTradeConsumer consumer = new RateLimitedTradeConsumer(
            tradeQueue,
            tradeProcessor,
            running,
            config.getMaxTradesPerInterval(),
            config.getIntervalMs()
        );
        consumerThread = new Thread(consumer, "TradeConsumer");
        consumerThread.start();

        System.out.println("Trading system started with config: " + config);
    }

    /**
     * Stops the trading system gracefully.
     */
    public void stop() throws InterruptedException {
        if (!running.get()) {
            return;
        }

        System.out.println("Stopping trading system...");
        running.set(false);

        if (producerThread != null) {
            producerThread.join(5000);
        }

        if (consumerThread != null) {
            consumerThread.join(5000);
        }

        System.out.println("Trading system stopped. Remaining trades in queue: " + tradeQueue.size());
    }

    public int getQueueSize() {
        return tradeQueue.size();
    }

    public boolean isRunning() {
        return running.get();
    }

    public TradingConfig getConfig() {
        return config;
    }
}

