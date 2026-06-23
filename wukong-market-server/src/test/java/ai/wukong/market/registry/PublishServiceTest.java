package ai.wukong.market.registry;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.signing.SigningService;
import ai.wukong.market.signing.WukongSigningProperties;
import ai.wukong.market.storage.InMemoryArtifactStorage;
import ai.wukong.plugin.contract.signing.HashUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Publish pipeline (§4): versions are hashed, stored, signed, and immutable; {@code latestVersion}
 * follows SemVer. Uses real repositories (H2) + in-memory storage + an ephemeral signing key.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PublishServiceTest {

    @Autowired
    PluginRepository plugins;
    @Autowired
    PluginVersionRepository versions;

    SigningService signing;
    PublishService publish;
    InMemoryArtifactStorage storage;

    @BeforeEach
    void setUp() {
        WukongSigningProperties p = new WukongSigningProperties();
        p.setKeyId("wm-key-test");
        p.setDevEphemeralKey(true);
        signing = new SigningService(p);
        storage = new InMemoryArtifactStorage();
        publish = new PublishService(plugins, versions, storage, providerOf(signing));

        Plugin plugin = new Plugin();
        plugin.setPluginId("t.plugin");
        plugin.setName("Test Plugin");
        plugin.setStatus("published");
        plugin.setPricingModel("free");
        plugins.save(plugin);
    }

    @Test
    void publish_hashesStoresSigns_andUpdatesLatest() {
        byte[] artifact = "the-bytes".getBytes(StandardCharsets.UTF_8);
        publish.publishVersion("t.plugin", "1.0.0", "{\"schemaVersion\":\"v1\"}", artifact, "application/zip");

        PluginVersion v = versions.findByPluginIdAndVersion("t.plugin", "1.0.0").orElseThrow();
        assertEquals(HashUtil.sha256Hex(artifact), v.getContentHash());
        assertNotNull(v.getSignature(), "version must be signed");
        assertEquals("wm-key-test", v.getSigningKeyId());
        assertEquals("SHA256withRSA", v.getSignatureAlg());
        assertTrue(storage.exists(v.getArtifactStorageKey()), "artifact bytes stored");
        assertTrue(signing.verify(v.getContentHash(), v.getSignature()), "signature verifies");
        assertEquals("1.0.0", plugins.findById("t.plugin").orElseThrow().getLatestVersion());
    }

    @Test
    void republishSameVersion_isRejectedAsImmutable() {
        publish.publishVersion("t.plugin", "1.0.0", "{}", "a".getBytes(), "application/zip");
        ApiException ex = assertThrows(ApiException.class, () ->
                publish.publishVersion("t.plugin", "1.0.0", "{}", "b".getBytes(), "application/zip"));
        assertEquals("version_conflict", ex.getCode());
    }

    @Test
    void latestVersion_followsSemVer_andIgnoresPrerelease() {
        publish.publishVersion("t.plugin", "1.0.0", "{}", "a".getBytes(), "application/zip");
        publish.publishVersion("t.plugin", "1.10.0", "{}", "b".getBytes(), "application/zip");
        publish.publishVersion("t.plugin", "1.2.0", "{}", "c".getBytes(), "application/zip");
        assertEquals("1.10.0", plugins.findById("t.plugin").orElseThrow().getLatestVersion());

        publish.publishVersion("t.plugin", "2.0.0-rc1", "{}", "d".getBytes(), "application/zip");
        assertEquals("1.10.0", plugins.findById("t.plugin").orElseThrow().getLatestVersion(),
                "a prerelease must not become latest");
    }

    @Test
    void backfill_signsUnsignedRows() {
        PluginVersion unsigned = new PluginVersion();
        unsigned.setPluginId("t.plugin");
        unsigned.setVersion("0.9.0");
        unsigned.setContentHash(HashUtil.sha256Hex("x".getBytes()));
        unsigned.setManifestJson("{}");
        unsigned.setArtifactStorageKey("t.plugin/0.9.0/artifact.zip");
        unsigned.setArtifactSizeBytes(1);
        versions.save(unsigned);
        assertNull(unsigned.getSignature());

        int n = publish.backfillUnsigned();
        assertTrue(n >= 1);
        assertNotNull(versions.findByPluginIdAndVersion("t.plugin", "0.9.0").orElseThrow().getSignature());
    }

    /** Minimal ObjectProvider that always yields the given instance. */
    private static <T> ObjectProvider<T> providerOf(T instance) {
        return new ObjectProvider<>() {
            @Override
            public T getObject() {
                return instance;
            }

            @Override
            public T getObject(Object... args) {
                return instance;
            }

            @Override
            public T getIfAvailable() {
                return instance;
            }

            @Override
            public T getIfUnique() {
                return instance;
            }
        };
    }
}
