// 082-Card.java
// Author: Furkan Yavuz Genç
// Description: A card with an observable state. The view listens to the
// state and starts the matching animation.

package memory.game;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

public class Card {

    public enum State {
        HIDDEN, OPEN, MATCHED
    }

    private final int symbol;

    // The wrapper can be changed only here, others get a read-only view.
    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(State.HIDDEN);

    Card(int symbol) {
        this.symbol = symbol;
    }

    public int symbol() {
        return symbol;
    }

    public State getState() {
        return state.get();
    }

    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    void setState(State newState) {
        state.set(newState);
    }
}
