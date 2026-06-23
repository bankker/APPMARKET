package ai.wukong.plugin.contract.dto;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Install bundle issued when a tenant installs a plugin (§2.5). Implemented in M4.
 *
 * <p>{@link #clientSecret} is one-time plaintext: the instance stores only its hash. WukongMarket
 * provisions the OAuth client; the instance issues plugin tokens itself.</p>
 */
@Data
@Builder
@NoArgsConstructor
@lombok.AllArgsConstructor
public class InstallBundle {
    private String pluginId;
    private String version;
    private String clientId;
    /** One-time plaintext secret; instance stores only its hash. */
    private String clientSecret;
    private List<String> requestedScopes;
    /** Out-of-process backend endpoints (P2), e.g. { "baseUrl": "https://plugin.acme.example" }. */
    private Map<String, String> endpoints;
    private VersionMetadata versionMetadata;
    /** License key for this instance+plugin, or null for free. */
    private String licenseKey;
}
