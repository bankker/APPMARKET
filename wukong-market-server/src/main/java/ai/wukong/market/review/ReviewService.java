package ai.wukong.market.review;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.PublishService;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.review.domain.PluginReview;
import ai.wukong.market.review.domain.PluginReviewRepository;
import ai.wukong.plugin.contract.ContractConstants;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Moderation (M5). A publish opens a submission with auto-lint findings (scope overreach,
 * reserved-code recheck, UI-surface flags). Ops approve/reject; listing requires approval.
 */
@Service
public class ReviewService {

    private static final Pattern HIGH_RISK_SCOPE = Pattern.compile(".*:(delete|manage|admin|all)$");

    private final PluginReviewRepository reviews;
    private final PluginRepository plugins;
    private final PluginVersionRepository versions;
    private final PublishService publishService;
    private final ObjectMapper objectMapper;

    public ReviewService(PluginReviewRepository reviews, PluginRepository plugins,
                         PluginVersionRepository versions, PublishService publishService,
                         ObjectMapper objectMapper) {
        this.reviews = reviews;
        this.plugins = plugins;
        this.versions = versions;
        this.publishService = publishService;
        this.objectMapper = objectMapper;
    }

    public record LintFinding(String severity, String message) {
    }

    /** Open a submission for a freshly published version + run auto-lint. */
    @Transactional
    public PluginReview onPublish(Plugin plugin, String version, PluginManifest manifest) {
        PluginReview review = new PluginReview();
        review.setPluginId(plugin.getPluginId());
        review.setVersion(version);
        review.setState("submitted");
        review.setFindings(toJson(autoLint(plugin, manifest)));
        reviews.save(review);

        // First-time plugins must be approved before listing; already-approved plugins stay approved.
        if (!"approved".equals(plugin.getReviewState())) {
            plugin.setReviewState("submitted");
            plugins.save(plugin);
        }
        return review;
    }

    /** Heuristic checks surfaced to a human reviewer (not hard blocks — those happen at publish). */
    public List<LintFinding> autoLint(Plugin plugin, PluginManifest manifest) {
        List<LintFinding> findings = new ArrayList<>();
        List<String> scopes = manifest.getRequestedScopes() == null ? List.of() : manifest.getRequestedScopes();
        for (String s : scopes) {
            if (s != null && HIGH_RISK_SCOPE.matcher(s).matches()) {
                findings.add(new LintFinding("warning", "High-risk scope requested: " + s));
            }
        }
        if (scopes.size() > 6) {
            findings.add(new LintFinding("warning", "Broad scope footprint: " + scopes.size() + " scopes requested"));
        }
        if (manifest.getAiApplications() != null) {
            manifest.getAiApplications().forEach(a -> {
                if (ContractConstants.isReservedAiAppCode(a.getCode())) {
                    findings.add(new LintFinding("error", "Reserved AI-app code: " + a.getCode()));
                }
            });
        }
        if ("sandboxed".equals(plugin.getTrustTier())) {
            findings.add(new LintFinding("info", "Sandboxed UI surface — requires iframe-sandbox review"));
        }
        if (findings.isEmpty()) {
            findings.add(new LintFinding("info", "No automated findings"));
        }
        return findings;
    }

    @Transactional(readOnly = true)
    public PluginReview find(long id) {
        return reviews.findById(id).orElseThrow(() -> ApiException.notFound("review not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<PluginReview> queue(String state) {
        if (state != null && !state.isBlank()) {
            return reviews.findByState(state);
        }
        List<PluginReview> open = new ArrayList<>(reviews.findByState("submitted"));
        open.addAll(reviews.findByState("in_review"));
        return open;
    }

    @Transactional
    public PluginReview decide(long reviewId, boolean approve, String reviewer, String notes) {
        PluginReview review = reviews.findById(reviewId)
                .orElseThrow(() -> ApiException.notFound("review not found: " + reviewId));
        review.setState(approve ? "approved" : "rejected");
        review.setReviewer(reviewer);
        review.setNotes(notes);
        review.setDecidedAt(Instant.now());
        reviews.save(review);

        // Apply the verdict to the specific version being reviewed (per-version gate).
        if (review.getVersion() != null) {
            versions.findByPluginIdAndVersion(review.getPluginId(), review.getVersion())
                    .ifPresent(v -> {
                        v.setReviewState(approve ? "approved" : "rejected");
                        versions.save(v);
                    });
        }
        // Recompute which version is served (latest approved). A rejected version can never be latest;
        // a previously-approved version keeps the plugin live.
        publishService.refreshLatestApproved(review.getPluginId());

        Plugin plugin = plugins.findById(review.getPluginId())
                .orElseThrow(() -> ApiException.notFound("plugin not found: " + review.getPluginId()));
        boolean hasApproved = plugin.getLatestVersion() != null;
        if (approve) {
            plugin.setReviewState("approved");
        } else if (!hasApproved) {
            // No approved version remains ⇒ pull the plugin out of the catalog.
            plugin.setReviewState("rejected");
            if ("published".equals(plugin.getStatus())) {
                plugin.setStatus("unlisted");
            }
        }
        plugin.setUpdatedAt(Instant.now());
        plugins.save(plugin);
        return review;
    }

    private String toJson(List<LintFinding> findings) {
        try {
            return objectMapper.writeValueAsString(findings);
        } catch (Exception e) {
            return "[]";
        }
    }
}
