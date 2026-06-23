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

/** Records that an instance installed a plugin (pinned version + provisioned client). */
@Entity
@Table(name = "plugin_install",
        uniqueConstraints = @UniqueConstraint(name = "uq_install_inst_plugin",
                columnNames = {"instance_id", "plugin_id"}))
@Getter
@Setter
public class PluginInstall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instance_id", nullable = false, length = 64)
    private String instanceId;

    @Column(name = "plugin_id", nullable = false, length = 190)
    private String pluginId;

    @Column(nullable = false, length = 64)
    private String version;

    @Column(name = "client_id", nullable = false, length = 128)
    private String clientId;

    @Column(name = "installed_at", nullable = false)
    private Instant installedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}
