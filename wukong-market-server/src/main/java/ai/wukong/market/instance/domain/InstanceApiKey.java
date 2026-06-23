package ai.wukong.market.instance.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Bearer key an instance presents to call install/heartbeat. Only the sha256 hash is stored. */
@Entity
@Table(name = "instance_api_key")
@Getter
@Setter
public class InstanceApiKey {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "instance_id", nullable = false, length = 64)
    private String instanceId;

    @Column(nullable = false)
    private String name;

    @Column(name = "key_hash", nullable = false, length = 128)
    private String keyHash;

    @Column(name = "key_prefix", nullable = false, length = 32)
    private String keyPrefix;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
