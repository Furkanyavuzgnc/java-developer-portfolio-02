// 056-AtbashCipher.java
// Author: Furkan Yavuz Genç
// Description: The Atbash cipher mirrors the alphabet: A becomes Z, B
// becomes Y and so on. It needs no key.

public class AtbashCipher implements Cipher {

    @Override
    public String name() {
        return "Atbash";
    }

    @Override
    public String encrypt(String text) {

        StringBuilder result = new StringBuilder(text.length());

        for (char symbol : text.toCharArray()) {

            if (symbol >= 'A' && symbol <= 'Z') {
                result.append((char) ('Z' - (symbol - 'A')));
            } else if (symbol >= 'a' && symbol <= 'z') {
                result.append((char) ('z' - (symbol - 'a')));
            } else {
                result.append(symbol);
            }
        }

        return result.toString();
    }

    // Mirroring twice gives the original text.
    @Override
    public String decrypt(String text) {
        return encrypt(text);
    }
}
