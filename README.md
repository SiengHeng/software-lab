
## Task 2: Fixing a Race Condition

### 1. UnsafeCounter Results

UnsafeCounter uses count++ without protection.
When many threads update the counter together,
some updates are lost.

Expected value: 8,000,000.

| Run | Actual Value | Correct |
|---|---:|---|
| 1 | 2,914,808 | No |
| 2 | 1,997,897 | No |
| 3 | 1,192,003 | No |

### 2. Benchmark Results

Eight threads each perform 1,000,000 increments.

| Counter | Run 1 | Run 2 | Run 3 |
|---|---:|---:|---:|
| UnsafeCounter | 20 ms | 15 ms | 14 ms |
| SynchronizedCounter | 84 ms | 83 ms | 78 ms |
| LockCounter | 69 ms | 73 ms | 68 ms |
| AtomicCounter | 160 ms | 166 ms | 164 ms |
| LongAdderCounter | 9 ms | 10 ms | 10 ms |

All correct counters reached 8,000,000.

### 3. How Each Counter Works

- SynchronizedCounter: Only one thread can update at a time.
- LockCounter: Uses a lock to protect the counter.
- AtomicCounter: Uses AtomicLong for safe updates.
- LongAdderCounter: Reduces competition between threads.

### 4. Why Must get() Also Be Synchronized?

Without synchronization, one thread may not see the latest
counter value. Synchronizing get() helps make sure it reads
the correct value.

### 5. Conclusion

The experiment shows that count++ is unsafe when many
threads update the same counter.

The other four implementations fix this problem.
LongAdder was the fastest in my tests.

### Task 3: Producer-Consumer

I created a bounded buffer using `ArrayDeque` with a fixed capacity of 5. Two producers create 100 orders, and three consumers process them.

I also tested Java's built-in `ArrayBlockingQueue`. Both implementations processed all 100 orders successfully.

**Experiment:**
I changed `while` to `if` and `notifyAll()` to `notify()`. All 20 test runs finished successfully, but this does not guarantee the code is safe.

- `while` checks the condition again after waking up.
- `notifyAll()` wakes all waiting threads.
- `if` and `notify()` can cause problems depending on thread timing.

I restored the correct implementation using `while` and `notifyAll()`.

### Task 4: Thread Pools, Future and Virtual Threads

**1. Prime Counting**

I counted prime numbers below 4,000,000 using one thread and a thread pool with 16 chunks.

| Method | Prime Count | Time |
|---|---:|---:|
| Single-threaded | 283,146 | 301 ms |
| Thread pool (10 threads) | 283,146 | 82 ms |

Both methods returned the same result. The thread pool was faster because it divided the work among multiple threads.

**2. Fake Downloads**

I tested 500 downloads using a fixed pool of 20 platform threads and virtual threads.

| Method | Successful | Failed | Timeout | Time |
|---|---:|---:|---:|---:|
| Fixed pool | 489 | 10 | 1 | 5,094 ms |
| Virtual threads | 489 | 10 | 1 | 1,014 ms |

**3. Explanation**

- `ExecutorService` manages and runs tasks.
- `Callable` allows a task to return a result.
- `Future` allows us to get the result later.
- `ExecutionException` handles failed tasks.
- `TimeoutException` handles tasks that take too long.
- Virtual threads are lightweight and work well for tasks that spend time waiting, such as network downloads.

All executors are closed automatically using try-with-resources.