package ai.wukong.market.developer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * A developer publish key. Only the {@code keyHash} (sha256) is stored — the plaintext key is shown
 * once at creation. Scope {@code publish,sign}; it can NOT access any CRM instance data (authority
 * split, contract §1).
 */
@Entity
@Table(name = "developer_api_key")
@Getter
@Setter
public class DeveloperApiKey {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "developer_id", nullable = false, length = 64)
    private String developerId;

    @Column(nullable = false)
    private String name;

    @Column(name = "key_hash", nullable = false, length = 128)
    private String keyHash;

    @Column(name = "key_prefix", nullable = false, length = 32)
    private String keyPrefix;

    @Column(nullable = false, length = 128)
    private String scopes = "publish,sign";

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
