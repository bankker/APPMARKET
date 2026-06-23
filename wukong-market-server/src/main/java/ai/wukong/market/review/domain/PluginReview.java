package ai.wukong.market.review.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A moderation submission for a plugin version (M5). */
@Entity
@Table(name = "plugin_review")
@Getter
@Setter
public class PluginReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plugin_id", nullable = false, length = 190)
    private String pluginId;

    @Column(length = 64)
    private String version;

    /** submitted | in_review | approved | rejected. */
    @Column(nullable = false, length = 32)
    private String state = "submitted";

    @Column(length = 128)
    private String reviewer;

    @Column(length = 8000)
    private String notes;

    /** JSON array of auto-lint findings. */
    @Column(length = 100000)
    private String findings;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;
}
