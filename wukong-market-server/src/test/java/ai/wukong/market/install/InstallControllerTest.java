package ai.wukong.market.install;

import ai.wukong.market.instance.InstanceAuthenticator;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.plugin.contract.dto.InstallBundle;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InstallController.class)
class InstallControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    InstanceAuthenticator instanceAuth;
    @MockBean
    InstallService installService;

    private Instance instance(String id) {
        Instance i = new Instance();
        i.setId(id);
        i.setName(id);
        return i;
    }

    @Test
    void install_returnsBundleShape() throws Exception {
        when(instanceAuth.require(any())).thenReturn(instance("inst1"));
        when(installService.install(eq("inst1"), eq("acme.x"), any()))
                .thenReturn(InstallBundle.builder()
                        .pluginId("acme.x").version("1.0.0").clientId("plg_acme_x_abc")
                        .clientSecret("wk_sec_secret").requestedScopes(List.of("customer:view"))
                        .licenseKey(null).build());

        mvc.perform(post("/api/v1/plugins/acme.x/install")
                        .header("Authorization", "Bearer wk_inst_xyz")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instanceId\":\"inst1\",\"version\":\"1.0.0\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value("plg_acme_x_abc"))
                .andExpect(jsonPath("$.clientSecret").value("wk_sec_secret"))
                .andExpect(jsonPath("$.requestedScopes[0]").value("customer:view"));
    }

    @Test
    void install_instanceIdMismatch_isForbidden() throws Exception {
        when(instanceAuth.require(any())).thenReturn(instance("inst1"));

        mvc.perform(post("/api/v1/plugins/acme.x/install")
                        .header("Authorization", "Bearer wk_inst_xyz")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instanceId\":\"other\",\"version\":\"1.0.0\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
    }
}
