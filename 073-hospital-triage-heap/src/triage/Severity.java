// 073-Severity.java
// Author: Furkan Yavuz Genç
// Description: The five triage levels with the longest acceptable waiting
// time.

package triage;

public enum Severity {

    IMMEDIATE(0), VERY_URGENT(10), URGENT(60), STANDARD(120), NON_URGENT(240);

    private final int maxWaitMinutes;

    Severity(int maxWaitMinutes) {
        this.maxWaitMinutes = maxWaitMinutes;
    }

    public int maxWaitMinutes() {
        return maxWaitMinutes;
    }

    // Users enter 1 (most urgent) to 5.
    public static Severity ofLevel(int level) {

        if (level < 1 || level > values().length) {
            throw new IllegalArgumentException("The level must be between 1 and 5.");
        }

        return values()[level - 1];
    }

    public int level() {
        return ordinal() + 1;
    }
}
