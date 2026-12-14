
package edu.itc.se.lab01.task5;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

public class GracefulBank {

    static class Account {
        final int id;
        private long balance;
        final ReentrantLock lock = new ReentrantLock();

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

    static boolean transfer(Account a, Account b, long amount)
            throws InterruptedException {

        // Always acquire locks in ascending account ID order.
        Account first = a.id < b.id ? a : b;
        Account second = a.id < b.id ? b : a;

        boolean firstLocked = false;
        boolean secondLocked = false;

        try {
            firstLocked = first.lock.tryLock(10, TimeUnit.MILLISECONDS);

            if (!firstLocked) {
                return false;
            }

            secondLocked = second.lock.tryLock(10, TimeUnit.MILLISECONDS);

            if (!secondLocked) {
                return false;
            }

            if (a.balance() >= amount) {
                a.withdraw(amount);
                b.deposit(amount);
            }

            return true;

        } finally {
            if (secondLocked) {
                second.lock.unlock();
            }

            if (firstLocked) {
                first.lock.unlock();
            }
        }
    }

    public static void main(String[] args)
            throws InterruptedException {

        // Create four accounts with a total balance of 4000.
        Account[] accounts = new Account[4];

        for (int i = 0; i < accounts.length; i++) {
            accounts[i] = new Account(i, 1000);
        }

        int workerCount = 8;

        Thread[] workers = new Thread[workerCount];

        AtomicLong[] workerTransfers = new AtomicLong[workerCount];

        // Start eight worker threads.
        for (int w = 0; w < workerCount; w++) {

            final int workerId = w;

            workerTransfers[workerId] = new AtomicLong();

            workers[w] = new Thread(() -> {

                var random = ThreadLocalRandom.current();

                try {
                    // Keep working until interrupted.
                    while (!Thread.currentThread().isInterrupted()) {

                        Account a = accounts[random.nextInt(4)];

                        Account b;

                        // Make sure the two accounts are different.
                        do {
                            b = accounts[random.nextInt(4)];
                        } while (a == b);

                        boolean completed = transfer(
                                a,
                                b,
                                random.nextInt(1, 50)
                        );

                        if (completed) {
                            workerTransfers[workerId].incrementAndGet();
                        }
                    }

                } catch (InterruptedException e) {

                    // Restore the interrupt flag.
                    Thread.currentThread().interrupt();
                }

                System.out.println(
                        Thread.currentThread().getName()
                                + " stopped after "
                                + workerTransfers[workerId].get()
                                + " transfers"
                );

            }, "transfer-" + w);

            workers[w].start();
        }

        // Let workers run for two seconds.
        Thread.sleep(2000);

        System.out.println(
                "[main] interrupting 8 workers after 2000 ms"
        );

        // Interrupt all workers.
        for (Thread worker : workers) {
            worker.interrupt();
        }

        // Wait up to one second for each worker.
        for (Thread worker : workers) {
            worker.join(1000);
        }

        // Check whether all workers have stopped.
        boolean allStopped = true;

        for (Thread worker : workers) {
            if (worker.isAlive()) {
                allStopped = false;
            }
        }

        // Calculate the final balance.
        long total = 0;

        for (Account account : accounts) {
            total += account.balance();
        }

        System.out.println(
                "all workers stopped=" + allStopped
                        + " total=" + total
                        + " (expected 4000)"
        );
    }
}
