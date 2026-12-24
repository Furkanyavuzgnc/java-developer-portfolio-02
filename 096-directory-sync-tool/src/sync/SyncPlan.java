// 096-SyncPlan.java
// Author: Furkan Yavuz Genç
// Description: All necessary steps in a safe order. Nothing is changed while
// the plan is created.

package sync;

import java.util.List;

public record SyncPlan(Snapshot source, Snapshot target, List<Action> actions) {

    public long count(Class<? extends Action> type) {
        return actions.stream().filter(type::isInstance).count();
    }

    public long bytesToCopy() {
        return actions.stream().mapToLong(action -> switch (action) {
            case Action.CopyNew copy -> copy.size();
            case Action.Update update -> update.size();
            default -> 0;
        }).sum();
    }
}
