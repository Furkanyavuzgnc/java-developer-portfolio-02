// 129-Priority.java
// Author: Furkan Yavuz Genç
// Description: The importance of a task and its color.

package kanban.model;

public enum Priority {

    LOW("#5aa469"),
    NORMAL("#3f7cac"),
    HIGH("#d1495b");

    private final String color;

    Priority(String color) {
        this.color = color;
    }

    public String color() {
        return color;
    }
}
