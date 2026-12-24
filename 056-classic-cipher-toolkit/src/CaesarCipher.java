// 056-CaesarCipher.java
// Author: Furkan Yavuz Genç
// Description: The Caesar cipher moves every letter by the same number of
// positions in the alphabet.

public class CaesarCipher implements Cipher {

    private final int shift;

    public CaesarCipher(int shift) {
        this.shift = Math.floorMod(shift, ALPHABET_SIZE);
    }

    @Override
    public String name() {
        return "Caesar (shift " + shift + ")";
    }

    @Override
    public String encrypt(String text) {
        return shiftAll(text, shift);
    }

    @Override
    public String decrypt(String text) {
        return shiftAll(text, -shift);
    }

    private String shiftAll(String text, int amount) {

        StringBuilder result = new StringBuilder(text.length());

        for (char symbol : text.toCharArray()) {
            result.append(Cipher.shift(symbol, amount));
        }

        return result.toString();
    }
}
