package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.dto.CreatePluginRequest;
import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.PluginType;
import ai.wukong.market.registry.PublishService;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.review.ReviewService;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Developer-facing publish orchestration (M3): register a plugin listing and publish validated,
 * signed versions. Enforces ownership, manifest v1 validation, reserved-code rejection, and
 * type⇔manifest consistency, then delegates to {@link PublishService} for hash/store/sign.
 */
@Service
public class DeveloperPublishService {

    private final PluginRepository plugins;
    private final ManifestValidator validator;
    private final PublishService publishService;
    private final ReviewService reviewService;
    private final ObjectMapper objectMapper;

    public DeveloperPublishService(PluginRepository plugins, ManifestValidator validator,
                                   PublishService publishService, ReviewService reviewService,
                                   ObjectMapper objectMapper) {
        this.plugins = plugins;
        this.validator = validator;
        this.publishService = publishService;
        this.reviewService = reviewService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Plugin registerPlugin(Developer developer, CreatePluginRequest req) {
        if (req.pluginId() == null || req.pluginId().isBlank()) {
            throw ApiException.invalidRequest("pluginId is required");
        }
        if (req.name() == null || req.name().isBlank()) {
            throw ApiException.invalidRequest("name is required");
        }
        PluginType type = PluginType.fromCode(req.type())
                .orElseThrow(() -> ApiException.invalidRequest("unknown plugin type: " + req.type()));
        if (plugins.existsById(req.pluginId())) {
            throw ApiException.conflict("pluginId already exists: " + req.pluginId());
        }

        Plugin p = new Plugin();
        p.setPluginId(req.pluginId());
        p.setName(req.name());
        p.setSummary(req.summary());
        p.setDescription(req.description());
        p.setAuthor(developer.getName());
        p.setDeveloperId(developer.getId());
        p.setCategory(req.category());
        p.setType(type.code());
        p.setTrustTier(type.trustTier().code());
        p.setIconUrl(req.iconUrl());
        p.setStatus("draft");   // not listed until reviewed/published (listing endpoint / M5)
        p.setPricingModel(req.pricingModel() == null ? "free" : req.pricingModel());
        p.setPricingAmountCents(req.pricingAmountCents());
        p.setPricingCurrency(req.pricingCurrency());
        p.setPricingPeriod(req.pricingPeriod());
        p.setPricingTrialDays(req.pricingTrialDays());
        return plugins.save(p);
    }

    /** Validate a manifest for the editor's live validation (no persistence). */
    public ManifestValidationResult validate(PluginManifest manifest, String type) {
        return validator.validate(manifest, type);
    }

    @Transactional
    public PluginVersion publishVersion(Developer developer, String pluginId,
                                        String manifestJson, byte[] artifact, String contentType) {
        Plugin plugin = plugins.findById(pluginId)
                .orElseThrow(() -> ApiException.notFound("Plugin not found: " + pluginId));
        if (!developer.getId().equals(plugin.getDeveloperId())) {
            throw ApiException.forbidden("Not your plugin: " + pluginId);
        }

        PluginManifest manifest;
        try {
            manifest = objectMapper.readValue(manifestJson, PluginManifest.class);
        } catch (Exception e) {
            throw ApiException.invalidRequest("manifest is not valid JSON: " + e.getMessage());
        }
        if (manifest.getPlugin() == null || manifest.getPlugin().getVersion() == null) {
            throw ApiException.invalidRequest("manifest.plugin.version is required");
        }
        if (!pluginId.equals(manifest.getPlugin().getId())) {
            throw ApiException.invalidRequest(
                    "manifest.plugin.id (" + manifest.getPlugin().getId() + ") must equal " + pluginId);
        }

        ManifestValidationResult result = validator.validate(manifest, plugin.getType());
        if (!result.valid()) {
            throw ApiException.invalidRequest("manifest validation failed — " + result.summary());
        }

        // autoApprove=false ⇒ the version is 'pending' and is NOT served until its review is approved.
        PluginVersion v = publishService.publishVersion(
                pluginId, manifest.getPlugin().getVersion(), manifestJson, artifact, contentType, false);
        reviewService.onPublish(plugin, v.getVersion(), manifest);   // open a moderation submission (M5)
        touch(plugin);
        return v;
    }

    @Transactional
    public Plugin setListed(Developer developer, String pluginId, boolean listed) {
        Plugin plugin = plugins.findById(pluginId)
                .orElseThrow(() -> ApiException.notFound("Plugin not found: " + pluginId));
        if (!developer.getId().equals(plugin.getDeveloperId())) {
            throw ApiException.forbidden("Not your plugin: " + pluginId);
        }
        if (listed && plugin.getLatestVersion() == null) {
            throw ApiException.invalidRequest("Cannot list a plugin with no published version");
        }
        if (listed && !"approved".equals(plugin.getReviewState())) {
            throw ApiException.forbidden("Plugin must be approved by review before it can be listed");
        }
        plugin.setStatus(listed ? "published" : "unlisted");
        return touch(plugin);
    }

    private Plugin touch(Plugin p) {
        p.setUpdatedAt(Instant.now());
        return plugins.save(p);
    }
}
