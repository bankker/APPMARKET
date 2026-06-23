package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.dto.CreatePluginRequest;
import ai.wukong.market.developer.dto.DevViews;
import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Developer Portal API (M3) — authenticated by a {@code wk_pub} key (see DeveloperApiKeyAuthFilter).
 * Register listings, publish validated+signed versions, view the version timeline, manage listing.
 */
@RestController
@RequestMapping("/api/dev/v1")
public class DeveloperPluginController {

    private final DeveloperPublishService publish;
    private final PluginRepository plugins;
    private final PluginVersionRepository versions;

    public DeveloperPluginController(DeveloperPublishService publish, PluginRepository plugins,
                                     PluginVersionRepository versions) {
        this.publish = publish;
        this.plugins = plugins;
        this.versions = versions;
    }

    /** Live manifest validation for the editor (no persistence). */
    @PostMapping(value = "/manifest/validate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ManifestValidationResult validate(@RequestBody PluginManifest manifest,
                                             @RequestParam(required = false) String type) {
        return publish.validate(manifest, type);
    }

    @PostMapping("/plugins")
    public DevViews.PluginView register(HttpServletRequest request, @RequestBody CreatePluginRequest req) {
        Developer dev = DeveloperContext.require(request);
        return DevViews.PluginView.of(publish.registerPlugin(dev, req));
    }

    @GetMapping("/plugins")
    public List<DevViews.PluginView> myPlugins(HttpServletRequest request) {
        Developer dev = DeveloperContext.require(request);
        return plugins.findAll().stream()
                .filter(p -> dev.getId().equals(p.getDeveloperId()))
                .map(DevViews.PluginView::of)
                .toList();
    }

    @GetMapping("/plugins/{pluginId}/versions")
    public List<DevViews.VersionView> versionTimeline(HttpServletRequest request,
                                                      @PathVariable String pluginId) {
        Developer dev = DeveloperContext.require(request);
        requireOwned(dev, pluginId);
        return versions.findByPluginId(pluginId).stream()
                .sorted((a, b) -> ai.wukong.market.registry.SemVer.compare(b.getVersion(), a.getVersion()))
                .map(DevViews.VersionView::of)
                .toList();
    }

    /** Upload a new version: multipart {@code manifest} (JSON part) + {@code artifact} (bytes). */
    @PostMapping(value = "/plugins/{pluginId}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DevViews.VersionView publishVersion(HttpServletRequest request,
                                               @PathVariable String pluginId,
                                               @RequestPart("manifest") MultipartFile manifest,
                                               @RequestPart("artifact") MultipartFile artifact) throws IOException {
        Developer dev = DeveloperContext.require(request);
        // Read the manifest part as raw bytes so the part's declared content-type can't trip the
        // message converters (a JSON-typed String part would otherwise fail to bind).
        String manifestJson = new String(manifest.getBytes(), StandardCharsets.UTF_8);
        String contentType = artifact.getContentType() != null ? artifact.getContentType() : "application/zip";
        PluginVersion v = publish.publishVersion(dev, pluginId, manifestJson, artifact.getBytes(), contentType);
        return DevViews.VersionView.of(v);
    }

    /** List or unlist the plugin in the public catalog. */
    @PostMapping("/plugins/{pluginId}/listing")
    public DevViews.PluginView listing(HttpServletRequest request, @PathVariable String pluginId,
                                       @RequestParam boolean listed) {
        Developer dev = DeveloperContext.require(request);
        return DevViews.PluginView.of(publish.setListed(dev, pluginId, listed));
    }

    private void requireOwned(Developer dev, String pluginId) {
        Plugin p = plugins.findById(pluginId)
                .orElseThrow(() -> ApiException.notFound("Plugin not found: " + pluginId));
        if (!dev.getId().equals(p.getDeveloperId())) {
            throw ApiException.forbidden("Not your plugin: " + pluginId);
        }
    }
}
