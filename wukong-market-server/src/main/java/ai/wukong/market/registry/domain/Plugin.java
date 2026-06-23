package ai.wukong.market.registry.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A catalog plugin (the listing-level aggregate). Versions are separate immutable rows
 * ({@link PluginVersion}). {@code latestVersion} is denormalized and recomputed on publish.
 */
@Entity
@Table(name = "plugin")
@Getter
@Setter
public class Plugin {

    @Id
    @Column(name = "plugin_id", length = 190)
    private String pluginId;

    @Column(nullable = false)
    private String name;

    @Column(length = 512)
    private String summary;

    @Column(length = 8000)
    private String description;

    private String author;

    private String category;

    /** Owning developer (M3). Nullable for legacy/seed rows. */
    @Column(name = "developer_id", length = 64)
    private String developerId;

    /** Plugin form code (e.g. ai_app); see {@link ai.wukong.market.registry.PluginType}. */
    @Column(length = 32)
    private String type;

    /** Derived from {@link #type}: declarative | connected | sandboxed. */
    @Column(name = "trust_tier", length = 32)
    private String trustTier;

    @Column(name = "icon_url", length = 1024)
    private String iconUrl;

    @Column(name = "latest_version", length = 64)
    private String latestVersion;

    /** 0..5, or null when unrated. */
    private Double rating;

    @Column(name = "install_count", nullable = false)
    private long installCount;

    /** published | unlisted | suspended. Catalog lists only {@code published}. */
    @Column(nullable = false, length = 32)
    private String status = "published";

    /** Moderation state: draft | submitted | in_review | approved | rejected (M5). */
    @Column(name = "review_state", nullable = false, length = 32)
    private String reviewState = "draft";

    @Column(name = "pricing_model", nullable = false, length = 32)
    private String pricingModel = "free";

    @Column(name = "pricing_amount_cents")
    private Long pricingAmountCents;

    @Column(name = "pricing_currency", length = 8)
    private String pricingCurrency;

    @Column(name = "pricing_period", length = 16)
    private String pricingPeriod;

    @Column(name = "pricing_trial_days")
    private Integer pricingTrialDays;

    @ElementCollection
    @CollectionTable(name = "plugin_screenshot", joinColumns = @JoinColumn(name = "plugin_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "url", length = 1024)
    private List<String> screenshots = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}
