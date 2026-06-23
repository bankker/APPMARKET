package ai.wukong.market.install.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * An OAuth client WukongMarket provisions for an (instance, plugin). WukongMarket allocates the
 * {@code clientId} + initial secret; the instance stores the authoritative hash and issues tokens
 * itself. We keep only a hash here for audit (contract §1, §5).
 */
@Entity
@Table(name = "oauth_client")
@Getter
@Setter
public class OAuthClient {

    @Id
    @Column(name = "client_id", length = 128)
    private String clientId;

    @Column(name = "instance_id", nullable = false, length = 64)
    private String instanceId;

    @Column(name = "plugin_id", nullable = false, length = 190)
    private String pluginId;

    @Column(name = "client_secret_hash", nullable = false, length = 128)
    private String clientSecretHash;

    @Column(length = 4000)
    private String scopes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "rotated_at")
    private Instant rotatedAt;
}
