// 059-Item.java
// Author: Furkan Yavuz Genç
// Description: The items of the game with a description that is shown when
// the player examines them.

package adventure;

public enum Item {

    LANTERN("lantern", "An old oil lantern. It is full of oil."),
    ROPE("rope", "A strong rope, about ten meters long."),
    KEY("key", "A heavy iron key with a lion on it."),
    MAP("map", "A torn map. It says: 'The treasure sleeps behind the lion door.'"),
    CROWN("crown", "The golden crown of the lost king. This is what you came for!");

    private final String label;
    private final String description;

    Item(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }
}
