package ai.wukong.market.developer.dto;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.domain.DeveloperApiKey;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginVersion;

import java.time.Instant;

/** Developer/admin-facing read DTOs (scalar projections — never serialize lazy entity fields). */
public final class DevViews {

    private DevViews() {
    }

    public record DeveloperView(String id, String name, String email, boolean verified, boolean official) {
        public static DeveloperView of(Developer d) {
            return new DeveloperView(d.getId(), d.getName(), d.getEmail(), d.isVerified(), d.isOfficial());
        }
    }

    public record PluginView(String pluginId, String name, String status, String reviewState, String type,
                             String trustTier, String category, String latestVersion, long installCount,
                             String pricingModel) {
        public static PluginView of(Plugin p) {
            return new PluginView(p.getPluginId(), p.getName(), p.getStatus(), p.getReviewState(), p.getType(),
                    p.getTrustTier(), p.getCategory(), p.getLatestVersion(), p.getInstallCount(), p.getPricingModel());
        }
    }

    public record VersionView(String version, String contentHash, String signingKeyId, String signatureAlg,
                              boolean signed, long sizeBytes, Instant publishedAt) {
        public static VersionView of(PluginVersion v) {
            return new VersionView(v.getVersion(), v.getContentHash(), v.getSigningKeyId(), v.getSignatureAlg(),
                    v.getSignature() != null, v.getArtifactSizeBytes(), v.getPublishedAt());
        }
    }

    public record KeyView(String id, String name, String masked, String scopes, boolean revoked,
                          Instant lastUsedAt, Instant createdAt) {
        public static KeyView of(DeveloperApiKey k) {
            return new KeyView(k.getId(), k.getName(), k.getKeyPrefix(), k.getScopes(), k.isRevoked(),
                    k.getLastUsedAt(), k.getCreatedAt());
        }
    }

    /** Returned once at creation — includes the plaintext key. */
    public record IssuedKeyView(String id, String name, String plaintext, String masked, String scopes) {
    }
}
