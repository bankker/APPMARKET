package ai.wukong.market.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * An immutable published version of a plugin. The {@code (pluginId, version)} pair is unique — a fix
 * is a new version, never a mutation (§4 step 3). Signing fields are populated in M2; in M1 they may
 * be null while {@code contentHash} is always present.
 */
@Entity
@Table(name = "plugin_version",
        uniqueConstraints = @UniqueConstraint(name = "uq_plugin_version", columnNames = {"plugin_id", "version"}))
@Getter
@Setter
public class PluginVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plugin_id", nullable = false, length = 190)
    private String pluginId;

    @Column(nullable = false, length = 64)
    private String version;

    /** Lowercase-hex SHA-256 of the artifact bytes. */
    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    /** Base64 signature over the content hash; null until signed (M2). */
    @Column(length = 1024)
    private String signature;

    @Column(name = "signing_key_id", length = 128)
    private String signingKeyId;

    @Column(name = "signature_alg", length = 64)
    private String signatureAlg;

    /** Canonical v1 manifest JSON, served verbatim by the manifest endpoint. */
    @Column(name = "manifest_json", nullable = false, length = 100000)
    private String manifestJson;

    @Column(name = "artifact_storage_key", nullable = false, length = 512)
    private String artifactStorageKey;

    @Column(name = "artifact_size_bytes", nullable = false)
    private long artifactSizeBytes;

    /** Per-version moderation gate: pending | approved | rejected (M5). Only approved is servable. */
    @Column(name = "review_state", nullable = false, length = 32)
    private String reviewState = "pending";

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt = Instant.now();
}
