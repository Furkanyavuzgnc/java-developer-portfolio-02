// 130-NotesApiTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the complete application, especially what must not be
// possible.

package notes;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import notes.security.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotesApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AuthService auth;

    @Autowired
    private JwtEncoder encoder;

    // Test data is created for every run, so no password is written here.
    private final String name = "user-" + UUID.randomUUID().toString().substring(0, 8);
    private final String password = UUID.randomUUID().toString();
    private AuthService.Tokens tokens;

    @BeforeEach
    void createUser() {
        auth.register(name, password);
        tokens = auth.login(name, password);
    }

    private String otherUser() {
        String other = "other-" + UUID.randomUUID().toString().substring(0, 8);
        auth.register(other, password);
        return auth.login(other, password).accessToken();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String json) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private String createNote(String title, String text) throws Exception {
        return send(post("/api/notes"), tokens.accessToken(),
                "{\"title\": \"" + title + "\", \"text\": \"" + text + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    private ResultActions refresh(String token) throws Exception {
        return send(post("/api/auth/refresh"), null, "{\"refreshToken\": \"" + token + "\"}");
    }

    @Test
    void registersAndLogsIn() throws Exception {
        String json = "{\"name\": \"Reg-%s\", \"password\": \"%s\"}".formatted(name, password);
        send(post("/api/auth/register"), null, json).andExpect(status().isCreated()).andExpect(content().string(""));
        // Names are not case-sensitive.
        send(post("/api/auth/register"), null, json.replace("Reg", "rEG")).andExpect(status().isConflict());
        send(post("/api/auth/login"), null, json).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresInSeconds").value(600));
    }

    @Test
    void theAnswerDoesNotTellWhichPartOfTheLoginWasWrong() throws Exception {
        String wrongPassword = send(post("/api/auth/login"), null,
                "{\"name\": \"" + name + "\", \"password\": \"wrong\"}")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String wrongName = send(post("/api/auth/login"), null,
                "{\"name\": \"nobody\", \"password\": \"wrong\"}")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertEquals(wrongPassword, wrongName);
    }

    @ParameterizedTest
    @CsvSource({"ab, long-enough-text, name", "a b c, long-enough-text, name", "valid-name, short, password"})
    void checksTheRegistration(String user, String text, String field) throws Exception {
        send(post("/api/auth/register"), null, "{\"name\": \"%s\", \"password\": \"%s\"}".formatted(user, text))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors." + field).isNotEmpty());
    }

    @Test
    void refusesPasswordsThatBcryptWouldCut() throws Exception {
        send(post("/api/auth/register"), null,
                "{\"name\": \"long-one\", \"password\": \"" + "ü".repeat(40) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void createsChangesFindsAndDeletesNotes() throws Exception {

        String location = createNote("Shopping", "Milk 100%");
        createNote("Ideas", "Learn Spring");

        send(put(location), tokens.accessToken(), "{\"title\": \"Market\", \"text\": \"Milk 100%\"}")
                .andExpect(status().isOk());
        send(get(location), tokens.accessToken(), null)
                .andExpect(jsonPath("$.title").value("Market")).andExpect(jsonPath("$.ownerId").doesNotExist());

        // The changed note is now the first one.
        send(get("/api/notes"), tokens.accessToken(), null)
                .andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.notes[0].title").value("Market"));
        send(get("/api/notes").param("search", "0%"), tokens.accessToken(), null)
                .andExpect(jsonPath("$.total").value(1));
        send(get("/api/notes").param("search", "spring"), tokens.accessToken(), null)
                .andExpect(jsonPath("$.notes[0].title").value("Ideas"));

        send(delete(location), tokens.accessToken(), null).andExpect(status().isNoContent());
        send(get(location), tokens.accessToken(), null).andExpect(status().isNotFound());
    }

    @Test
    void usersCannotReachForeignNotes() throws Exception {

        String location = createNote("Secret", "text");
        String other = otherUser();

        send(get(location), other, null).andExpect(status().isNotFound());
        send(put(location), other, "{\"title\": \"x\", \"text\": \"x\"}").andExpect(status().isNotFound());
        send(delete(location), other, null).andExpect(status().isNotFound());
        send(get("/api/notes").param("search", "e"), other, null).andExpect(jsonPath("$.total").value(0));
        send(get(location), tokens.accessToken(), null).andExpect(jsonPath("$.title").value("Secret"));
    }

    @Test
    void refusesMissingAndManipulatedTokens() throws Exception {

        send(get("/api/notes"), null, null).andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"));

        String[] parts = tokens.accessToken().split("\\.");
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

        // Another user id, but the old signature
        String changed = base64.encodeToString(payload.replaceAll("\"sub\":\"\\d+\"", "\"sub\":\"1\"")
                .replace(name, "admin").getBytes(StandardCharsets.UTF_8));
        send(get("/api/notes"), parts[0] + "." + changed + "." + parts[2], null)
                .andExpect(status().isUnauthorized());

        // No signature at all
        String none = base64.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        send(get("/api/notes"), none + "." + parts[1] + ".", null).andExpect(status().isUnauthorized());

        // A refresh token is not an access token.
        send(get("/api/notes"), tokens.refreshToken(), null).andExpect(status().isUnauthorized());
    }

    private static String sign(JwtEncoder encoder, String issuer, Instant expires) {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject("1").issuer(issuer)
                .issuedAt(expires.minusSeconds(600)).expiresAt(expires).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void refusesExpiredAndForeignTokens() throws Exception {

        Instant later = Instant.now().plusSeconds(300);
        send(get("/api/notes"), sign(encoder, "notes-api", later), null).andExpect(status().isOk());
        send(get("/api/notes"), sign(encoder, "other-api", later), null).andExpect(status().isUnauthorized());

        // The decoder accepts 60 seconds, because clocks are never exactly equal.
        send(get("/api/notes"), sign(encoder, "notes-api", Instant.now().minusSeconds(90)), null)
                .andExpect(status().isUnauthorized());

        JwtEncoder foreign = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(new byte[32], "HmacSHA256")));
        send(get("/api/notes"), sign(foreign, "notes-api", later), null).andExpect(status().isUnauthorized());
    }

    @Test
    void aUsedRefreshTokenEndsAllSessions() throws Exception {

        AuthService.Tokens second = auth.refresh(tokens.refreshToken());
        refresh(tokens.refreshToken()).andExpect(status().isUnauthorized());

        // Also the new token of the possible thief does not work any more.
        refresh(second.refreshToken()).andExpect(status().isUnauthorized());
        auth.login(name, password);
    }

    @Test
    void onlyOneOfManySimultaneousRefreshesWins() throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            Callable<Integer> task = () -> refresh(tokens.refreshToken()).andReturn().getResponse().getStatus();
            long successful = pool.invokeAll(Stream.generate(() -> task).limit(8).toList()).stream()
                    .filter(result -> result.resultNow() == 200).count();
            assertEquals(1, successful);
        }
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        String json = "{\"refreshToken\": \"" + tokens.refreshToken() + "\"}";
        send(post("/api/auth/logout"), null, json).andExpect(status().isNoContent());
        send(post("/api/auth/logout"), null, json).andExpect(status().isNoContent());
        refresh(tokens.refreshToken()).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {"{\"title\": \" \", \"text\": \"\"}", "{\"title\": \"a\"}", "{", "[]"})
    void refusesWrongNotes(String json) throws Exception {
        send(post("/api/notes"), tokens.accessToken(), json).andExpect(status().isBadRequest());
        send(get("/api/notes").param("page", "-1"), tokens.accessToken(), null).andExpect(status().isBadRequest());
    }
}
