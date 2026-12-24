// 132-Match.java
// Author: Furkan Yavuz Genç
// Description: A found part of the text with its groups.

package regex;

public final class Match {

    private final String text;
    private final int[] slots;

    Match(CharSequence text, int[] slots) {
        this.text = text.toString();
        this.slots = slots;
    }

    public int start() {
        return slots[0];
    }

    public int end() {
        return slots[1];
    }

    public String value() {
        return group(0);
    }

    public int groupCount() {
        return slots.length / 2 - 1;
    }

    // Group 0 is the complete match. null: the group was not used.
    public String group(int number) {
        if (number < 0 || number > groupCount()) {
            throw new IndexOutOfBoundsException("There is no group " + number + ".");
        }
        int start = slots[2 * number];
        int end = slots[2 * number + 1];
        return start < 0 || end < 0 ? null : text.substring(start, end);
    }
}
