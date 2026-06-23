package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.domain.DeveloperApiKeyRepository;
import ai.wukong.market.developer.domain.DeveloperRepository;
import ai.wukong.market.developer.dto.CreatePluginRequest;
import ai.wukong.market.error.ApiException;
import ai.wukong.market.registry.PublishService;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersion;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.review.ReviewService;
import ai.wukong.market.review.domain.PluginReview;
import ai.wukong.market.review.domain.PluginReviewRepository;
import ai.wukong.market.signing.SigningService;
import ai.wukong.market.signing.WukongSigningProperties;
import ai.wukong.market.storage.InMemoryArtifactStorage;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** M3 developer portal: register, validate, publish (signed), ownership, listing, API keys. */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DeveloperPortalServiceTest {

    @Autowired PluginRepository plugins;
    @Autowired PluginVersionRepository versions;
    @Autowired DeveloperRepository developers;
    @Autowired DeveloperApiKeyRepository devKeys;
    @Autowired PluginReviewRepository reviews;

    DeveloperPublishService devPublish;
    DeveloperApiKeyService keyService;
    ReviewService reviewService;
    ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        WukongSigningProperties sp = new WukongSigningProperties();
        sp.setKeyId("wm-key-test");
        sp.setDevEphemeralKey(true);
        SigningService signing = new SigningService(sp);
        PublishService publishService = new PublishService(plugins, versions,
                new InMemoryArtifactStorage(), providerOf(signing));
        reviewService = new ReviewService(reviews, plugins, versions, publishService, mapper);
        devPublish = new DeveloperPublishService(plugins, new ManifestValidator(), publishService,
                reviewService, mapper);
        keyService = new DeveloperApiKeyService(devKeys, developers);
    }

    private Developer dev(String id) {
        Developer d = new Developer();
        d.setId(id);
        d.setName("Dev " + id);
        return developers.save(d);
    }

    private CreatePluginRequest req(String id, String type) {
        return new CreatePluginRequest(id, "Name", "summary", "desc", "finance", type, "icon",
                "free", null, null, null, null);
    }

    private String manifest(String id, String version, String aiCode) throws Exception {
        PluginManifest m = new PluginManifest();
        m.setSchemaVersion("v1");
        PluginManifest.PluginMeta meta = new PluginManifest.PluginMeta();
        meta.setId(id);
        meta.setName("Name");
        meta.setVersion(version);
        m.setPlugin(meta);
        PluginManifest.ManifestAiApplication a = new PluginManifest.ManifestAiApplication();
        a.setCode(aiCode);
        a.setLabel("App");
        m.setAiApplications(List.of(a));
        return mapper.writeValueAsString(m);
    }

    @Test
    void register_publish_review_approve_andList() throws Exception {
        Developer d = dev("dev1");
        Plugin p = devPublish.registerPlugin(d, req("d.p", "ai_app"));
        assertEquals("draft", p.getStatus());
        assertEquals("ai_app", p.getType());
        assertEquals("connected", p.getTrustTier());

        PluginVersion v = devPublish.publishVersion(d, "d.p", manifest("d.p", "1.0.0", "acme_a"),
                "bytes".getBytes(), "application/zip");
        assertNotNull(v.getSignature(), "published version must be signed");

        // A dev-published version is 'pending' and NOT served (no latestVersion) until approved.
        assertEquals("pending", v.getReviewState());
        assertNull(plugins.findById("d.p").orElseThrow().getLatestVersion(), "pending version is not served");
        assertEquals("submitted", plugins.findById("d.p").orElseThrow().getReviewState());
        assertThrows(ApiException.class, () -> devPublish.setListed(d, "d.p", true),
                "cannot list before approval");

        PluginReview review = reviewService.queue(null).get(0);
        reviewService.decide(review.getId(), true, "ops", "looks good");
        assertEquals("approved", plugins.findById("d.p").orElseThrow().getReviewState());
        assertEquals("1.0.0", plugins.findById("d.p").orElseThrow().getLatestVersion(),
                "approved version becomes the served latest");

        Plugin listed = devPublish.setListed(d, "d.p", true);
        assertEquals("published", listed.getStatus());
    }

    @Test
    void rejectedVersion_isNeverServed() throws Exception {
        Developer d = dev("dev1");
        devPublish.registerPlugin(d, req("d.p", "ai_app"));
        devPublish.publishVersion(d, "d.p", manifest("d.p", "1.0.0", "acme_a"),
                "bytes".getBytes(), "application/zip");
        reviewService.decide(reviewService.queue(null).get(0).getId(), false, "ops", "no");
        assertNull(plugins.findById("d.p").orElseThrow().getLatestVersion(),
                "a rejected version must never become the served latest");
    }

    @Test
    void publish_withReservedCode_isRejected() throws Exception {
        Developer d = dev("dev1");
        devPublish.registerPlugin(d, req("d.p", "ai_app"));
        ApiException ex = assertThrows(ApiException.class, () ->
                devPublish.publishVersion(d, "d.p", manifest("d.p", "1.0.0", "crm"),
                        "bytes".getBytes(), "application/zip"));
        assertEquals("invalid_request", ex.getCode());
        assertTrue(versions.findByPluginId("d.p").isEmpty(), "nothing persisted on validation failure");
    }

    @Test
    void publish_byNonOwner_isForbidden() throws Exception {
        Developer owner = dev("owner");
        Developer other = dev("other");
        devPublish.registerPlugin(owner, req("d.p", "ai_app"));
        ApiException ex = assertThrows(ApiException.class, () ->
                devPublish.publishVersion(other, "d.p", manifest("d.p", "1.0.0", "acme_a"),
                        "bytes".getBytes(), "application/zip"));
        assertEquals("forbidden", ex.getCode());
    }

    @Test
    void publish_manifestIdMismatch_isRejected() throws Exception {
        Developer d = dev("dev1");
        devPublish.registerPlugin(d, req("d.p", "ai_app"));
        ApiException ex = assertThrows(ApiException.class, () ->
                devPublish.publishVersion(d, "d.p", manifest("WRONG.id", "1.0.0", "acme_a"),
                        "bytes".getBytes(), "application/zip"));
        assertEquals("invalid_request", ex.getCode());
    }

    @Test
    void apiKey_issue_authenticate_revoke() {
        Developer d = dev("dev1");
        DeveloperApiKeyService.IssuedKey issued = keyService.issue("dev1", "k1");
        assertTrue(issued.plaintext().startsWith("wk_pub_"));

        Optional<Developer> auth = keyService.authenticate(issued.plaintext());
        assertTrue(auth.isPresent());
        assertEquals("dev1", auth.get().getId());

        keyService.revoke("dev1", issued.record().getId());
        assertTrue(keyService.authenticate(issued.plaintext()).isEmpty(), "revoked key must not authenticate");
    }

    private static <T> ObjectProvider<T> providerOf(T instance) {
        return new ObjectProvider<>() {
            public T getObject() { return instance; }
            public T getObject(Object... args) { return instance; }
            public T getIfAvailable() { return instance; }
            public T getIfUnique() { return instance; }
        };
    }
}
