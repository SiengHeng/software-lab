
package edu.itc.se.lab01.task5;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

public class OrderedBank {

    static final class Account {
        final int id;
        private long balance;

        Account(int id, long balance) {
            this.id = id;
            this.balance = balance;
        }

        long balance() {
            return balance;
        }

        void withdraw(long amount) {
            balance -= amount;
        }

        void deposit(long amount) {
            balance += amount;
        }
    }

    static final AtomicLong transfers = new AtomicLong();

    // Always lock accounts in ascending ID order.
    static void transfer(Account a, Account b, long amount) {
        Account first = a.id < b.id ? a : b;
        Account second = a.id < b.id ? b : a;

        synchronized (first) {
            synchronized (second) {
                if (a.balance() >= amount) {
                    a.withdraw(amount);
                    b.deposit(amount);
                }

                transfers.incrementAndGet();
            }
        }
    }

    public static void main(String[] args)
            throws InterruptedException {

        Account[] accounts = new Account[4];

        for (int i = 0; i < accounts.length; i++) {
            accounts[i] = new Account(i, 1000);
        }

        int threadCount = 8;
        int iterations = 100_000;

        Thread[] workers = new Thread[threadCount];

        long start = System.nanoTime();

        for (int w = 0; w < threadCount; w++) {
            workers[w] = new Thread(() -> {
                var random = ThreadLocalRandom.current();

                for (int i = 0; i < iterations; i++) {
                    Account a = accounts[random.nextInt(4)];
                    Account b;

                    // Always select two different accounts.
                    do {
                        b = accounts[random.nextInt(4)];
                    } while (a == b);

                    transfer(a, b, random.nextInt(1, 50));
                }
            }, "ordered-transfer-" + w);

            workers[w].start();
        }

        for (Thread worker : workers) {
            worker.join();
        }

        long total = 0;

        for (Account account : accounts) {
            total += account.balance();
        }

        long elapsed = (System.nanoTime() - start) / 1_000_000;

        System.out.printf(
                "transfers=%d total=%d (expected 4000) in %d ms%n",
                transfers.get(), total, elapsed
        );
    }
}
