
package edu.itc.se.lab01.task3;

import java.util.concurrent.atomic.AtomicInteger;

public class Main2 {

    public static void main(String[] args)
            throws InterruptedException {

        OrderQueue queue = new BlockingOrderQueue(5);

        AtomicInteger processed = new AtomicInteger(0);

        Thread[] consumers = new Thread[3];

        for (int i = 0; i < 3; i++) {
            consumers[i] = new Thread(
                    new Consumer(queue, processed),
                    "consumer-" + (i + 1)
            );
            consumers[i].start();
        }

        Thread producer1 = new Thread(
                new Producer(queue, 1, 50),
                "producer-1"
        );

        Thread producer2 = new Thread(
                new Producer(queue, 2, 50),
                "producer-2"
        );

        producer1.start();
        producer2.start();

        producer1.join();
        producer2.join();

        // Send one poison pill to each consumer.
        for (int i = 0; i < 3; i++) {
            queue.put(new Order(-1, "POISON", 0));
        }

        for (Thread consumer : consumers) {
            consumer.join();
        }

        System.out.println(
                "Total processed: " + processed.get()
                        + " (expected 100)"
        );

        if (processed.get() != 100) {
            throw new AssertionError("Incorrect processed order count!");
        }
    }
}
