// 104-PoolDemo.java
// Author: Furkan Yavuz Genç
// Description: Shows how the pool grows, shrinks, reports errors and shuts
// down.

package pool;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;

public class PoolDemo {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("===== CUSTOM THREAD POOL =====");
        SimpleThreadPool pool = new SimpleThreadPool("worker", 2, 4, 3, 300, FullPolicy.REJECT);

        System.out.println("\n1. Two core threads, a queue for three tasks and at most four threads:");
        List<Task<Integer>> tasks = new ArrayList<>();

        for (int i = 1; i <= 9; i++) {
            int number = i;
            try {
                tasks.add(pool.submit(() -> {
                    Thread.sleep(200);
                    System.out.println("   Task " + number + " was done by " + Thread.currentThread().getName());
                    return number * number;
                }));
                System.out.println("   Task " + i + " accepted: " + pool.stats());
            } catch (RejectedExecutionException e) {
                System.out.println("   Task " + i + " rejected: " + e.getMessage());
            }
        }

        int sum = 0;

        for (Task<Integer> task : tasks) {
            try {
                sum += task.get();
            } catch (ExecutionException e) {
                System.out.println("   Unexpected problem: " + e.getCause());
            }
        }

        System.out.println("   Sum of all results: " + sum);

        System.out.println("\n2. Extra threads end after 300 ms without work:");
        Thread.sleep(700);
        System.out.println("   " + pool.stats());

        System.out.println("\n3. An exception does not destroy the thread:");
        Task<Integer> broken = pool.submit(() -> 1 / 0);

        try {
            broken.get();
        } catch (ExecutionException e) {
            System.out.println("   get() reports: " + e.getCause());
        }

        System.out.println("\n4. A graceful shutdown finishes the waiting tasks:");

        for (int i = 1; i <= 4; i++) {
            int number = i;
            pool.submit(() -> System.out.println("   Last task " + number));
        }

        pool.shutdown();
        System.out.println("   All threads ended: " + pool.awaitTermination(2000) + ", " + pool.stats());
    }
}
