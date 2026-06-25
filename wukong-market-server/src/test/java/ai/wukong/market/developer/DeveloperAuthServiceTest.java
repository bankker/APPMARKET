package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.DeveloperAccountRepository;
import ai.wukong.market.developer.domain.DeveloperApiKeyRepository;
import ai.wukong.market.developer.domain.DeveloperRepository;
import ai.wukong.market.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Self-serve developer register/login. */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DeveloperAuthServiceTest {

    @Autowired DeveloperRepository developers;
    @Autowired DeveloperAccountRepository accounts;
    @Autowired DeveloperApiKeyRepository devKeys;

    DeveloperApiKeyService keyService;
    DeveloperAuthService auth;

    @BeforeEach
    void setUp() {
        keyService = new DeveloperApiKeyService(devKeys, developers);
        auth = new DeveloperAuthService(developers, accounts, keyService);
    }

    @Test
    void register_createsDeveloper_andReturnsUsableKey() {
        var r = auth.register("Dev@MyCorp.com", "supersecret", "MyCorp");
        assertTrue(r.developerId().startsWith("dev_"));
        assertTrue(r.apiKey().startsWith("wk_pub_"));
        // the returned key actually authenticates the dev API
        assertEquals(r.developerId(), keyService.authenticate(r.apiKey()).orElseThrow().getId());
        assertTrue(accounts.existsByEmailIgnoreCase("dev@mycorp.com"), "email stored case-insensitively");
    }

    @Test
    void register_duplicateEmail_isRejected() {
        auth.register("a@b.com", "supersecret", "A");
        ApiException ex = assertThrows(ApiException.class, () -> auth.register("A@B.com", "another8x", "A2"));
        assertEquals("conflict", ex.getCode());
    }

    @Test
    void register_weakPasswordOrBadEmail_isRejected() {
        assertEquals("invalid_request", assertThrows(ApiException.class,
                () -> auth.register("a@b.com", "short", "A")).getCode());
        assertEquals("invalid_request", assertThrows(ApiException.class,
                () -> auth.register("not-an-email", "supersecret", "A")).getCode());
    }

    @Test
    void login_verifiesPassword_andMintsFreshKey() {
        var reg = auth.register("dev@x.com", "supersecret", "X");
        var login = auth.login("DEV@x.com", "supersecret");
        assertEquals(reg.developerId(), login.developerId());
        assertNotEquals(reg.apiKey(), login.apiKey(), "login mints a fresh session key");
        assertEquals(reg.developerId(), keyService.authenticate(login.apiKey()).orElseThrow().getId());
    }

    @Test
    void login_wrongPassword_isUnauthorized() {
        auth.register("dev@x.com", "supersecret", "X");
        assertEquals("unauthorized", assertThrows(ApiException.class,
                () -> auth.login("dev@x.com", "wrongpass1")).getCode());
    }
}
