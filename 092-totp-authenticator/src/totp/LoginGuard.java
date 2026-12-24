// 092-LoginGuard.java
// Author: Furkan Yavuz Genç
// Description: The server side: checks codes, rejects codes that were
// already used and blocks too many attempts.

package totp;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.OptionalLong;

public class LoginGuard {

    public enum Result {
        ACCEPTED, WRONG_CODE, ALREADY_USED, LOCKED
    }

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(1);

    private final Totp totp;
    private final byte[] secret;
    private final Clock clock;

    private long lastUsedStep = Long.MIN_VALUE;
    private int failures;
    private Instant lockedUntil = Instant.MIN;

    // The clock is a parameter, so the time can be controlled in tests.
    public LoginGuard(Totp totp, byte[] secret, Clock clock) {
        this.totp = totp;
        this.secret = secret.clone();
        this.clock = clock;
    }

    public synchronized Result check(String code) {

        Instant now = clock.instant();

        if (now.isBefore(lockedUntil)) {
            return Result.LOCKED;
        }

        OptionalLong step = totp.verify(secret, code.replace(" ", ""), now, 1);

        if (step.isEmpty()) {
            // Without a limit, one million codes could simply be tried out.
            if (++failures >= MAX_FAILURES) {
                lockedUntil = now.plus(LOCK_TIME);
                failures = 0;
            }
            return Result.WRONG_CODE;
        }

        // A code that somebody has observed must not work again.
        if (step.getAsLong() <= lastUsedStep) {
            return Result.ALREADY_USED;
        }

        lastUsedStep = step.getAsLong();
        failures = 0;
        return Result.ACCEPTED;
    }

    // RFC 4226 recommends 160 random bits.
    public static byte[] newSecret() {
        byte[] secret = new byte[20];
        new SecureRandom().nextBytes(secret);
        return secret;
    }
}
