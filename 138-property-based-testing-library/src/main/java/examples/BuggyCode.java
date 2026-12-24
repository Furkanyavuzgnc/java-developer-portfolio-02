// 138-BuggyCode.java
// Author: Furkan Yavuz Genç
// Description: Small methods with mistakes that are easy to overlook.

package examples;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

final class BuggyCode {

    private BuggyCode() {
    }

    // The sum of two large numbers does not fit into an int.
    static int average(int a, int b) {
        return (a + b) / 2;
    }

    // A set removes numbers that appear twice.
    static List<Integer> sort(List<Integer> numbers) {
        return new ArrayList<>(new TreeSet<>(numbers));
    }

    // "3a" and "aaa": a digit in the text is confused with a counter.
    static String compress(String text) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int end = i;
            while (end < text.length() && text.charAt(end) == text.charAt(i)) {
                end++;
            }
            result.append(end - i > 1 ? String.valueOf(end - i) : "").append(text.charAt(i));
            i = end;
        }
        return result.toString();
    }

    static String expand(String text) {
        StringBuilder result = new StringBuilder();
        int count = 0;
        for (char c : text.toCharArray()) {
            if (c >= '0' && c <= '9') {
                count = count * 10 + c - '0';
            } else {
                result.append(String.valueOf(c).repeat(Math.max(1, count)));
                count = 0;
            }
        }
        return result.toString();
    }
}
