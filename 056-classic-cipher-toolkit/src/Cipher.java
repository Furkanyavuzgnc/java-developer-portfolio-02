// 056-Cipher.java
// Author: Furkan Yavuz Genç
// Description: The common interface of all ciphers. It also contains the
// shared helper for shifting a letter in the alphabet.

public interface Cipher {

    int ALPHABET_SIZE = 26;

    String name();

    String encrypt(String text);

    String decrypt(String text);

    // Shift an English letter and keep its case. Other characters
    // (spaces, digits, punctuation, Turkish letters) stay the same.
    static char shift(char symbol, int amount) {

        if (!isEnglishLetter(symbol)) {
            return symbol;
        }

        char first = Character.isUpperCase(symbol) ? 'A' : 'a';

        // floorMod always returns a positive result, even for negative shifts.
        return (char) (first + Math.floorMod(symbol - first + amount, ALPHABET_SIZE));
    }

    static boolean isEnglishLetter(char symbol) {
        return symbol >= 'A' && symbol <= 'Z' || symbol >= 'a' && symbol <= 'z';
    }
}
