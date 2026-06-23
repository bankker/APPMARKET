package ai.wukong.plugin.contract.dto;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Version metadata — the trust-critical object (§2.3).
 *
 * <p>The instance verifies {@link #signature} over {@link #contentHash} using the pinned public key
 * identified by {@link #signingKeyId} before install (§4). See
 * {@link ai.wukong.plugin.contract.signing.SignatureVerifier} for the exact bytes signed.</p>
 *
 * <p>In v1 (M1) {@link #signature}/{@link #signingKeyId} may be null until the signing service
 * (M2) is wired; {@link #contentHash} is always present.</p>
 */
@Data
@Builder
@NoArgsConstructor
@lombok.AllArgsConstructor
public class VersionMetadata {
    private String pluginId;
    private String version;
    /** Lowercase hex SHA-256 of the artifact bytes. */
    private String contentHash;
    /** Base64 signature over {@code contentHash} (see SignatureVerifier). Null until signed (M2). */
    private String signature;
    /** Identifier of the signing key; the instance pins the matching public key. */
    private String signingKeyId;
    /** {@code SHA256withRSA} for v1. */
    private String signatureAlg;
    /** Relative URL (resolved against the instance's configured base URL). */
    private String manifestUrl;
    /** Relative URL, or an absolute CDN URL once distribution (M2) is enabled. */
    private String artifactUrl;
    private long sizeBytes;
    /** ISO-8601 UTC instant. */
    private String publishedAt;
}
