// 075-OrderedForksStrategy.java
// Author: Furkan Yavuz Genç
// Description: Solution 1: always take the fork with the smaller number
// first. A circle of waiting threads becomes impossible.

package dining;

public class OrderedForksStrategy implements EatingStrategy {

    @Override
    public String name() {
        return "Ordered forks";
    }

    @Override
    public void eat(Fork left, Fork right, Runnable meal) throws InterruptedException {

        // The last philosopher now starts with the right fork.
        // This breaks the circular wait.
        Fork first = left.number() < right.number() ? left : right;
        Fork second = first == left ? right : left;

        first.pickUp();

        try {
            Thread.sleep(5);
            second.pickUp();

            try {
                meal.run();
            } finally {
                second.putDown();
            }
        } finally {
            first.putDown();
        }
    }
}
