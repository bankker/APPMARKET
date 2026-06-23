package ai.wukong.market.signing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SigningController.class)
class SigningControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    SigningService signing;

    @Test
    void keys_exposesPublicKeyForOutOfBandPinning() throws Exception {
        when(signing.publicKeys()).thenReturn(List.of(
                new SigningService.PublicKeyView("wm-key-2026",
                        "-----BEGIN PUBLIC KEY-----\nMII...\n-----END PUBLIC KEY-----\n",
                        "SHA256withRSA", "active")));

        mvc.perform(get("/api/v1/signing/keys"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].keyId").value("wm-key-2026"))
                .andExpect(jsonPath("$[0].alg").value("SHA256withRSA"))
                .andExpect(jsonPath("$[0].status").value("active"))
                .andExpect(jsonPath("$[0].pem").value(org.hamcrest.Matchers.containsString("BEGIN PUBLIC KEY")));
    }
}
