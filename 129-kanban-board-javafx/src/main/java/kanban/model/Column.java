// 129-Column.java
// Author: Furkan Yavuz Genç
// Description: The columns of the board.

package kanban.model;

public enum Column {

    TODO("To Do"),
    DOING("In Progress"),
    DONE("Done");

    private final String title;

    Column(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
