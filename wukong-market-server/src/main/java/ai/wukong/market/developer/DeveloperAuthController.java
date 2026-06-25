package ai.wukong.market.developer;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public self-serve developer auth (no key required — exempted in DeveloperApiKeyAuthFilter).
 * Register/login return a one-time {@code wk_pub} key the portal uses as its session credential.
 */
@RestController
@RequestMapping("/api/dev/v1/auth")
public class DeveloperAuthController {

    private final DeveloperAuthService auth;

    public DeveloperAuthController(DeveloperAuthService auth) {
        this.auth = auth;
    }

    public record RegisterRequest(String email, String password, String name) {
    }

    public record LoginRequest(String email, String password) {
    }

    @PostMapping("/register")
    public DeveloperAuthService.AuthResult register(@RequestBody RegisterRequest req) {
        return auth.register(req.email(), req.password(), req.name());
    }

    @PostMapping("/login")
    public DeveloperAuthService.AuthResult login(@RequestBody LoginRequest req) {
        return auth.login(req.email(), req.password());
    }
}
