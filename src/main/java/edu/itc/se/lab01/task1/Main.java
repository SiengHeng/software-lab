
package edu.itc.se.lab01.task1;

public class Main {

    /*
     * start() creates a separate thread, allowing tasks
     * to execute concurrently.
     *
     * run() executes directly on the main thread.
     * Therefore, sequential mode finishes each countdownf
     * before starting the next one.
     */

    public static void main(String[] args) throws InterruptedException {

        boolean sequential = args.length > 0
                && args[0].equals("--sequential");

        Thread apollo = new Countdown("apollo");

        Thread gemini = new Thread(
                new CountdownTask(), "gemini"
        );

        Thread mercury = new Thread(
                () -> new CountdownTask().run(), "mercury"
        );

        Thread artemis = Thread.ofVirtual()
                .name("artemis")
                .unstarted(new CountdownTask());

        Thread[] threads = {
                apollo, gemini, mercury, artemis
        };

        if (sequential) {
            for (Thread thread : threads) {
                thread.run();
            }
        } else {
            for (Thread thread : threads) {
                thread.start();
            }
        }

        System.out.println("Mission control: all launched");

        for (Thread thread : threads) {
            thread.join();
        }

        System.out.println("Mission control: all landed");

        for (Thread thread : threads) {
            System.out.printf(
                    "%-8s virtual=%-5b state=%s%n",
                    thread.getName(),
                    thread.isVirtual(),
                    thread.getState()
            );
        }
    }
}
