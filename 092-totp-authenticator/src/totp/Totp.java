// 092-Totp.java
// Author: Furkan Yavuz Genç
// Description: Calculates one-time codes as described in RFC 4226 (HOTP) and
// RFC 6238 (TOTP).

package totp;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.OptionalLong;

public class Totp {

    public enum Algorithm {

        SHA1("HmacSHA1"), SHA256("HmacSHA256"), SHA512("HmacSHA512");

        private final String macName;

        Algorithm(String macName) {
            this.macName = macName;
        }
    }

    private final Algorithm algorithm;
    private final int digits;
    private final long periodSeconds;

    // The usual settings of authenticator apps.
    public Totp() {
        this(Algorithm.SHA1, 6, Duration.ofSeconds(30));
    }

    public Totp(Algorithm algorithm, int digits, Duration period) {

        if (digits < 6 || digits > 8) {
            throw new IllegalArgumentException("A code must have 6 to 8 digits.");
        }
        if (period.toSeconds() < 1) {
            throw new IllegalArgumentException("The period must be at least one second.");
        }

        this.algorithm = algorithm;
        this.digits = digits;
        this.periodSeconds = period.toSeconds();
    }

    public Algorithm algorithm() {
        return algorithm;
    }

    public int digits() {
        return digits;
    }

    public long periodSeconds() {
        return periodSeconds;
    }

    // Phone and server never talk to each other. They only need the same
    // secret and roughly the same time.
    public long stepAt(Instant time) {
        return Math.floorDiv(time.getEpochSecond(), periodSeconds);
    }

    public long secondsLeft(Instant time) {
        return periodSeconds - Math.floorMod(time.getEpochSecond(), periodSeconds);
    }

    public String codeAt(byte[] secret, Instant time) {
        return codeForStep(secret, stepAt(time));
    }

    public String codeForStep(byte[] secret, long step) {

        if (secret.length == 0) {
            throw new IllegalArgumentException("The secret is empty.");
        }

        try {
            Mac mac = Mac.getInstance(algorithm.macName);
            mac.init(new SecretKeySpec(secret, algorithm.macName));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());

            // "Dynamic truncation": the last four bits decide which four
            // bytes of the hash are used. The sign bit is removed.
            int offset = hash[hash.length - 1] & 0x0F;
            int number = ByteBuffer.wrap(hash).getInt(offset) & 0x7FFF_FFFF;

            return String.format(Locale.ROOT, "%0" + digits + "d", number % (int) Math.pow(10, digits));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Every Java version must support this algorithm.", e);
        }
    }

    // Accept the codes of neighbouring steps, because clocks are never exact.
    // Returns the matching step, which must not be used a second time.
    public OptionalLong verify(byte[] secret, String code, Instant time, int tolerance) {

        long now = stepAt(time);
        OptionalLong match = OptionalLong.empty();

        for (long step = now - tolerance; step <= now + tolerance; step++) {

            // isEqual always takes the same time. A normal comparison stops at the
            // first difference, which could tell an attacker how close a guess is.
            if (MessageDigest.isEqual(codeForStep(secret, step).getBytes(), code.getBytes())) {
                match = OptionalLong.of(step);
            }
        }

        return match;
    }
}
