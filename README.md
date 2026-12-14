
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

## Task 5: Diagnosing a Deadlock and Shutting Down Gracefully

### 1. Reproducing the deadlock

In `Bank.java`, the transfer method locks the source account first and the destination account second. Different threads can acquire these locks in opposite orders, causing a circular wait.

I ran the program and used `jps -l` to find its process ID. Then I used `jstack` to capture the thread dump.

The `deadlock.txt` file contains the message:

```text
Found one Java-level deadlock:
```

The report showed that `transfer-0` and `transfer-1` were waiting for locks held by each other.

### 2. Deadlock watchdog

I added a daemon watchdog thread using `ManagementFactory.getThreadMXBean().findDeadlockedThreads()`.

The watchdog checks for deadlocked threads every second and prints their names when a deadlock is detected.

Example:

```text
[watchdog] DEADLOCK detected between:
 - transfer-0
 - transfer-2
 - transfer-1
```

### 3. Fix A: OrderedBank

I created `OrderedBank.java` to prevent deadlocks.

The program always locks the account with the smaller ID first, followed by the account with the larger ID. This prevents circular waiting.

Test result:

```text
transfers=800000 total=4000 (expected 4000) in 56 ms
```

### 4. Fix B: TryLockBank

I created `TryLockBank.java` using `ReentrantLock`.

The program uses `tryLock(10, MILLISECONDS)` to acquire both account locks. If a lock cannot be acquired, it releases any acquired lock and retries after a random back-off.

Test result:

```text
transfers=800000 retries=0 total=4000 (expected 4000) in 63 ms
```

No retries were needed during this run because all lock attempts succeeded.

### 5. Graceful shutdown

I created `GracefulBank.java` to demonstrate cooperative thread cancellation.

Eight worker threads continuously transfer money while checking their interrupt status. After two seconds, the main thread interrupts all workers and waits for them to finish.

The workers restore their interrupt flag when an `InterruptedException` occurs.

Test result:

```text
[main] interrupting 8 workers after 2000 ms
all workers stopped=true total=4000 (expected 4000)
```

All eight workers stopped successfully, and the total account balance remained 4,000.

### Conclusion

I learned how deadlocks happen through circular waiting and how to detect them using `jstack` and a watchdog thread. I also learned two ways to prevent deadlocks: consistent lock ordering and `tryLock()`. Finally, I practiced stopping threads safely using interruption.