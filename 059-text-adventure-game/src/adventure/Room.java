// 059-Room.java
// Author: Furkan Yavuz Genç
// Description: A room with exits, items and optional obstacles. An exit can
// be locked until the player uses the right item.

package adventure;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class Room {

    // An obstacle blocks an exit until the needed item is used.
    public record Obstacle(Item neededItem, String blockedText, String solvedText) {
    }

    private final String name;
    private final String description;
    private final boolean dark;

    // EnumMap and EnumSet are fast collections for enum values.
    private final Map<Direction, Room> exits = new EnumMap<>(Direction.class);
    private final Map<Direction, Obstacle> obstacles = new EnumMap<>(Direction.class);
    private final Set<Item> items = EnumSet.noneOf(Item.class);

    public Room(String name, String description, boolean dark) {
        this.name = name;
        this.description = description;
        this.dark = dark;
    }

    // Connect two rooms in both directions.
    public void connect(Direction direction, Room other) {
        exits.put(direction, other);
        other.exits.put(direction.opposite(), this);
    }

    public void block(Direction direction, Obstacle obstacle) {
        obstacles.put(direction, obstacle);
    }

    // Remove the obstacle that needs this item. Returns its text or null.
    public String solveObstacle(Item item) {

        for (Map.Entry<Direction, Obstacle> entry : obstacles.entrySet()) {
            if (entry.getValue().neededItem() == item) {

                // Read the text first: the entry is not valid after the removal.
                String solvedText = entry.getValue().solvedText();
                obstacles.remove(entry.getKey());
                return solvedText;
            }
        }

        return null;
    }

    public Room exit(Direction direction) {
        return exits.get(direction);
    }

    public Obstacle obstacle(Direction direction) {
        return obstacles.get(direction);
    }

    public Set<Item> items() {
        return items;
    }

    public String name() {
        return name;
    }

    public boolean isDark() {
        return dark;
    }

    // Describe the room, or almost nothing if the player cannot see.
    public String describe(boolean hasLight) {

        StringBuilder text = new StringBuilder("\n--- " + name + " ---\n");

        if (dark && !hasLight) {
            text.append("It is pitch dark. You cannot see anything here.");
        } else {
            text.append(description);

            if (!items.isEmpty()) {
                text.append("\nYou see: ").append(items.stream()
                        .map(Item::label).collect(Collectors.joining(", ")));
            }
        }

        return text.append("\nExits: ").append(exits.keySet().stream()
                .map(direction -> direction.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "))).toString();
    }
}
