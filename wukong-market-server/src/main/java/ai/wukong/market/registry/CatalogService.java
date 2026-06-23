package ai.wukong.market.registry;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.storage.ArtifactStorage;
import ai.wukong.market.storage.WukongDistributionProperties;
import ai.wukong.plugin.contract.ContractConstants;
import ai.wukong.plugin.contract.dto.CatalogItem;
import ai.wukong.plugin.contract.dto.CatalogPage;
import ai.wukong.plugin.contract.dto.PluginDetail;
import ai.wukong.plugin.contract.dto.Pricing;
import ai.wukong.plugin.contract.dto.VersionMetadata;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Read side of the public catalog API (§2.1–2.4). All shapes come from the shared contract DTOs so
 * the wire format cannot drift from the CRM's Marketplace Client.
 */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private static final int MAX_PAGE_SIZE = 100;

    private final PluginRepository plugins;
    private final PluginVersionRepository versions;
    private final ArtifactStorage storage;
    private final ObjectMapper objectMapper;
    private final WukongDistributionProperties distribution;

    public CatalogService(PluginRepository plugins,
                          PluginVersionRepository versions,
                          ArtifactStorage storage,
                          ObjectMapper objectMapper,
                          WukongDistributionProperties distribution) {
        this.plugins = plugins;
        this.versions = versions;
        this.storage = storage;
        this.objectMapper = objectMapper;
        this.distribution = distribution;
    }

    /** §2.1 — paged catalog listing. {@code page} is 1-based; {@code size} is clamped to 1..100. */
    public CatalogPage listCatalog(String category, String q, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String normCategory = blankToNull(category);
        String normQ = blankToNull(q);

        Page<Plugin> result = plugins.search(normCategory, normQ,
                PageRequest.of(safePage - 1, safeSize, Sort.by("name").ascending()));

        List<CatalogItem> items = result.getContent().stream().map(this::toCatalogItem).toList();
        return new CatalogPage(items, safePage, safeSize, result.getTotalElements());
    }

    /** §2.2 — plugin detail. Only published plugins are exposed; only approved versions are listed. */
    public PluginDetail getPluginDetail(String pluginId) {
        Plugin p = plugins.findById(pluginId)
                .filter(pl -> "published".equals(pl.getStatus()))
                .orElseThrow(() -> ApiException.notFound("Plugin not found: " + pluginId));

        List<String> versionList = versions.findByPluginId(pluginId).stream()
                .filter(v -> "approved".equals(v.getReviewState()))
                .map(PluginVersion::getVersion)
                .sorted(SemVer.ASCENDING)
                .toList();

        return PluginDetail.builder()
                .pluginId(p.getPluginId())
                .name(p.getName())
                .description(p.getDescription())
                .author(p.getAuthor())
                .category(p.getCategory())
                .iconUrl(p.getIconUrl())
                .screenshots(List.copyOf(p.getScreenshots()))
                .versions(versionList)
                .latestVersion(p.getLatestVersion())
                .requestedScopes(requestedScopesOfLatest(p))
                .pricing(toPricing(p))
                .type(p.getType())
                .trustTier(p.getTrustTier())
                .build();
    }

    /** §2.3 — version metadata (trust-critical). */
    public VersionMetadata getVersionMetadata(String pluginId, String version) {
        PluginVersion v = requireVersion(pluginId, version);
        return toVersionMetadata(v);
    }

    /** §2.4 — raw manifest JSON, served verbatim. */
    public String getManifestJson(String pluginId, String version) {
        return requireVersion(pluginId, version).getManifestJson();
    }

    /** The parsed v1 manifest for a version (used by the install bundle for scopes + endpoints). */
    public PluginManifest getParsedManifest(String pluginId, String version) {
        PluginVersion v = requireVersion(pluginId, version);
        try {
            return objectMapper.readValue(v.getManifestJson(), PluginManifest.class);
        } catch (Exception e) {
            return new PluginManifest();
        }
    }

    /** §2.4 — artifact bytes (direct distribution). */
    public ArtifactStorage.StoredArtifact getArtifact(String pluginId, String version) {
        PluginVersion v = requireVersion(pluginId, version);
        return storage.get(v.getArtifactStorageKey())
                .orElseThrow(() -> ApiException.notFound(
                        "Artifact bytes missing for " + pluginId + "@" + version));
    }

    /**
     * §2.4 — a 302-redirect target for the artifact when distribution mode is {@code redirect} and the
     * backend supports presigning; empty otherwise (caller streams bytes). Verifies the version exists.
     */
    public Optional<URI> artifactRedirect(String pluginId, String version) {
        if (!distribution.isRedirect()) {
            return Optional.empty();
        }
        PluginVersion v = requireVersion(pluginId, version);
        // SigV4 presign caps at 7 days; clamp to a sane [1s, 7d] range to avoid a presign error.
        long ttl = Math.min(Math.max(distribution.getPresignTtlSeconds(), 1), 604800);
        return storage.presignedUrl(v.getArtifactStorageKey(), Duration.ofSeconds(ttl));
    }

    /** Resolve a servable version: the plugin must be published and the version review-approved. */
    private PluginVersion requireVersion(String pluginId, String version) {
        plugins.findById(pluginId)
                .filter(p -> "published".equals(p.getStatus()))
                .orElseThrow(() -> ApiException.notFound("Plugin not available: " + pluginId));
        return versions.findByPluginIdAndVersion(pluginId, version)
                .filter(v -> "approved".equals(v.getReviewState()))
                .orElseThrow(() -> ApiException.notFound(
                        "Version not found: " + pluginId + "@" + version));
    }

    // ---- mapping ----

    private CatalogItem toCatalogItem(Plugin p) {
        return CatalogItem.builder()
                .pluginId(p.getPluginId())
                .name(p.getName())
                .summary(p.getSummary())
                .category(p.getCategory())
                .iconUrl(p.getIconUrl())
                .latestVersion(p.getLatestVersion())
                .rating(p.getRating())
                .installCount(p.getInstallCount())
                .pricing(toPricing(p))
                .type(p.getType())
                .trustTier(p.getTrustTier())
                .build();
    }

    private Pricing toPricing(Plugin p) {
        return new Pricing(p.getPricingModel(), p.getPricingAmountCents(), p.getPricingCurrency(),
                p.getPricingPeriod(), p.getPricingTrialDays());
    }

    private VersionMetadata toVersionMetadata(PluginVersion v) {
        String base = ContractConstants.API_BASE_PATH + "/plugins/" + v.getPluginId()
                + "/versions/" + v.getVersion();
        return VersionMetadata.builder()
                .pluginId(v.getPluginId())
                .version(v.getVersion())
                .contentHash(v.getContentHash())
                .signature(v.getSignature())
                .signingKeyId(v.getSigningKeyId())
                .signatureAlg(v.getSignatureAlg())
                .manifestUrl(base + "/manifest")
                .artifactUrl(base + "/artifact")
                .sizeBytes(v.getArtifactSizeBytes())
                .publishedAt(DateTimeFormatter.ISO_INSTANT.format(v.getPublishedAt()))
                .build();
    }

    private List<String> requestedScopesOfLatest(Plugin p) {
        if (p.getLatestVersion() == null) {
            return List.of();
        }
        return versions.findByPluginIdAndVersion(p.getPluginId(), p.getLatestVersion())
                .map(this::parseRequestedScopes)
                .orElseGet(List::of);
    }

    private List<String> parseRequestedScopes(PluginVersion v) {
        try {
            PluginManifest m = objectMapper.readValue(v.getManifestJson(), PluginManifest.class);
            return m.getRequestedScopes() == null ? List.of() : m.getRequestedScopes();
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    /** Exposed for ordering tests. */
    static Comparator<String> versionOrder() {
        return SemVer.ASCENDING;
    }
}
