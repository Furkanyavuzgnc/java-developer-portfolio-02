// 075-EatingStrategy.java
// Author: Furkan Yavuz Genç
// Description: Decides how a philosopher takes both forks. The strategies
// differ only in how they deal with deadlocks.

package dining;

public interface EatingStrategy {

    String name();

    // Take both forks, run the meal and put the forks down again.
    void eat(Fork left, Fork right, Runnable meal) throws InterruptedException;
}
