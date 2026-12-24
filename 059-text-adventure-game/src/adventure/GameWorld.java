// 059-GameWorld.java
// Author: Furkan Yavuz Genç
// Description: Builds the map of the castle: rooms, connections, items and
// obstacles.

package adventure;

public final class GameWorld {

    private final Room start;

    public GameWorld() {

        Room gate = new Room("Castle Gate",
                "You stand in front of a ruined castle. The wind is cold.", false);
        Room courtyard = new Room("Courtyard",
                "Grass grows between the stones. A dry well is in the middle.", false);
        Room stable = new Room("Stable",
                "The horses are long gone, but some equipment is still here.", false);
        Room library = new Room("Library",
                "Dusty books cover the walls. One table has been used recently.", false);
        Room well = new Room("Bottom of the Well",
                "You are at the bottom of the dry well. Something shines in the mud.", true);
        Room hall = new Room("Great Hall",
                "Broken banners hang from the ceiling. A door with a lion is to the north.", false);
        Room treasury = new Room("Treasury",
                "Empty chests everywhere. The robbers missed only one thing.", true);

        gate.connect(Direction.NORTH, courtyard);
        courtyard.connect(Direction.EAST, stable);
        courtyard.connect(Direction.WEST, library);
        courtyard.connect(Direction.NORTH, hall);
        stable.connect(Direction.SOUTH, well);
        hall.connect(Direction.NORTH, treasury);

        stable.block(Direction.SOUTH, new Room.Obstacle(Item.ROPE,
                "A tunnel ends at a deep shaft into the well. You need something to climb down.",
                "You tie the rope to a beam. Now you can climb down to the south."));
        hall.block(Direction.NORTH, new Room.Obstacle(Item.KEY,
                "The lion door is locked.",
                "The key turns with a loud click. The lion door is open."));

        gate.items().add(Item.LANTERN);
        library.items().add(Item.MAP);
        stable.items().add(Item.ROPE);
        well.items().add(Item.KEY);
        treasury.items().add(Item.CROWN);

        start = gate;
    }

    public Room start() {
        return start;
    }
}
