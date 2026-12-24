// 059-Game.java
// Author: Furkan Yavuz Genç
// Description: The game rules: moves the player, handles items and decides
// when the game is won.

package adventure;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class Game {

    private static final int LAMP_WARNING = 25;
    private static final int LAMP_LIFE = 30;

    private final Set<Item> inventory = EnumSet.noneOf(Item.class);

    private Room room = new GameWorld().start();
    private int moves;
    private boolean finished;

    public boolean isFinished() {
        return finished;
    }

    public String intro() {
        return "Find the lost crown and bring it back to the castle gate.\n"
                + "The oil of a lantern lasts for " + LAMP_LIFE + " moves. Type 'help' for commands.\n"
                + room.describe(hasLight());
    }

    // Run one command and return the text that the player should see.
    public String play(String input) {

        Command command = Command.parse(input);

        return switch (command.action()) {
            case GO -> go(command.target());
            case LOOK -> room.describe(hasLight());
            case TAKE -> take(command.target());
            case DROP -> drop(command.target());
            case USE -> use(command.target());
            case EXAMINE -> findItem(command.target(), inventory).map(Item::description)
                    .orElse("You can only examine things that you carry.");
            case INVENTORY -> inventory.isEmpty() ? "You carry nothing."
                    : "You carry: " + inventory.stream().map(Item::label)
                    .collect(Collectors.joining(", "));
            case HELP -> """
                    Commands:
                      north, east, south, west (or n, e, s, w)
                      look, take <item>, drop <item>, use <item>
                      examine <item>, inventory, quit""";
            case QUIT -> {
                finished = true;
                yield "You leave the castle without the crown.";
            }
            case UNKNOWN -> "I do not understand that. Type 'help' for commands.";
        };
    }

    private String go(String target) {

        Optional<Direction> direction = Command.findDirection(target);

        if (direction.isEmpty()) {
            return "Go where? Use north, east, south or west.";
        }

        Room next = room.exit(direction.get());

        if (next == null) {
            return "You cannot go that way.";
        }

        Room.Obstacle obstacle = room.obstacle(direction.get());

        if (obstacle != null) {
            return obstacle.blockedText();
        }

        room = next;
        moves++;

        String text = room.describe(hasLight());

        if (inventory.contains(Item.LANTERN)) {
            if (moves == LAMP_WARNING) {
                text += "\nYour lantern flickers. The oil is almost empty.";
            } else if (moves == LAMP_LIFE) {
                text += "\nYour lantern goes out. Without light you cannot search dark rooms anymore.";
            }
        }

        return text + checkVictory();
    }

    // The player wins by carrying the crown back to the first room.
    private String checkVictory() {

        if (inventory.contains(Item.CROWN) && room.name().equals("Castle Gate")) {
            finished = true;
            return "\n\nYou bring the crown home. YOU WIN! Moves: " + moves;
        }

        return "";
    }

    private String take(String target) {

        if (room.isDark() && !hasLight()) {
            return "It is too dark to find anything.";
        }

        return findItem(target, room.items()).map(item -> {
            room.items().remove(item);
            inventory.add(item);
            return "You take the " + item.label() + ".";
        }).orElse("There is no such item here.");
    }

    private String drop(String target) {

        return findItem(target, inventory).map(item -> {
            inventory.remove(item);
            room.items().add(item);
            return "You drop the " + item.label() + ".";
        }).orElse("You do not have that.");
    }

    private String use(String target) {

        Optional<Item> item = findItem(target, inventory);

        if (item.isEmpty()) {
            return "You do not have that.";
        }

        String solved = room.solveObstacle(item.get());

        if (solved == null) {
            return "Nothing happens.";
        }

        // The rope stays at the shaft, but the key can be kept.
        if (item.get() == Item.ROPE) {
            inventory.remove(Item.ROPE);
        }

        return solved;
    }

    // The lantern also lights the room when it stands on the floor.
    private boolean hasLight() {
        return moves < LAMP_LIFE
                && (inventory.contains(Item.LANTERN) || room.items().contains(Item.LANTERN));
    }

    private static Optional<Item> findItem(String name, Collection<Item> items) {
        return items.stream().filter(item -> item.label().equals(name)).findFirst();
    }
}
