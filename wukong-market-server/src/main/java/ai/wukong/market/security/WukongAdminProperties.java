package ai.wukong.market.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds {@code wukong.admin.*}. The admin surface ({@code /api/admin/v1/**}) onboards developers and
 * instances. The token comes from a secret store at runtime; if unset, the admin surface is disabled.
 */
@ConfigurationProperties(prefix = "wukong.admin")
public class WukongAdminProperties {

    /** Static bearer token for operator/admin calls. Blank ⇒ admin surface disabled. */
    private String token = "";

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public boolean isConfigured() {
        return token != null && !token.isBlank();
    }
}
