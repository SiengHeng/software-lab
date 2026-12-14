
package edu.itc.se.lab01.task4;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class Main {

    private static final int DOWNLOADS = 500;

    public static void main(String[] args) throws Exception {

        countPrimes();
        runDownloads(false);
        runDownloads(true);
    }

    // Part 1: CPU-bound prime counting
    private static void countPrimes() throws Exception {
        final long LIMIT = 4_000_000;
        final int CHUNKS = 16;

        long start = System.nanoTime();
        long single = new PrimeCounter(0, LIMIT).call();
        long singleTime = (System.nanoTime() - start) / 1_000_000;

        System.out.printf(
                "single-threaded: %d primes in %d ms%n",
                single, singleTime
        );

        start = System.nanoTime();

        try (ExecutorService pool = Executors.newFixedThreadPool(
                Runtime.getRuntime().availableProcessors())) {

            List<Future<Long>> futures = new ArrayList<>();
            long chunkSize = LIMIT / CHUNKS;

            for (int i = 0; i < CHUNKS; i++) {
                long from = i * chunkSize;
                long to = (i == CHUNKS - 1) ? LIMIT : from + chunkSize;
                futures.add(pool.submit(new PrimeCounter(from, to)));
            }

            long total = 0;
            for (Future<Long> future : futures) {
                total += future.get();
            }

            long parallelTime = (System.nanoTime() - start) / 1_000_000;

            System.out.printf(
                    "pool (%d threads): %d primes in %d ms%n",
                    Runtime.getRuntime().availableProcessors(),
                    total, parallelTime
            );

            if (total != single) {
                throw new AssertionError("Prime counts do not match!");
            }
        }
    }

    // Part 2: I/O-bound downloads
    private static void runDownloads(boolean virtual) throws Exception {

        String label = virtual
                ? "virtual threads"
                : "fixed(20) platform threads";

        long start = System.nanoTime();

        try (ExecutorService executor = virtual
                ? Executors.newVirtualThreadPerTaskExecutor()
                : Executors.newFixedThreadPool(20)) {

            List<Future<String>> futures = new ArrayList<>();

            for (int i = 1; i <= DOWNLOADS; i++) {
                String url = "https://example.com/file-" + i;
                futures.add(executor.submit(new FakeDownload(url, i)));
            }

            int ok = 0;
            int failed = 0;
            int timedOut = 0;

            for (int i = 0; i < futures.size(); i++) {
                Future<String> future = futures.get(i);

                try {
                    if (i == 0) {
                        future.get(1, TimeUnit.SECONDS);
                    } else {
                        future.get();
                    }
                    ok++;

                } catch (TimeoutException e) {
                    future.cancel(true);
                    timedOut++;

                } catch (ExecutionException e) {
                    failed++;
                }
            }

            long elapsed = (System.nanoTime() - start) / 1_000_000;

            System.out.printf(
                    "downloads on %-28s: ok=%d failed=%d timedOut=%d in %d ms%n",
                    label, ok, failed, timedOut, elapsed
            );
        }
    }
}
