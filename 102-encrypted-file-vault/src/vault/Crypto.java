// 102-Crypto.java
// Author: Furkan Yavuz Genç
// Description: All cryptographic operations. Only algorithms of the Java
// library are used, nothing is self-made.

package vault;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

final class Crypto {

    static final int KEY_BYTES = 32;
    static final int NONCE_BYTES = 12;
    static final int TAG_BYTES = 16;

    private static final SecureRandom RANDOM = new SecureRandom();

    private Crypto() {
    }

    static byte[] randomBytes(int count) {
        byte[] bytes = new byte[count];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    // PBKDF2 is slow on purpose. One calculation is no problem for the owner,
    // but millions of guesses take an attacker a very long time.
    static byte[] keyFromPassword(char[] password, byte[] salt, int iterations) {

        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BYTES * 8);

        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }

    // AES-GCM encrypts and also protects against changes. The context is not
    // secret, but the text can only be decrypted with the same context.
    static byte[] encrypt(byte[] key, byte[] nonce, byte[] plain, int length, byte[] context) {
        try {
            return cipher(Cipher.ENCRYPT_MODE, key, nonce, context).doFinal(plain, 0, length);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    // Returns null when the key is wrong or the data was changed.
    static byte[] decrypt(byte[] key, byte[] nonce, byte[] encrypted, int length, byte[] context) {
        try {
            return cipher(Cipher.DECRYPT_MODE, key, nonce, context).doFinal(encrypted, 0, length);
        } catch (AEADBadTagException e) {
            return null;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Cipher cipher(int mode, byte[] key, byte[] nonce, byte[] context) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BYTES * 8, nonce));
        cipher.updateAAD(context);
        return cipher;
    }

    // Encrypt small data with a random nonce, which is stored in front of it.
    static byte[] seal(byte[] key, byte[] plain, byte[] context) {

        byte[] nonce = randomBytes(NONCE_BYTES);
        byte[] encrypted = encrypt(key, nonce, plain, plain.length, context);
        byte[] result = Arrays.copyOf(nonce, NONCE_BYTES + encrypted.length);
        System.arraycopy(encrypted, 0, result, NONCE_BYTES, encrypted.length);
        return result;
    }

    static byte[] open(byte[] key, byte[] sealed, byte[] context) {

        if (sealed.length < NONCE_BYTES + TAG_BYTES) {
            return null;
        }

        byte[] nonce = Arrays.copyOf(sealed, NONCE_BYTES);
        byte[] encrypted = Arrays.copyOfRange(sealed, NONCE_BYTES, sealed.length);
        return decrypt(key, nonce, encrypted, encrypted.length, context);
    }
}
