package org.example;

import java.util.concurrent.TimeUnit;

/**
 * Configuration for the trading system rate limiting.
 */
public class TradingConfig {
    private final int maxTradesPerInterval;
    private final long intervalMs;

    private TradingConfig(Builder builder) {
        this.maxTradesPerInterval = builder.maxTradesPerInterval;
        this.intervalMs = builder.intervalMs;
    }

    public int getMaxTradesPerInterval() {
        return maxTradesPerInterval;
    }

    public long getIntervalMs() {
        return intervalMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int maxTradesPerInterval = 100;
        private long intervalMs = TimeUnit.MINUTES.toMillis(1);

        public Builder maxTradesPerInterval(int maxTradesPerInterval) {
            if (maxTradesPerInterval <= 0) {
                throw new IllegalArgumentException("maxTradesPerInterval must be positive");
            }
            this.maxTradesPerInterval = maxTradesPerInterval;
            return this;
        }

        public Builder intervalMs(long intervalMs) {
            if (intervalMs <= 0) {
                throw new IllegalArgumentException("intervalMs must be positive");
            }
            this.intervalMs = intervalMs;
            return this;
        }

        public Builder interval(long duration, TimeUnit unit) {
            this.intervalMs = unit.toMillis(duration);
            return this;
        }

        public TradingConfig build() {
            return new TradingConfig(this);
        }
    }

    @Override
    public String toString() {
        return "TradingConfig{" +
                "maxTradesPerInterval=" + maxTradesPerInterval +
                ", intervalMs=" + intervalMs +
                " (" + TimeUnit.MILLISECONDS.toSeconds(intervalMs) + "s)" +
                '}';
    }
}

