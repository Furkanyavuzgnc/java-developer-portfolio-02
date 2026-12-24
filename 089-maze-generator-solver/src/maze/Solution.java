// 089-Solution.java
// Author: Furkan Yavuz Genç
// Description: The found path and the order in which the cells were visited.
// The order is used for the animation.

package maze;

import java.util.List;

public record Solution(List<Cell> path, List<Cell> visited) {

    public int steps() {
        return path.size() - 1;
    }
}
