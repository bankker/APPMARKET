package ai.wukong.market.registry;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.signing.SigningService;
import ai.wukong.market.storage.ArtifactStorage;
import ai.wukong.plugin.contract.signing.HashUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Publishes an immutable, signed plugin version (contract §4). This is the reusable core behind the
 * dev seed today and the Developer Portal publish endpoint (M3) later.
 *
 * <p>Pipeline: reject re-publish (immutability) → hash artifact → store bytes → sign the hash →
 * persist → recompute {@code latestVersion}. The signed values flow straight into
 * {@code VersionMetadata}, so the instance can verify before install.</p>
 */
@Service
public class PublishService {

    private static final Logger log = LoggerFactory.getLogger(PublishService.class);

    private final PluginRepository plugins;
    private final PluginVersionRepository versions;
    private final ArtifactStorage storage;
    private final ObjectProvider<SigningService> signing;

    public PublishService(PluginRepository plugins,
                          PluginVersionRepository versions,
                          ArtifactStorage storage,
                          ObjectProvider<SigningService> signing) {
        this.plugins = plugins;
        this.versions = versions;
        this.storage = storage;
        this.signing = signing;
    }

    /** Publish a version that is immediately approved/servable (seed + trusted callers). */
    @Transactional
    public PluginVersion publishVersion(String pluginId, String version, String manifestJson,
                                        byte[] artifactBytes, String contentType) {
        return publishVersion(pluginId, version, manifestJson, artifactBytes, contentType, true);
    }

    /**
     * Publish a new version. {@code pluginId} must already exist. When {@code autoApprove} is false the
     * version starts {@code pending} and is NOT served until its review is approved (M5 gating).
     *
     * @throws ApiException version_conflict if {@code (pluginId, version)} already exists (immutable)
     */
    @Transactional
    public PluginVersion publishVersion(String pluginId, String version, String manifestJson,
                                        byte[] artifactBytes, String contentType, boolean autoApprove) {
        if (!plugins.existsById(pluginId)) {
            throw ApiException.notFound("Plugin not found: " + pluginId);
        }
        if (versions.existsByPluginIdAndVersion(pluginId, version)) {
            throw ApiException.versionConflict(
                    "Version already exists and is immutable: " + pluginId + "@" + version);
        }

        String contentHash = HashUtil.sha256Hex(artifactBytes);
        String storageKey = pluginId + "/" + version + "/artifact.zip";

        PluginVersion v = new PluginVersion();
        v.setPluginId(pluginId);
        v.setVersion(version);
        v.setContentHash(contentHash);
        v.setManifestJson(manifestJson);
        v.setArtifactStorageKey(storageKey);
        v.setArtifactSizeBytes(artifactBytes.length);
        v.setReviewState(autoApprove ? "approved" : "pending");

        SigningService signer = signing.getIfAvailable();
        if (signer != null) {
            SigningService.SignedHash sh = signer.sign(contentHash);
            v.setSignature(sh.signature());
            v.setSigningKeyId(sh.signingKeyId());
            v.setSignatureAlg(sh.signatureAlg());
        } else {
            log.warn("Publishing {}@{} UNSIGNED (no signing service available)", pluginId, version);
        }

        // Persist + flush FIRST so the uq_plugin_version constraint commits immutability before we
        // write bytes. This prevents a concurrent re-publish from overwriting an already-stored
        // artifact (storage is not enrolled in the DB transaction). §4.3 (immutable versions).
        PluginVersion saved;
        try {
            saved = versions.saveAndFlush(v);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.versionConflict(
                    "Version already exists and is immutable: " + pluginId + "@" + version);
        }
        storage.put(storageKey, artifactBytes, contentType);
        recomputeLatest(pluginId);
        log.info("Published {}@{} (sha256={}, signed={})", pluginId, version, contentHash, signer != null);
        return saved;
    }

    /** Sign any versions left unsigned (e.g. created before signing was enabled). Idempotent. */
    @Transactional
    public int backfillUnsigned() {
        SigningService signer = signing.getIfAvailable();
        if (signer == null) {
            return 0;
        }
        List<PluginVersion> all = versions.findAll();
        int n = 0;
        for (PluginVersion v : all) {
            if (v.getSignature() == null || v.getSignature().isBlank()) {
                SigningService.SignedHash sh = signer.sign(v.getContentHash());
                v.setSignature(sh.signature());
                v.setSigningKeyId(sh.signingKeyId());
                v.setSignatureAlg(sh.signatureAlg());
                versions.save(v);
                n++;
            }
        }
        if (n > 0) {
            log.info("Backfilled signatures for {} version(s)", n);
        }
        return n;
    }

    private void recomputeLatest(String pluginId) {
        refreshLatestApproved(pluginId);
    }

    /**
     * {@code latestVersion} = highest <b>approved</b> non-prerelease version (falls back to highest
     * approved of any), or null if none are approved. Pending/rejected versions are never "latest", so
     * the catalog and install only ever serve a reviewed version (M5 gating). Public so the review
     * decision can refresh it on approve/reject.
     */
    @Transactional
    public void refreshLatestApproved(String pluginId) {
        List<String> approved = versions.findByPluginId(pluginId).stream()
                .filter(v -> "approved".equals(v.getReviewState()))
                .map(PluginVersion::getVersion)
                .toList();
        String latest = approved.stream()
                .filter(v -> !SemVer.isPrerelease(v))
                .max(SemVer.ASCENDING)
                .orElseGet(() -> approved.stream().max(SemVer.ASCENDING).orElse(null));
        Plugin p = plugins.findById(pluginId).orElseThrow();
        p.setLatestVersion(latest);
        p.setUpdatedAt(Instant.now());
        plugins.save(p);
    }
}
