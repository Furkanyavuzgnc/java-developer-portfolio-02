// 075-DinnerResult.java
// Author: Furkan Yavuz Genç
// Description: The result of a dinner: meals per philosopher and the state
// of the forks if a deadlock was detected.

package dining;

import java.util.List;

public record DinnerResult(String strategy, List<Integer> meals, boolean deadlocked,
                           List<String> forkOwners, long milliseconds) {

    public int totalMeals() {
        return meals.stream().mapToInt(Integer::intValue).sum();
    }
}
