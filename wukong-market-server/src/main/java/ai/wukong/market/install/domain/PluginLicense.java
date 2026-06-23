package ai.wukong.market.install.domain;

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

/** License for an (instance, plugin). Free plugins have a null key and are always active (§6). */
@Entity
@Table(name = "plugin_license",
        uniqueConstraints = @UniqueConstraint(name = "uq_license_inst_plugin",
                columnNames = {"instance_id", "plugin_id"}))
@Getter
@Setter
public class PluginLicense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instance_id", nullable = false, length = 64)
    private String instanceId;

    @Column(name = "plugin_id", nullable = false, length = 190)
    private String pluginId;

    @Column(name = "license_key", length = 128)
    private String licenseKey;

    /** active | expired | revoked. */
    @Column(nullable = false, length = 32)
    private String status = "active";

    @Column(name = "grace_seconds", nullable = false)
    private long graceSeconds = 604800;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
