package ai.wukong.market.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds {@code wukong.distribution.*} — how artifact bytes reach the instance (§2.4: "bytes or 302 to
 * CDN").
 */
@ConfigurationProperties(prefix = "wukong.distribution")
public class WukongDistributionProperties {

    /** {@code direct} (stream bytes from the service) or {@code redirect} (302 to a presigned/CDN URL). */
    private String mode = "direct";

    /** TTL for presigned download URLs in redirect mode. */
    private long presignTtlSeconds = 300;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public long getPresignTtlSeconds() {
        return presignTtlSeconds;
    }

    public void setPresignTtlSeconds(long presignTtlSeconds) {
        this.presignTtlSeconds = presignTtlSeconds;
    }

    public boolean isRedirect() {
        return "redirect".equalsIgnoreCase(mode);
    }
}
