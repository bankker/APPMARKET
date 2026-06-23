package ai.wukong.market.storage;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * Object storage for plugin artifact bytes. M1 stores and serves bytes; M2 adds presigned-URL / CDN
 * distribution via {@link #presignedUrl(String, Duration)}.
 */
public interface ArtifactStorage {

    /** Store {@code content} under {@code key}. */
    void put(String key, byte[] content, String contentType);

    /** Fetch the object, or empty if absent. */
    Optional<StoredArtifact> get(String key);

    boolean exists(String key);

    /**
     * A time-limited download URL for {@code key} (for 302-redirect distribution), or empty if this
     * backend doesn't support presigning. Default: unsupported.
     */
    default Optional<URI> presignedUrl(String key, Duration ttl) {
        return Optional.empty();
    }

    /** A fetched artifact: its bytes and content type. */
    record StoredArtifact(byte[] content, String contentType) {
        public long size() {
            return content.length;
        }
    }
}
