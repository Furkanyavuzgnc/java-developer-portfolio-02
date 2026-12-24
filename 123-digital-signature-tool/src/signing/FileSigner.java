// 123-FileSigner.java
// Author: Furkan Yavuz Genç
// Description: Signs files and checks signatures.

package signing;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

/*
 * A signature file contains:
 *
 *   SIGNATURE-V1
 *   signed-at: 2026-01-31T10:15:30Z
 *   sha-512: (hash of the file)
 *   signature: (signature of the three lines above)
 *
 * Ed25519 needs the complete data in memory. Signing the hash instead allows
 * files of any size. The time is signed too, so it cannot be changed later.
 */
public final class FileSigner {

    private static final String TITLE = "SIGNATURE-V1";

    public sealed interface Result {

        record Valid(Instant signedAt) implements Result {
        }

        record Invalid(String reason) implements Result {
        }
    }

    private FileSigner() {
    }

    public static void sign(Path file, PrivateKey key, Path signatureFile, Instant now) throws IOException {

        String signedPart = TITLE + "\nsigned-at: " + now.truncatedTo(ChronoUnit.SECONDS)
                + "\nsha-512: " + hash(file) + "\n";

        try {
            Signature signature = Signature.getInstance("Ed25519");
            signature.initSign(key);
            signature.update(signedPart.getBytes(StandardCharsets.UTF_8));
            Files.writeString(signatureFile, signedPart + "signature: "
                    + Base64.getEncoder().encodeToString(signature.sign()) + "\n");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Result verify(Path file, Path signatureFile, PublicKey key) throws IOException {

        // A real signature file is tiny. Do not read a huge one into memory.
        if (Files.size(signatureFile) > 4096) {
            return new Result.Invalid("This is not a signature file.");
        }

        List<String> lines = new String(Files.readAllBytes(signatureFile), StandardCharsets.UTF_8).lines().toList();

        if (lines.size() != 4 || !lines.get(0).equals(TITLE) || !lines.get(1).startsWith("signed-at: ")
                || !lines.get(2).startsWith("sha-512: ") || !lines.get(3).startsWith("signature: ")) {
            return new Result.Invalid("This is not a signature file.");
        }

        // First check the signature. Before that, no line can be trusted.
        String signedPart = String.join("\n", lines.subList(0, 3)) + "\n";

        if (!isSignatureValid(signedPart, value(lines.get(3)), key)) {
            return new Result.Invalid("The signature was not made with this key, or it was changed.");
        }
        if (!value(lines.get(2)).equals(hash(file))) {
            return new Result.Invalid("The file was changed after signing.");
        }

        try {
            return new Result.Valid(Instant.parse(value(lines.get(1))));
        } catch (DateTimeException e) {
            return new Result.Invalid("The time of the signature is invalid.");
        }
    }

    private static String value(String line) {
        return line.substring(line.indexOf(' ') + 1);
    }

    private static boolean isSignatureValid(String text, String encoded, PublicKey key) {
        try {
            Signature signature = Signature.getInstance("Ed25519");
            signature.initVerify(key);
            signature.update(text.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(encoded));
        } catch (SignatureException | IllegalArgumentException e) {
            // Wrong length or not Base64
            return false;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hash(Path file) throws IOException {
        try (DigestInputStream input = new DigestInputStream(Files.newInputStream(file),
                MessageDigest.getInstance("SHA-512"))) {
            input.transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(input.getMessageDigest().digest());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
