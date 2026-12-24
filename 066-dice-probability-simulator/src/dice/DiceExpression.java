// 066-DiceExpression.java
// Author: Furkan Yavuz Genç
// Description: Reads dice notation such as "2d6+3" or "4d6k3" (roll four
// dice and keep the best three).

package dice;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record DiceExpression(int count, int sides, int keep, int bonus) {

    // Groups: dice count, sides, kept dice, bonus. Only the sides are required.
    private static final Pattern NOTATION = Pattern.compile("(\\d{0,2})d(\\d{1,3})(?:k(\\d{1,2}))?([+-]\\d{1,3})?");

    public DiceExpression {

        if (count < 1 || count > 10) {
            throw new IllegalArgumentException("Use between 1 and 10 dice.");
        }
        if (sides < 2 || sides > 100) {
            throw new IllegalArgumentException("A die needs between 2 and 100 sides.");
        }
        if (keep < 1 || keep > count) {
            throw new IllegalArgumentException("You can only keep between 1 and " + count + " dice.");
        }
    }

    public static DiceExpression parse(String text) {

        Matcher matcher = NOTATION.matcher(text.toLowerCase(Locale.ROOT).replace(" ", ""));

        if (!matcher.matches()) {
            throw new IllegalArgumentException("Use dice notation like 2d6, d20+5 or 4d6k3.");
        }

        int count = matcher.group(1).isEmpty() ? 1 : Integer.parseInt(matcher.group(1));
        int sides = Integer.parseInt(matcher.group(2));
        int keep = matcher.group(3) == null ? count : Integer.parseInt(matcher.group(3));
        int bonus = matcher.group(4) == null ? 0 : Integer.parseInt(matcher.group(4));

        return new DiceExpression(count, sides, keep, bonus);
    }

    // Roll all dice once and return the total of the kept dice.
    public int roll(Random random) {

        int[] rolls = new int[count];

        for (int i = 0; i < count; i++) {
            rolls[i] = random.nextInt(sides) + 1;
        }

        return total(rolls);
    }

    // Add the highest dice. The array is sorted, so they are at the end.
    int total(int[] rolls) {

        if (keep < count) {
            Arrays.sort(rolls);
        }

        int total = bonus;

        for (int i = count - keep; i < count; i++) {
            total += rolls[i];
        }

        return total;
    }

    public int min() {
        return keep + bonus;
    }

    public int max() {
        return keep * sides + bonus;
    }

    @Override
    public String toString() {
        return count + "d" + sides + (keep < count ? "k" + keep : "")
                + (bonus == 0 ? "" : bonus > 0 ? "+" + bonus : bonus);
    }
}
