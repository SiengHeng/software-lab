
package edu.itc.se.lab01.task3;

import java.util.Random;

public class Producer implements Runnable {

    private final OrderQueue queue;
    private final int producerId;
    private final int numberOfOrders;
    private final Random random = new Random();

    public Producer(OrderQueue queue, int producerId,
                    int numberOfOrders) {
        this.queue = queue;
        this.producerId = producerId;
        this.numberOfOrders = numberOfOrders;
    }

    @Override
    public void run() {
        try {
            for (int i = 1; i <= numberOfOrders; i++) {

                int id = (producerId - 1) * numberOfOrders + i;

                Order order = new Order(
                        id, "item-" + id, random.nextInt(5) + 1
                );

                queue.put(order);

                Thread.sleep(random.nextInt(21));
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
