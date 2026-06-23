package ai.wukong.market.developer;

import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.developer.domain.Developer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The dev-key filter is wired only in production (FilterRegistrationBean), so here we exercise the
 * controller's own {@code DeveloperContext.require} gate directly: no principal ⇒ 401.
 */
@WebMvcTest(DeveloperPluginController.class)
class DeveloperPluginControllerAuthTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    DeveloperPublishService publish;
    @MockBean
    PluginRepository plugins;
    @MockBean
    PluginVersionRepository versions;

    @Test
    void register_withoutDeveloperPrincipal_is401() throws Exception {
        mvc.perform(post("/api/dev/v1/plugins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pluginId\":\"d.p\",\"name\":\"N\",\"type\":\"ai_app\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void register_withPrincipal_succeeds() throws Exception {
        Developer dev = new Developer();
        dev.setId("dev1");
        dev.setName("Dev");

        Plugin p = new Plugin();
        p.setPluginId("d.p");
        p.setName("N");
        p.setStatus("draft");
        p.setType("ai_app");
        p.setTrustTier("connected");
        p.setPricingModel("free");
        when(publish.registerPlugin(any(), any())).thenReturn(p);

        mvc.perform(post("/api/dev/v1/plugins")
                        .requestAttr(DeveloperContext.ATTRIBUTE, dev)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pluginId\":\"d.p\",\"name\":\"N\",\"type\":\"ai_app\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pluginId").value("d.p"))
                .andExpect(jsonPath("$.trustTier").value("connected"));
    }

    @Test
    void publishVersion_multipart_bindsManifestStringAndArtifactBytes() throws Exception {
        Developer dev = new Developer();
        dev.setId("dev1");
        dev.setName("Dev");

        PluginVersion v = new PluginVersion();
        v.setVersion("1.0.0");
        v.setContentHash("abc");
        v.setSignature("sig");
        v.setSigningKeyId("wm-key");
        v.setSignatureAlg("SHA256withRSA");
        v.setArtifactSizeBytes(2);
        when(publish.publishVersion(any(), eq("d.p"), eq("{\"schemaVersion\":\"v1\"}"), any(), any()))
                .thenReturn(v);

        MockMultipartFile manifest = new MockMultipartFile("manifest", "manifest.json",
                "application/json", "{\"schemaVersion\":\"v1\"}".getBytes());
        MockMultipartFile artifact = new MockMultipartFile("artifact", "a.zip",
                "application/zip", new byte[]{1, 2});

        mvc.perform(multipart("/api/dev/v1/plugins/d.p/versions")
                        .file(manifest).file(artifact)
                        .requestAttr(DeveloperContext.ATTRIBUTE, dev))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("1.0.0"))
                .andExpect(jsonPath("$.signed").value(true));
    }
}
