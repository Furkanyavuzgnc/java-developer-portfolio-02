// 122-Line.java
// Author: Furkan Yavuz Genç
// Description: A line of the file with its prepared key.

package sorting;

record Line(String text, String key, double number) {

    // An estimate of the memory: two bytes for each character, the objects and
    // the place in the list. It should rather be too high than too low.
    long memory() {
        return 120 + 2L * text.length() + (key == text ? 0 : 56 + 2L * key.length());
    }
}
