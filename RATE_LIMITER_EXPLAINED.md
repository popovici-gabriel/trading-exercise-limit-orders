# RateLimiter Implementation Explained

## Overview

The `RateLimiter` class implements a **Token Bucket Algorithm** that smoothly distributes permits (tokens) over time, ensuring a maximum rate of operations.

## Fields Explained

```java
private final int maxTokens;           // Maximum tokens in the interval
private final long intervalMs;         // Time interval in milliseconds
private final long nanosPerToken;      // Time between tokens in nanoseconds
private long nextFreeTokenNanos;       // When the next token will be available
```

### Field Details

1. **`maxTokens`** - The maximum number of operations allowed in the time interval
   - Example: 100 trades

2. **`intervalMs`** - The time window for the rate limit
   - Example: 60,000 ms (1 minute)
   - Used to calculate `nanosPerToken`

3. **`nanosPerToken`** - How long to wait between each operation
   - Calculated as: `intervalMs (in nanos) / maxTokens`
   - This is the key to smooth rate limiting

4. **`nextFreeTokenNanos`** - Timestamp when the next operation is allowed
   - Starts at current time
   - Updated after each `acquire()`

## How It Works - Step by Step

### Example 1: 100 Trades Per Minute

```java
RateLimiter limiter = new RateLimiter(100, 60_000);
```

**Initialization:**
```
maxTokens = 100
intervalMs = 60,000 ms (1 minute)
nanosPerToken = 60,000,000,000 nanos / 100 = 600,000,000 nanos = 600 ms
nextFreeTokenNanos = System.nanoTime() (current time)
```

**What happens:**
- You can process 100 trades in 60 seconds
- Each trade must wait 600ms from the previous one
- This gives smooth, evenly-distributed processing

### Example 2: 10 Trades Per 2 Seconds

```java
RateLimiter limiter = new RateLimiter(10, 2_000);
```

**Initialization:**
```
maxTokens = 10
intervalMs = 2,000 ms
nanosPerToken = 2,000,000,000 nanos / 10 = 200,000,000 nanos = 200 ms
nextFreeTokenNanos = System.nanoTime()
```

**Processing sequence:**

| Trade # | Time Elapsed | Action |
|---------|--------------|--------|
| 1 | 0 ms | Immediate (no wait) |
| 2 | 200 ms | Wait 200ms |
| 3 | 400 ms | Wait 200ms |
| 4 | 600 ms | Wait 200ms |
| ... | ... | ... |
| 10 | 1,800 ms | Wait 200ms |
| 11 | 2,000 ms | Wait 200ms |

## The `acquire()` Method Explained

```java
public synchronized void acquire() throws InterruptedException {
    long nowNanos = System.nanoTime();
    
    if (nextFreeTokenNanos > nowNanos) {
        long waitNanos = nextFreeTokenNanos - nowNanos;
        TimeUnit.NANOSECONDS.sleep(waitNanos);
    }
    
    nextFreeTokenNanos = Math.max(nextFreeTokenNanos, System.nanoTime()) + nanosPerToken;
}
```

### Step-by-Step Execution

#### First Call (Trade #1):
```
1. nowNanos = 1000000000 (example)
2. nextFreeTokenNanos = 1000000000 (initialized to current time)
3. Condition: 1000000000 > 1000000000? NO
4. No sleep needed
5. nextFreeTokenNanos = max(1000000000, 1000000000) + 600000000 
                      = 1600000000
```
**Result:** Immediate processing, next token available at +600ms

#### Second Call (Trade #2) - Called immediately:
```
1. nowNanos = 1000000100 (0.1ms later)
2. nextFreeTokenNanos = 1600000000 (from previous call)
3. Condition: 1600000000 > 1000000100? YES
4. waitNanos = 1600000000 - 1000000100 = 599999900 (~600ms)
5. Sleep for 599.9ms
6. After sleep, nowNanos ≈ 1600000000
7. nextFreeTokenNanos = max(1600000000, 1600000000) + 600000000
                      = 2200000000
```
**Result:** Wait ~600ms, next token available at +1200ms from start

#### Third Call (Trade #3):
```
1. nowNanos = 1600000200 (just after previous sleep)
2. nextFreeTokenNanos = 2200000000
3. Condition: 2200000000 > 1600000200? YES
4. waitNanos = 2200000000 - 1600000200 = 599999800 (~600ms)
5. Sleep for 599.9ms
6. nextFreeTokenNanos = 2800000000
```
**Result:** Wait another ~600ms, next token at +1800ms from start

## Visual Timeline

### 5 Trades Per Second (200ms per trade)

```java
RateLimiter limiter = new RateLimiter(5, 1000);
```

```
Time:    0ms    200ms   400ms   600ms   800ms   1000ms  1200ms
         |       |       |       |       |       |       |
Trade:   T1      T2      T3      T4      T5      T6      T7
         ▼       ▼       ▼       ▼       ▼       ▼       ▼
Wait:    0ms     200ms   200ms   200ms   200ms   200ms   200ms
```

## The `getAvailableTokens()` Method

```java
public synchronized int getAvailableTokens() {
    long nowNanos = System.nanoTime();
    if (nextFreeTokenNanos <= nowNanos) {
        return maxTokens;
    }
    long nanosToWait = nextFreeTokenNanos - nowNanos;
    long tokensUsed = (nanosToWait / nanosPerToken) + 1;
    return Math.max(0, (int)(maxTokens - tokensUsed));
}
```

### Example Calculation

Configuration: 10 trades per second (100ms per trade)

```java
RateLimiter limiter = new RateLimiter(10, 1000);
// nanosPerToken = 100,000,000 nanos (100ms)

// After processing 3 trades:
// nextFreeTokenNanos is 300ms in the future

getAvailableTokens() when called immediately:
1. nowNanos = current time
2. nextFreeTokenNanos = nowNanos + 300,000,000 nanos
3. nanosToWait = 300,000,000 nanos
4. tokensUsed = 300,000,000 / 100,000,000 + 1 = 3 + 1 = 4
5. availableTokens = max(0, 10 - 4) = 6

// Result: 6 tokens available (can process 6 more before waiting)
```

## Real-World Example: Trading System

### Configuration
```java
TradingConfig config = TradingConfig.builder()
    .maxTradesPerInterval(100)  // 100 trades
    .interval(1, TimeUnit.MINUTES)  // per minute
    .build();
```

### Behavior

**Producer generates trades every 50ms:**
- Produces: 1000/50 = 20 trades/second = 1200 trades/minute
- Queue fills up quickly!

**Consumer processes with rate limit:**
- Limit: 100 trades/minute
- Rate: 100/60 = 1.67 trades/second
- Interval: 600ms between trades

**After 30 seconds:**
- Producer: ~600 trades generated
- Consumer: ~50 trades processed (30s × 1.67/s)
- Queue: ~550 trades waiting

## Why This Implementation?

### Advantages of Token Bucket with Smooth Distribution

1. **No Bursts:** Trades are evenly spaced, not processed in bursts
2. **Predictable:** Each trade waits exactly `nanosPerToken` from the previous
3. **Fair:** FIFO processing with consistent timing
4. **Simple:** No need to track individual token timestamps

### Comparison with Simple Bucket

**Simple Bucket (with refill):**
```
Time:     0s          1s          2s
Tokens:   [10]        [10]        [10]
          ████████    ████████    ████████
          All at once All at once All at once
```

**This Implementation:**
```
Time:     0s    0.1s  0.2s  0.3s  ... 1.0s
Trades:   T1    T2    T3    T4    ... T10
          ▼     ▼     ▼     ▼     ... ▼
          Smooth, evenly distributed
```

## Code Example: Full Usage

```java
public class RateLimiterExample {
    public static void main(String[] args) throws InterruptedException {
        // Create limiter: 5 operations per second
        RateLimiter limiter = new RateLimiter(5, 1000);
        
        System.out.println("Starting at: " + System.currentTimeMillis());
        
        for (int i = 1; i <= 10; i++) {
            limiter.acquire();  // Will enforce 200ms between operations
            long now = System.currentTimeMillis();
            System.out.println("Operation " + i + " at: " + now);
        }
        
        System.out.println("Finished at: " + System.currentTimeMillis());
    }
}
```

**Output:**
```
Starting at: 1000000000
Operation 1 at: 1000000000  (0ms - immediate)
Operation 2 at: 1000000200  (200ms wait)
Operation 3 at: 1000000400  (200ms wait)
Operation 4 at: 1000000600  (200ms wait)
Operation 5 at: 1000000800  (200ms wait)
Operation 6 at: 1000001000  (200ms wait)
Operation 7 at: 1000001200  (200ms wait)
Operation 8 at: 1000001400  (200ms wait)
Operation 9 at: 1000001600  (200ms wait)
Operation 10 at: 1000001800 (200ms wait)
Finished at: 1000001800
Total time: 1800ms for 10 operations = 5.5 ops/sec (accounting for overhead)
```

## Thread Safety

The `synchronized` keyword ensures:
- Only one thread can `acquire()` at a time
- `nextFreeTokenNanos` is safely updated
- No race conditions when checking/updating state

## Summary

The `intervalMs` field is used to calculate how long to wait between each operation:

```
intervalMs → converted to nanos → divided by maxTokens → nanosPerToken
```

This gives smooth, predictable rate limiting perfect for:
- API rate limiting
- Database query throttling
- Message queue consumption
- Trading system order processing

The implementation ensures fair, evenly-distributed processing without bursts, making it ideal for production systems that need predictable load patterns.

