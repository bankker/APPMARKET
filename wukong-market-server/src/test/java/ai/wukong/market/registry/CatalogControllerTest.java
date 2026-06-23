package ai.wukong.market.registry;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.storage.ArtifactStorage;
import ai.wukong.plugin.contract.dto.CatalogItem;
import ai.wukong.plugin.contract.dto.CatalogPage;
import ai.wukong.plugin.contract.dto.PluginDetail;
import ai.wukong.plugin.contract.dto.Pricing;
import ai.wukong.plugin.contract.dto.VersionMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the wire shapes of §2.1–2.4 against the contract — the byte-level conformance that the
 * CRM's Marketplace Client depends on.
 */
@WebMvcTest(CatalogController.class)
class CatalogControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    CatalogService catalog;

    @Test
    void catalog_matchesContractShape() throws Exception {
        CatalogItem item = CatalogItem.builder()
                .pluginId("acme.invoice-sync").name("Invoice Sync").summary("Sync invoices")
                .category("finance").iconUrl("https://cdn/icon.png").latestVersion("1.1.0")
                .rating(4.6).installCount(128).pricing(Pricing.free()).build();
        when(catalog.listCatalog(eq("finance"), eq("inv"), eq(1), eq(20)))
                .thenReturn(new CatalogPage(List.of(item), 1, 20, 42));

        mvc.perform(get("/api/v1/catalog?category=finance&q=inv&page=1&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.total").value(42))
                .andExpect(jsonPath("$.items[0].pluginId").value("acme.invoice-sync"))
                .andExpect(jsonPath("$.items[0].latestVersion").value("1.1.0"))
                .andExpect(jsonPath("$.items[0].rating").value(4.6))
                .andExpect(jsonPath("$.items[0].installCount").value(128))
                .andExpect(jsonPath("$.items[0].pricing.model").value("free"));
    }

    @Test
    void pluginDetail_matchesContractShape() throws Exception {
        PluginDetail detail = PluginDetail.builder()
                .pluginId("acme.invoice-sync").name("Invoice Sync").description("desc")
                .author("Acme").category("finance").iconUrl("https://cdn/icon.png")
                .screenshots(List.of("https://cdn/s1.png"))
                .versions(List.of("1.0.0", "1.1.0")).latestVersion("1.1.0")
                .requestedScopes(List.of("customer:view", "task:create"))
                .pricing(Pricing.free()).build();
        when(catalog.getPluginDetail("acme.invoice-sync")).thenReturn(detail);

        mvc.perform(get("/api/v1/plugins/acme.invoice-sync"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pluginId").value("acme.invoice-sync"))
                .andExpect(jsonPath("$.versions[1]").value("1.1.0"))
                .andExpect(jsonPath("$.latestVersion").value("1.1.0"))
                .andExpect(jsonPath("$.requestedScopes[0]").value("customer:view"));
    }

    @Test
    void versionMetadata_matchesContractShape() throws Exception {
        VersionMetadata vm = VersionMetadata.builder()
                .pluginId("acme.invoice-sync").version("1.1.0")
                .contentHash("abc123").signature(null).signingKeyId(null)
                .signatureAlg("SHA256withRSA")
                .manifestUrl("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/manifest")
                .artifactUrl("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/artifact")
                .sizeBytes(12345).publishedAt("2026-06-22T10:00:00Z").build();
        when(catalog.getVersionMetadata("acme.invoice-sync", "1.1.0")).thenReturn(vm);

        mvc.perform(get("/api/v1/plugins/acme.invoice-sync/versions/1.1.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentHash").value("abc123"))
                .andExpect(jsonPath("$.signatureAlg").value("SHA256withRSA"))
                .andExpect(jsonPath("$.manifestUrl").value("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/manifest"))
                .andExpect(jsonPath("$.artifactUrl").value("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/artifact"))
                .andExpect(jsonPath("$.sizeBytes").value(12345));
    }

    @Test
    void manifest_servedAsJson() throws Exception {
        when(catalog.getManifestJson("acme.invoice-sync", "1.1.0"))
                .thenReturn("{\"schemaVersion\":\"v1\"}");

        mvc.perform(get("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/manifest"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.schemaVersion").value("v1"));
    }

    @Test
    void artifact_servedAsBytes_directMode() throws Exception {
        when(catalog.artifactRedirect("acme.invoice-sync", "1.1.0")).thenReturn(Optional.empty());
        when(catalog.getArtifact("acme.invoice-sync", "1.1.0"))
                .thenReturn(new ArtifactStorage.StoredArtifact("zip-bytes".getBytes(), "application/zip"));

        mvc.perform(get("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/artifact"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"));
    }

    @Test
    void artifact_redirectMode_returns302ToPresignedUrl() throws Exception {
        when(catalog.artifactRedirect("acme.invoice-sync", "1.1.0"))
                .thenReturn(Optional.of(URI.create("https://cdn.example/signed-url?sig=abc")));

        mvc.perform(get("/api/v1/plugins/acme.invoice-sync/versions/1.1.0/artifact"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://cdn.example/signed-url?sig=abc"));
    }

    @Test
    void notFound_returnsContractErrorEnvelope() throws Exception {
        when(catalog.getPluginDetail("missing"))
                .thenThrow(ApiException.notFound("Plugin not found: missing"));

        mvc.perform(get("/api/v1/plugins/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"))
                .andExpect(jsonPath("$.message").value("Plugin not found: missing"));
    }
}
