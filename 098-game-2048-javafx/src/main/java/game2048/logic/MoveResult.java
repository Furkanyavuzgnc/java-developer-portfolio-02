// 098-MoveResult.java
// Author: Furkan Yavuz Genç
// Description: Everything that happened in one turn. The view uses it to
// play the animations.

package game2048.logic;

import java.util.List;
import java.util.Map;

public record MoveResult(List<TileMove> moves, Map<Position, Tile> createdByMerge,
                         Map<Position, Tile> added, int points) {

    // A turn that changes nothing does not count.
    public boolean isChange() {
        return !moves.isEmpty();
    }
}
