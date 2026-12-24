// 130-AuthController.java
// Author: Furkan Yavuz Genç
// Description: The addresses for registration, login, renewal and logout.

package notes.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import notes.security.AuthService.Tokens;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record Registration(
            @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{3,30}",
                    message = "must have 3 to 30 letters, digits, '-' or '_'") String name,
            @NotNull @Size(min = 10, max = 72) String password) {

        // Records print all fields. The password must not appear in log files.
        @Override
        public String toString() {
            return "Registration[name=" + name + "]";
        }
    }

    // No rules for the password here: they would only help an attacker.
    public record Login(@NotNull @Size(max = 30) String name, @NotNull @Size(max = 200) String password) {

        @Override
        public String toString() {
            return "Login[name=" + name + "]";
        }
    }

    public record Refresh(@NotNull @Size(max = 200) String refreshToken) {

        @Override
        public String toString() {
            return "Refresh[]";
        }
    }

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody Registration registration) {
        service.register(registration.name(), registration.password());
    }

    @PostMapping("/login")
    public Tokens login(@Valid @RequestBody Login login) {
        return service.login(login.name(), login.password());
    }

    @PostMapping("/refresh")
    public Tokens refresh(@Valid @RequestBody Refresh refresh) {
        return service.refresh(refresh.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody Refresh refresh) {
        service.logout(refresh.refreshToken());
    }
}
