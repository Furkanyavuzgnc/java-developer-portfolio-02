// 056-VigenereCipher.java
// Author: Furkan Yavuz Genç
// Description: The Vigenere cipher uses a keyword, so that the same letter
// can be encrypted in different ways.

import java.util.Locale;

public class VigenereCipher implements Cipher {

    private final String keyword;

    public VigenereCipher(String keyword) {

        if (keyword.isEmpty() || !keyword.chars().allMatch(c -> Cipher.isEnglishLetter((char) c))) {
            throw new IllegalArgumentException("The keyword must contain only English letters.");
        }

        this.keyword = keyword.toUpperCase(Locale.ROOT);
    }

    @Override
    public String name() {
        return "Vigenere (keyword " + keyword + ")";
    }

    @Override
    public String encrypt(String text) {
        return apply(text, 1);
    }

    @Override
    public String decrypt(String text) {
        return apply(text, -1);
    }

    // Every keyword letter defines a shift: A = 0, B = 1, C = 2 ...
    private String apply(String text, int direction) {

        StringBuilder result = new StringBuilder(text.length());
        int keyIndex = 0;

        for (char symbol : text.toCharArray()) {

            int amount = keyword.charAt(keyIndex % keyword.length()) - 'A';
            result.append(Cipher.shift(symbol, direction * amount));

            // Only letters use up a keyword letter.
            if (Cipher.isEnglishLetter(symbol)) {
                keyIndex++;
            }
        }

        return result.toString();
    }
}
