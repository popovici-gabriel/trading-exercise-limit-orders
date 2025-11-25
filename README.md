# Trading Exercise - Rate-Limited Producer-Consumer System

A Java 21 producer-consumer implementation for processing trades with configurable rate limiting.

## Features

- **Producer-Consumer Pattern**: Decoupled trade generation and processing
- **Rate Limiting**: Token bucket algorithm ensures trades are consumed at a configurable rate
- **Configurable**: Easy configuration of rate limits and time intervals
- **Thread-Safe**: Proper synchronization and concurrent data structures
- **JUnit 5 Tests**: Comprehensive test coverage

## Architecture

### Components

1. **TradeProducer**: Generates trades and adds them to a blocking queue
2. **RateLimitedTradeConsumer**: Consumes trades from the queue with rate limiting
3. **RateLimiter**: Token bucket implementation for rate limiting
4. **TradingSystem**: Orchestrates the producer and consumer threads
5. **TradingConfig**: Configuration builder for rate limiting parameters

### Rate Limiting

The system uses a **Token Bucket** algorithm that:
- Distributes permits evenly over time
- Allows smooth rate limiting without burst behavior
- Supports configurable rates (e.g., 100 trades/minute, 10 trades/10 seconds)

## Requirements

- **Java 21** (uses records and modern Java features)
- **Maven 3.x**
- **JUnit 5.10.1** for testing

## Building

```bash
# Set JAVA_HOME to Java 21
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

# Clean and compile
mvn clean compile

# Run tests
mvn test

# Run the application
mvn exec:java -Dexec.mainClass="org.example.Main"
```

## Configuration

Rate limiting is configured using the `TradingConfig` builder:

```java
// Default: 100 trades per minute
TradingConfig config = TradingConfig.builder()
        .maxTradesPerInterval(100)
        .interval(1, TimeUnit.MINUTES)
        .build();

// Alternative: 10 trades per 10 seconds
TradingConfig config = TradingConfig.builder()
        .maxTradesPerInterval(10)
        .interval(10, TimeUnit.SECONDS)
        .build();
```

## Usage Example

```java
TradingConfig config = TradingConfig.builder()
        .maxTradesPerInterval(100)
        .interval(1, TimeUnit.MINUTES)
        .build();

TradingSystem tradingSystem = new TradingSystem(config);

// Start with custom producer and consumer
tradingSystem.start(
        () -> generateTrade(),           // Producer function
        trade -> processTrade(trade),    // Consumer function
        50                                // Production delay in ms
);

// Run for some time
Thread.sleep(30000);

// Stop gracefully
tradingSystem.stop();
```

## Test Results

All tests pass successfully:

```
Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
```

### Test Coverage

- **TradingSystemTest**: Tests the complete system integration
- **RateLimiterTest**: Tests the token bucket rate limiter
- **TradeTest**: Tests the Trade record validation

## Example Output

```
Trading system started with config: TradingConfig{maxTradesPerInterval=100, intervalMs=60000 (60s)}
Trading system will run for 30 seconds...
Generated 100 trades
Processed trade #10: BUY 83.55 @ 104.18
Generated 200 trades
Processed trade #20: BUY 54.55 @ 105.39
...
Stopping trading system...
Trading system stopped. Remaining trades in queue: 498

=== Statistics ===
Total trades generated: 558
Total trades processed: 59
Trades remaining in queue: 498
```

## Key Implementation Details

### Thread Safety
- Uses `BlockingQueue` for thread-safe producer-consumer communication
- Synchronization in `RateLimiter` for thread-safe rate limiting
- Atomic operations for counters and state management

### Rate Limiting Algorithm
The token bucket algorithm calculates the time between tokens:
```
nanosPerToken = intervalNanos / maxTokens
```

Each `acquire()` call:
1. Calculates next available token time
2. Sleeps if necessary
3. Updates next token time for fair distribution

### Graceful Shutdown
The system supports graceful shutdown:
- Producer stops generating new trades
- Consumer processes remaining trades in the queue
- Threads are joined with timeout

## Project Structure

```
src/
├── main/java/org/example/
│   ├── Main.java                      # Application entry point
│   ├── Trade.java                     # Trade record
│   ├── Side.java                      # Buy/Sell enum
│   ├── TradingSystem.java             # System orchestrator
│   ├── TradingConfig.java             # Configuration builder
│   ├── TradeProducer.java             # Producer implementation
│   ├── RateLimitedTradeConsumer.java  # Consumer implementation
│   └── RateLimiter.java               # Token bucket rate limiter
└── test/java/org/example/
    ├── TradingSystemTest.java         # Integration tests
    ├── RateLimiterTest.java           # Rate limiter tests
    └── TradeTest.java                 # Trade validation tests
```

## License

This is an exercise project for demonstration purposes.

