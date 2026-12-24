// 123-Keys.java
// Author: Furkan Yavuz Genç
// Description: Creates, saves and loads Ed25519 keys. The private key is
// always encrypted with a password.

package signing;

import javax.crypto.Cipher;
import javax.crypto.EncryptedPrivateKeyInfo;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;

/*
 * The files use the common PEM format, so other programs such as OpenSSL can
 * read them too.
 */
public final class Keys {

    public static final int MIN_PASSWORD_LENGTH = 10;

    private static final String ENCRYPTION = "PBEWithHmacSHA256AndAES_256";
    private static final int ITERATIONS = 600_000;

    private Keys() {
    }

    public static KeyPair create() {
        try {
            return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    // CREATE_NEW never overwrites a key. Losing a key would be terrible.
    public static void savePublic(PublicKey key, Path file) throws IOException {
        Files.writeString(file, toPem("PUBLIC KEY", key.getEncoded()), StandardOpenOption.CREATE_NEW);
    }

    public static PublicKey loadPublic(Path file) throws IOException, SigningException {
        try {
            return KeyFactory.getInstance("Ed25519")
                    .generatePublic(new X509EncodedKeySpec(fromPem("PUBLIC KEY", Files.readString(file))));
        } catch (GeneralSecurityException e) {
            throw new SigningException("This file does not contain an Ed25519 public key.");
        }
    }

    public static void savePrivate(PrivateKey key, char[] password, Path file) throws IOException, SigningException {

        if (password.length < MIN_PASSWORD_LENGTH) {
            throw new SigningException("The password must have at least " + MIN_PASSWORD_LENGTH + " characters.");
        }

        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        byte[] iv = new byte[16];
        random.nextBytes(salt);
        random.nextBytes(iv);

        try {
            Cipher cipher = Cipher.getInstance(ENCRYPTION);
            cipher.init(Cipher.ENCRYPT_MODE, passwordKey(password),
                    new PBEParameterSpec(salt, ITERATIONS, new IvParameterSpec(iv)));

            // The settings are part of the file and are needed for decrypting.
            // PBES2 is the standard name for this kind of encryption.
            AlgorithmParameters parameters = AlgorithmParameters.getInstance("PBES2");
            parameters.init(cipher.getParameters().getEncoded());
            byte[] encoded = new EncryptedPrivateKeyInfo(parameters, cipher.doFinal(key.getEncoded())).getEncoded();
            Files.writeString(file, toPem("ENCRYPTED PRIVATE KEY", encoded), StandardOpenOption.CREATE_NEW);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static PrivateKey loadPrivate(Path file, char[] password) throws IOException, SigningException {

        byte[] encoded = fromPem("ENCRYPTED PRIVATE KEY", Files.readString(file));

        try {
            EncryptedPrivateKeyInfo info = new EncryptedPrivateKeyInfo(encoded);
            Cipher cipher = Cipher.getInstance(ENCRYPTION);
            cipher.init(Cipher.DECRYPT_MODE, passwordKey(password), info.getAlgParameters());
            return KeyFactory.getInstance("Ed25519").generatePrivate(info.getKeySpec(cipher));
        } catch (GeneralSecurityException | IOException e) {
            throw new SigningException("The password is wrong or the key file is damaged.");
        }
    }

    private static Key passwordKey(char[] password) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password);
        try {
            return SecretKeyFactory.getInstance(ENCRYPTION).generateSecret(spec);
        } finally {
            spec.clearPassword();
        }
    }

    // A short text that two people can compare on the phone.
    public static String fingerprint(PublicKey key) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getEncoded());
            return HexFormat.ofDelimiter(":").formatHex(hash, 0, 16);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toPem(String type, byte[] data) {
        String text = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(data);
        return "-----BEGIN " + type + "-----\n" + text + "\n-----END " + type + "-----\n";
    }

    private static byte[] fromPem(String type, String text) throws SigningException {

        String begin = "-----BEGIN " + type + "-----";
        String end = "-----END " + type + "-----";
        int start = text.indexOf(begin);
        int stop = text.indexOf(end);

        if (start < 0 || stop < start) {
            throw new SigningException("The file does not contain a block with the title " + type + ".");
        }

        try {
            return Base64.getMimeDecoder().decode(text.substring(start + begin.length(), stop).strip());
        } catch (IllegalArgumentException e) {
            throw new SigningException("The key file is damaged.");
        }
    }
}
