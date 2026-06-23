package ai.wukong.market.review;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.review.domain.PluginReview;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Ops/Review console (M5) — behind the admin token. Review queue + approve/reject, and listing
 * governance (suspend/unlist/relist).
 */
@RestController
@RequestMapping("/api/admin/v1")
public class AdminModerationController {

    private static final Set<String> GOVERNANCE_STATUSES = Set.of("published", "unlisted", "suspended");

    private final ReviewService reviews;
    private final PluginRepository plugins;
    private final PluginVersionRepository versions;
    private final ObjectMapper objectMapper;

    public AdminModerationController(ReviewService reviews, PluginRepository plugins,
                                    PluginVersionRepository versions, ObjectMapper objectMapper) {
        this.reviews = reviews;
        this.plugins = plugins;
        this.versions = versions;
        this.objectMapper = objectMapper;
    }

    public record ReviewDetail(Long id, String pluginId, String version, String state, String findings,
                               String type, String trustTier, java.util.List<String> requestedScopes,
                               String contentHash, String signingKeyId, String signatureAlg, String manifestJson) {
    }

    /** Full submission detail for reviewers — including the manifest of a pending (not-yet-served) version. */
    @GetMapping("/reviews/{id}/detail")
    public ReviewDetail reviewDetail(@org.springframework.web.bind.annotation.PathVariable long id) {
        PluginReview r = reviews.find(id);
        Plugin p = plugins.findById(r.getPluginId()).orElse(null);
        PluginVersion v = versions.findByPluginIdAndVersion(r.getPluginId(), r.getVersion()).orElse(null);
        java.util.List<String> scopes = java.util.List.of();
        String manifestJson = null, hash = null, keyId = null, alg = null;
        if (v != null) {
            manifestJson = v.getManifestJson();
            hash = v.getContentHash();
            keyId = v.getSigningKeyId();
            alg = v.getSignatureAlg();
            try {
                PluginManifest m = objectMapper.readValue(v.getManifestJson(), PluginManifest.class);
                if (m.getRequestedScopes() != null) {
                    scopes = m.getRequestedScopes();
                }
            } catch (Exception ignored) {
                // leave scopes empty if the manifest can't be parsed
            }
        }
        return new ReviewDetail(r.getId(), r.getPluginId(), r.getVersion(), r.getState(), r.getFindings(),
                p != null ? p.getType() : null, p != null ? p.getTrustTier() : null,
                scopes, hash, keyId, alg, manifestJson);
    }

    public record DecisionRequest(String reviewer, String notes) {
    }

    public record ReviewView(Long id, String pluginId, String version, String state, String reviewer,
                             String findings, Instant createdAt, Instant decidedAt) {
        static ReviewView of(PluginReview r) {
            return new ReviewView(r.getId(), r.getPluginId(), r.getVersion(), r.getState(),
                    r.getReviewer(), r.getFindings(), r.getCreatedAt(), r.getDecidedAt());
        }
    }

    @GetMapping("/reviews")
    public List<ReviewView> queue(@RequestParam(required = false) String state) {
        return reviews.queue(state).stream().map(ReviewView::of).toList();
    }

    @PostMapping("/reviews/{id}/approve")
    public ReviewView approve(@PathVariable long id, @RequestBody(required = false) DecisionRequest body) {
        return ReviewView.of(reviews.decide(id, true, reviewer(body), notes(body)));
    }

    @PostMapping("/reviews/{id}/reject")
    public ReviewView reject(@PathVariable long id, @RequestBody(required = false) DecisionRequest body) {
        return ReviewView.of(reviews.decide(id, false, reviewer(body), notes(body)));
    }

    /** Listing governance: force a plugin's catalog status. */
    @PostMapping("/plugins/{pluginId}/status")
    public void setStatus(@PathVariable String pluginId, @RequestParam String status) {
        if (!GOVERNANCE_STATUSES.contains(status)) {
            throw ApiException.invalidRequest("status must be one of " + GOVERNANCE_STATUSES);
        }
        Plugin p = plugins.findById(pluginId)
                .orElseThrow(() -> ApiException.notFound("plugin not found: " + pluginId));
        p.setStatus(status);
        p.setUpdatedAt(Instant.now());
        plugins.save(p);
    }

    private static String reviewer(DecisionRequest b) {
        return b == null ? "ops" : b.reviewer();
    }

    private static String notes(DecisionRequest b) {
        return b == null ? null : b.notes();
    }
}
