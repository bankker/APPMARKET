package ai.wukong.market.billing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A paid install; the basis for developer revenue share (M5 billing). */
@Entity
@Table(name = "plugin_purchase")
@Getter
@Setter
public class PluginPurchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instance_id", nullable = false, length = 64)
    private String instanceId;

    @Column(name = "plugin_id", nullable = false, length = 190)
    private String pluginId;

    @Column(name = "developer_id", length = 64)
    private String developerId;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Column(length = 8)
    private String currency;

    @Column(length = 32)
    private String model;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
