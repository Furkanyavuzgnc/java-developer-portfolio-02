// 106-CodeGenerator.java
// Author: Furkan Yavuz Genç
// Description: Creates random codes. Consecutive numbers would allow anybody
// to guess all links.

package shortener.link;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class CodeGenerator {

    // Without 0, O, 1, l and I, because they look too similar.
    private static final String ALPHABET = "23456789abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int LENGTH = 7;

    private final SecureRandom random = new SecureRandom();

    public String next() {

        StringBuilder code = new StringBuilder();

        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }

        return code.toString();
    }
}
