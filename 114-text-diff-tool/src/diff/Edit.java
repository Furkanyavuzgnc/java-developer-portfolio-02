// 114-Edit.java
// Author: Furkan Yavuz Genç
// Description: One step of a difference. The numbers are positions in the
// old and the new list.

package diff;

public record Edit(Kind kind, int oldIndex, int newIndex) {

    public enum Kind {
        KEEP, DELETE, INSERT
    }
}
