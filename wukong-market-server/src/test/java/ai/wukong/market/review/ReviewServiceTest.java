package ai.wukong.market.review;

import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Auto-lint heuristics (pure — no DB). */
class ReviewServiceTest {

    private final ReviewService service = new ReviewService(null, null, null, null, new ObjectMapper());

    private Plugin plugin(String tier) {
        Plugin p = new Plugin();
        p.setPluginId("p");
        p.setTrustTier(tier);
        return p;
    }

    private PluginManifest manifestWith(List<String> scopes, String aiCode) {
        PluginManifest m = new PluginManifest();
        m.setRequestedScopes(scopes);
        if (aiCode != null) {
            PluginManifest.ManifestAiApplication a = new PluginManifest.ManifestAiApplication();
            a.setCode(aiCode);
            m.setAiApplications(List.of(a));
        }
        return m;
    }

    @Test
    void flagsHighRiskScope() {
        var findings = service.autoLint(plugin("connected"), manifestWith(List.of("customer:delete"), null));
        assertTrue(findings.stream().anyMatch(f -> f.message().contains("High-risk scope")));
    }

    @Test
    void flagsReservedAiCode() {
        var findings = service.autoLint(plugin("connected"), manifestWith(List.of(), "crm"));
        assertTrue(findings.stream().anyMatch(f -> "error".equals(f.severity()) && f.message().contains("crm")));
    }

    @Test
    void flagsSandboxedSurface() {
        var findings = service.autoLint(plugin("sandboxed"), manifestWith(List.of(), null));
        assertTrue(findings.stream().anyMatch(f -> f.message().contains("Sandboxed")));
    }

    @Test
    void cleanManifest_hasNoFindingsPlaceholder() {
        var findings = service.autoLint(plugin("declarative"), manifestWith(List.of("customer:view"), null));
        assertTrue(findings.stream().anyMatch(f -> f.message().contains("No automated findings")));
    }
}
