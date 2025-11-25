# RateLimiter: The `intervalMs` Field and Token Bucket Algorithm

## Quick Answer

The `intervalMs` field stores **how long the rate limit window is** (e.g., 60,000ms = 1 minute).

It's used in the constructor to calculate `nanosPerToken` - the time to wait between each operation:

```java
nanosPerToken = TimeUnit.MILLISECONDS.toNanos(intervalMs) / maxTokens
```

## Visual Example: 5 Trades Per Second

### Configuration
```java
RateLimiter limiter = new RateLimiter(5, 1000);
//                                     ↑    ↑
//                                     |    intervalMs = 1000ms (1 second)
//                                     maxTokens = 5
```

### Calculation
```
nanosPerToken = 1,000,000,000 nanos / 5 = 200,000,000 nanos = 200ms
```

### Timeline Visualization

```
Time:       0ms      200ms    400ms    600ms    800ms    1000ms   1200ms
            │         │        │        │        │         │        │
Trade #1 ───┤ EXECUTE (no wait)
            │
            └─ nextFreeTokenNanos = 200ms
            
Trade #2 ───┼────────┤ WAIT 200ms → EXECUTE
            │        │
            │        └─ nextFreeTokenNanos = 400ms
            
Trade #3 ───┼────────┼────────┤ WAIT 200ms → EXECUTE
            │        │        │
            │        │        └─ nextFreeTokenNanos = 600ms
            
Trade #4 ───┼────────┼────────┼────────┤ WAIT 200ms → EXECUTE
            │        │        │        │
            │        │        │        └─ nextFreeTokenNanos = 800ms
            
Trade #5 ───┼────────┼────────┼────────┼────────┤ WAIT 200ms → EXECUTE
            │        │        │        │        │
            │        │        │        │        └─ nextFreeTokenNanos = 1000ms
```

## Real Demo Output

From running `RateLimiterDemo`:

```
Demo 1: 5 operations per second (200ms per operation)
------------------------------------------------------------
Operation 1: elapsed=   0ms, waited=  0ms  ← Immediate
Operation 2: elapsed= 205ms, waited=205ms  ← Waited 200ms
Operation 3: elapsed= 409ms, waited=204ms  ← Waited 200ms
Operation 4: elapsed= 612ms, waited=203ms  ← Waited 200ms
Operation 5: elapsed= 813ms, waited=201ms  ← Waited 200ms
Operation 6: elapsed=1017ms, waited=203ms  ← Waited 200ms
Operation 7: elapsed=1219ms, waited=202ms  ← Waited 200ms
Operation 8: elapsed=1424ms, waited=205ms  ← Waited 200ms
```

**Result:** Consistent ~200ms wait between operations ✅

## How `acquire()` Uses `intervalMs` (Indirectly)

```java
public synchronized void acquire() throws InterruptedException {
    long nowNanos = System.nanoTime();
    
    // Check if we need to wait
    if (nextFreeTokenNanos > nowNanos) {
        long waitNanos = nextFreeTokenNanos - nowNanos;
        TimeUnit.NANOSECONDS.sleep(waitNanos);  // SLEEP HERE
    }
    
    // Update next available time using nanosPerToken
    // (which was calculated from intervalMs)
    nextFreeTokenNanos = Math.max(nextFreeTokenNanos, System.nanoTime()) + nanosPerToken;
    //                                                                      ^^^^^^^^^^^^^^^
    //                                                                      Calculated from intervalMs
}
```

## Step-by-Step Example

### Config: 3 Trades Per Second

```java
RateLimiter limiter = new RateLimiter(3, 1000);
```

**Calculated:**
- `intervalMs = 1000`
- `nanosPerToken = 1,000,000,000 / 3 = 333,333,333 nanos ≈ 333ms`

### Trade #1 (at time 0)
```
Call limiter.acquire():
  nowNanos = 0
  nextFreeTokenNanos = 0 (initialized)
  
  if (0 > 0) → FALSE, no wait
  
  nextFreeTokenNanos = max(0, 0) + 333,333,333 = 333,333,333
  
Result: Process immediately, next trade can go at 333ms
```

### Trade #2 (at time 10ms)
```
Call limiter.acquire():
  nowNanos = 10,000,000 (10ms in nanos)
  nextFreeTokenNanos = 333,333,333
  
  if (333,333,333 > 10,000,000) → TRUE, must wait!
  
  waitNanos = 333,333,333 - 10,000,000 = 323,333,333 (≈323ms)
  sleep(323ms)
  
  After sleep: nowNanos ≈ 333,333,333
  nextFreeTokenNanos = max(333,333,333, 333,333,333) + 333,333,333 
                     = 666,666,666
  
Result: Wait 323ms, next trade can go at 666ms
```

### Trade #3 (immediately after Trade #2)
```
Call limiter.acquire():
  nowNanos ≈ 333,333,333
  nextFreeTokenNanos = 666,666,666
  
  if (666,666,666 > 333,333,333) → TRUE, must wait!
  
  waitNanos = 666,666,666 - 333,333,333 = 333,333,333 (≈333ms)
  sleep(333ms)
  
  nextFreeTokenNanos = 1,000,000,000
  
Result: Wait 333ms, next trade can go at 1000ms (1 second)
```

## Why Not Use `intervalMs` Directly?

The code could theoretically recalculate on each call:
```java
// ❌ Inefficient approach
long waitTime = (intervalMs * 1_000_000) / maxTokens;
```

But pre-calculating `nanosPerToken` is:
- ✅ **More efficient** - calculate once, use many times
- ✅ **More accurate** - uses nanoseconds for precision
- ✅ **Cleaner code** - clear separation of initialization vs runtime

## Summary Table

| Config | intervalMs | maxTokens | nanosPerToken | Time Between Ops |
|--------|-----------|-----------|---------------|------------------|
| 100 trades/min | 60,000 ms | 100 | 600,000,000 | 600ms |
| 10 trades/sec | 1,000 ms | 10 | 100,000,000 | 100ms |
| 5 trades/sec | 1,000 ms | 5 | 200,000,000 | 200ms |
| 3 trades/sec | 1,000 ms | 3 | 333,333,333 | ~333ms |
| 1 trade/sec | 1,000 ms | 1 | 1,000,000,000 | 1000ms |

## Key Insight

```
intervalMs is the "bucket size"
maxTokens is "how many operations fit"
nanosPerToken is "how evenly they're distributed"

Think of it like:
  - Pizza (intervalMs) = 1000ms
  - Slices (maxTokens) = 5
  - Each slice (nanosPerToken) = 200ms
```

The `intervalMs` field is essential for calculating fair distribution, ensuring smooth rate limiting without bursts! 🎯

