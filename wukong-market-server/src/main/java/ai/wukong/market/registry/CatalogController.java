package ai.wukong.market.registry;

import ai.wukong.market.storage.ArtifactStorage;
import ai.wukong.plugin.contract.dto.CatalogPage;
import ai.wukong.plugin.contract.dto.PluginDetail;
import ai.wukong.plugin.contract.dto.VersionMetadata;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.util.Optional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public, instance-facing catalog API (§2.1–2.4). Anonymous access is allowed (§2). All response
 * bodies are shared-contract DTOs.
 */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** §2.1 {@code GET /catalog?category=&q=&page=1&size=20}. */
    @GetMapping("/catalog")
    public CatalogPage catalog(@RequestParam(required = false) String category,
                               @RequestParam(required = false) String q,
                               @RequestParam(defaultValue = "1") int page,
                               @RequestParam(defaultValue = "20") int size) {
        return catalog.listCatalog(category, q, page, size);
    }

    /** §2.2 {@code GET /plugins/{pluginId}}. */
    @GetMapping("/plugins/{pluginId}")
    public PluginDetail plugin(@PathVariable String pluginId) {
        return catalog.getPluginDetail(pluginId);
    }

    /** §2.3 {@code GET /plugins/{pluginId}/versions/{version}}. */
    @GetMapping("/plugins/{pluginId}/versions/{version}")
    public VersionMetadata version(@PathVariable String pluginId, @PathVariable String version) {
        return catalog.getVersionMetadata(pluginId, version);
    }

    /** §2.4 {@code GET .../{version}/manifest} — raw v1 manifest JSON. */
    @GetMapping(value = "/plugins/{pluginId}/versions/{version}/manifest",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> manifest(@PathVariable String pluginId, @PathVariable String version) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(catalog.getManifestJson(pluginId, version));
    }

    /** §2.4 {@code GET .../{version}/artifact} — artifact bytes, or 302 to a presigned/CDN URL. */
    @GetMapping("/plugins/{pluginId}/versions/{version}/artifact")
    public ResponseEntity<byte[]> artifact(@PathVariable String pluginId, @PathVariable String version) {
        Optional<URI> redirect = catalog.artifactRedirect(pluginId, version);
        if (redirect.isPresent()) {
            return ResponseEntity.status(HttpStatus.FOUND).location(redirect.get()).build();
        }
        ArtifactStorage.StoredArtifact a = catalog.getArtifact(pluginId, version);
        return ResponseEntity.ok()
                .contentType(safeMediaType(a.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + pluginId + "-" + version + ".artifact\"")
                .body(a.content());
    }

    /** A stored content type is opaque metadata; never let a malformed value crash the response. */
    private static MediaType safeMediaType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
