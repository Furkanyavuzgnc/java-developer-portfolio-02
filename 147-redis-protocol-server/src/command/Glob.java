// 147-Glob.java
// Author: Furkan Yavuz Genç
// Description: Patterns with * and ? for the command KEYS.

package command;

final class Glob {

    private Glob() {
    }

    // Only the last star is tried again. Trying all of them would need years for
    // a pattern like "a*a*a*a*a*b", and the whole server would wait.
    static boolean matches(String pattern, String text) {

        int p = 0;
        int t = 0;
        int star = -1;
        int starText = 0;

        while (t < text.length()) {
            if (p < pattern.length() && pattern.charAt(p) == '*') {
                star = p++;
                starText = t;
            } else if (p < pattern.length() && (pattern.charAt(p) == '?' || pattern.charAt(p) == text.charAt(t))) {
                p++;
                t++;
            } else if (star >= 0) {
                p = star + 1;
                t = ++starText;
            } else {
                return false;
            }
        }

        while (p < pattern.length() && pattern.charAt(p) == '*') {
            p++;
        }
        return p == pattern.length();
    }
}
