// 130-AuthService.java
// Author: Furkan Yavuz Genç
// Description: Registers users and creates, renews and revokes tokens.

package notes.security;

import notes.common.ApiException;
import notes.user.User;
import notes.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/*
 * Access token:  a signed JWT that is valid for some minutes. The server checks
 *                only the signature and needs no database. It cannot be revoked.
 * Refresh token: a random text that is valid for days, but only for one use.
 *                It is stored in the database and can be revoked.
 */
@Service
public class AuthService {

    public record Tokens(String accessToken, long expiresInSeconds, String refreshToken) {
    }

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final TokenSettings settings;
    private final SecureRandom random = new SecureRandom();

    // The hash of a random text. Nobody can log in with it.
    private final String dummyHash;

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder passwords,
                       JwtEncoder encoder, TokenSettings settings) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
        this.encoder = encoder;
        this.settings = settings;
        this.dummyHash = passwords.encode(randomText());
    }

    @Transactional
    public void register(String name, String password) {

        // BCrypt only uses the first 72 bytes. Some letters need two or more.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The password is too long.");
        }

        String normalized = normalize(name);

        if (users.existsByName(normalized)) {
            throw new ApiException(HttpStatus.CONFLICT, "This name is already taken.");
        }

        // If two people register at the same moment, the unique column in the
        // database decides. See ApiErrorHandler.
        users.save(new User(normalized, passwords.encode(password)));
    }

    @Transactional
    public Tokens login(String name, String password) {

        User user = users.findByName(normalize(name)).orElse(null);

        // Always compare something. Otherwise the shorter time would tell an
        // attacker that a name does not exist.
        boolean correct = passwords.matches(password, user == null ? dummyHash : user.getPasswordHash());

        if (user == null || !correct) {
            throw unauthorized("Wrong name or password.");
        }

        refreshTokens.deleteExpired(Instant.now());
        return createTokens(user);
    }

    // noRollbackFor: the deletion must stay, although an exception is thrown.
    @Transactional(noRollbackFor = ApiException.class)
    public Tokens refresh(String token) {

        String hash = hash(token);
        RefreshToken stored = refreshTokens.findByHash(hash)
                .orElseThrow(() -> unauthorized("The refresh token is not valid."));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw unauthorized("The refresh token is not valid.");
        }

        if (refreshTokens.markAsUsed(hash) == 0) {
            // A used token appears again: somebody has probably stolen it. We
            // cannot know who is the thief, so everybody must log in again.
            refreshTokens.deleteAllOfUser(stored.getUserId());
            throw unauthorized("The refresh token was already used. Please log in again.");
        }

        return createTokens(users.findById(stored.getUserId())
                .orElseThrow(() -> unauthorized("The refresh token is not valid.")));
    }

    // Unknown tokens are ignored: the user is logged out in every case.
    @Transactional
    public void logout(String token) {
        refreshTokens.findByHash(hash(token)).ifPresent(refreshTokens::delete);
    }

    private Tokens createTokens(User user) {

        Instant now = Instant.now();
        Duration lifetime = Duration.ofMinutes(settings.accessMinutes());

        // Everybody can read a JWT, so it must not contain secrets.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER)
                .subject(user.getId().toString())
                .claim("name", user.getName())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String access = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        String refresh = randomText();
        refreshTokens.save(new RefreshToken(hash(refresh), user.getId(),
                now.plus(Duration.ofDays(settings.refreshDays()))));

        return new Tokens(access, lifetime.toSeconds(), refresh);
    }

    private String randomText() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // A fast hash is enough here: nobody can guess 256 random bits.
    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, message);
    }
}
