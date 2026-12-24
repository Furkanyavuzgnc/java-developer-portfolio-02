// 075-Fork.java
// Author: Furkan Yavuz Genç
// Description: A fork that only one philosopher can hold. It remembers its
// owner for the deadlock report.

package dining;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class Fork {

    private final int number;
    private final ReentrantLock lock = new ReentrantLock();
    private volatile String owner = "nobody";

    public Fork(int number) {
        this.number = number;
    }

    public int number() {
        return number;
    }

    public String owner() {
        return owner;
    }

    // Wait until the fork is free. The wait can be interrupted.
    public void pickUp() throws InterruptedException {
        lock.lockInterruptibly();
        owner = Thread.currentThread().getName();
    }

    // Wait only for a limited time. Returns false when the fork was not free.
    public boolean tryPickUp(long milliseconds) throws InterruptedException {

        if (!lock.tryLock(milliseconds, TimeUnit.MILLISECONDS)) {
            return false;
        }

        owner = Thread.currentThread().getName();
        return true;
    }

    public void putDown() {
        owner = "nobody";
        lock.unlock();
    }
}
