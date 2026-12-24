// 075-NaiveStrategy.java
// Author: Furkan Yavuz Genç
// Description: The wrong solution: everybody takes the left fork first. If
// all do it at the same time, nobody can continue.

package dining;

public class NaiveStrategy implements EatingStrategy {

    @Override
    public String name() {
        return "Naive (left fork first)";
    }

    @Override
    public void eat(Fork left, Fork right, Runnable meal) throws InterruptedException {

        left.pickUp();

        try {
            // This short break makes the deadlock almost certain.
            Thread.sleep(5);
            right.pickUp();

            try {
                meal.run();
            } finally {
                right.putDown();
            }
        } finally {
            left.putDown();
        }
    }
}
