package ai.wukong.market.install;

import ai.wukong.market.billing.BillingService;
import ai.wukong.market.billing.WukongBillingProperties;
import ai.wukong.market.billing.domain.DeveloperPayoutRepository;
import ai.wukong.market.billing.domain.PluginPurchaseRepository;
import ai.wukong.market.install.domain.OAuthClientRepository;
import ai.wukong.market.install.domain.PluginInstallRepository;
import ai.wukong.market.install.domain.PluginLicenseRepository;
import ai.wukong.market.instance.InstanceService;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.market.instance.domain.InstanceApiKeyRepository;
import ai.wukong.market.instance.domain.InstanceRepository;
import ai.wukong.market.registry.CatalogService;
import ai.wukong.market.registry.PublishService;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.market.registry.domain.PluginVersionRepository;
import ai.wukong.market.signing.SigningService;
import ai.wukong.market.signing.WukongSigningProperties;
import ai.wukong.market.storage.InMemoryArtifactStorage;
import ai.wukong.market.storage.WukongDistributionProperties;
import ai.wukong.plugin.contract.dto.InstallBundle;
import ai.wukong.plugin.contract.dto.LicenseHeartbeatResponse;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** M4: install bundle (§2.5), OAuth provisioning (§5), licensing/heartbeat (§2.6/§6). */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class InstallLicensingServiceTest {

    @Autowired PluginRepository plugins;
    @Autowired PluginVersionRepository versions;
    @Autowired OAuthClientRepository oauthClients;
    @Autowired PluginLicenseRepository licenseRepo;
    @Autowired PluginInstallRepository installRepo;
    @Autowired InstanceRepository instanceRepo;
    @Autowired InstanceApiKeyRepository instanceKeys;
    @Autowired PluginPurchaseRepository purchaseRepo;
    @Autowired DeveloperPayoutRepository payoutRepo;

    ObjectMapper mapper = new ObjectMapper();
    PublishService publishService;
    InstallService installService;
    LicenseService licenseService;
    InstanceService instanceService;
    BillingService billingService;

    @BeforeEach
    void setUp() throws Exception {
        WukongSigningProperties sp = new WukongSigningProperties();
        sp.setKeyId("wm-key-test");
        sp.setDevEphemeralKey(true);
        SigningService signing = new SigningService(sp);
        InMemoryArtifactStorage storage = new InMemoryArtifactStorage();
        publishService = new PublishService(plugins, versions, storage, providerOf(signing));
        CatalogService catalog = new CatalogService(plugins, versions, storage, mapper,
                new WukongDistributionProperties());
        OAuthClientProvisioner provisioner = new OAuthClientProvisioner(oauthClients);
        licenseService = new LicenseService(licenseRepo);
        billingService = new BillingService(purchaseRepo, payoutRepo, plugins, new WukongBillingProperties());
        installService = new InstallService(plugins, catalog, provisioner, licenseService, installRepo,
                billingService);
        instanceService = new InstanceService(instanceRepo, instanceKeys);

        seedPlugin("acme.x", "free", null, null);
        publishService.publishVersion("acme.x", "1.0.0", manifest("acme.x", "1.0.0"),
                "bytes".getBytes(), "application/zip");
        instanceService.register("inst1", "Instance One", "https://inst1.example");
    }

    private void seedPlugin(String id, String pricing, Long amountCents, String developerId) {
        Plugin p = new Plugin();
        p.setPluginId(id);
        p.setName("X");
        p.setStatus("published");
        p.setType("ai_app");
        p.setTrustTier("connected");
        p.setPricingModel(pricing);
        p.setPricingAmountCents(amountCents);
        p.setPricingCurrency(amountCents == null ? null : "USD");
        p.setDeveloperId(developerId);
        plugins.save(p);
    }

    private String manifest(String id, String version) throws Exception {
        PluginManifest m = new PluginManifest();
        m.setSchemaVersion("v1");
        PluginManifest.PluginMeta meta = new PluginManifest.PluginMeta();
        meta.setId(id);
        meta.setName("X");
        meta.setVersion(version);
        m.setPlugin(meta);
        m.setRequestedScopes(List.of("customer:view", "task:create"));
        PluginManifest.Endpoints e = new PluginManifest.Endpoints();
        e.setBaseUrl("https://plugin.acme.example");
        m.setEndpoints(e);
        return mapper.writeValueAsString(m);
    }

    @Test
    void install_buildsSignedBundle_withProvisionedClientAndScopes() {
        InstallBundle b = installService.install("inst1", "acme.x", null);
        assertEquals("acme.x", b.getPluginId());
        assertEquals("1.0.0", b.getVersion());
        assertTrue(b.getClientId().startsWith("plg_"));
        assertTrue(b.getClientSecret().startsWith("wk_sec_"), "one-time plaintext secret");
        assertEquals(List.of("customer:view", "task:create"), b.getRequestedScopes());
        assertEquals("https://plugin.acme.example", b.getEndpoints().get("baseUrl"));
        assertNotNull(b.getVersionMetadata().getSignature(), "bundle carries the signed metadata");
        assertNull(b.getLicenseKey(), "free plugin ⇒ no license key");
    }

    @Test
    void reinstall_reusesClientId_rotatesSecret_andDoesNotDoubleCountInstalls() {
        InstallBundle first = installService.install("inst1", "acme.x", null);
        InstallBundle second = installService.install("inst1", "acme.x", null);
        assertEquals(first.getClientId(), second.getClientId(), "client id reused");
        assertNotEquals(first.getClientSecret(), second.getClientSecret(), "secret rotated");
        assertEquals(1, plugins.findById("acme.x").orElseThrow().getInstallCount());
    }

    @Test
    void paidPlugin_getsLicenseKey_andHeartbeatValidatesIt() {
        seedPlugin("acme.paid", "subscription", 900L, "dev_x");
        // a license is issued on install; emulate by ensuring + heartbeat
        Plugin paid = plugins.findById("acme.paid").orElseThrow();
        String key = licenseService.ensureLicense("inst1", paid);
        assertNotNull(key, "paid plugin gets a license key");

        LicenseHeartbeatResponse ok = licenseService.heartbeat("inst1", "acme.paid", key);
        assertTrue(ok.isValid());
        assertEquals("active", ok.getStatus());
        assertEquals(604800, ok.getGraceSeconds());

        LicenseHeartbeatResponse wrong = licenseService.heartbeat("inst1", "acme.paid", "lic_wrong");
        assertFalse(wrong.isValid());
        assertEquals("revoked", wrong.getStatus());

        // Operator revokes ⇒ a matching-key heartbeat now reports revoked + invalid (§6 kill switch).
        licenseService.setStatus("inst1", "acme.paid", "revoked");
        LicenseHeartbeatResponse revoked = licenseService.heartbeat("inst1", "acme.paid", key);
        assertFalse(revoked.isValid());
        assertEquals("revoked", revoked.getStatus());

        // Expire then re-activate ⇒ re-activation must actually restore the license.
        licenseService.setStatus("inst1", "acme.paid", "expired");
        assertEquals("expired", licenseService.heartbeat("inst1", "acme.paid", key).getStatus());
        licenseService.setStatus("inst1", "acme.paid", "active");
        LicenseHeartbeatResponse reactivated = licenseService.heartbeat("inst1", "acme.paid", key);
        assertTrue(reactivated.isValid());
        assertEquals("active", reactivated.getStatus());
    }

    @Test
    void freePlugin_heartbeatActiveWithoutKey() {
        installService.install("inst1", "acme.x", null);
        LicenseHeartbeatResponse r = licenseService.heartbeat("inst1", "acme.x", null);
        assertTrue(r.isValid());
        assertEquals("active", r.getStatus());
    }

    @Test
    void paidInstall_recordsPurchase_andDeveloperRevenueSharesAt70Percent() throws Exception {
        seedPlugin("acme.paid", "subscription", 900L, "dev_x");
        publishService.publishVersion("acme.paid", "1.0.0", manifest("acme.paid", "1.0.0"),
                "bytes".getBytes(), "application/zip");

        InstallBundle b = installService.install("inst1", "acme.paid", "1.0.0");
        assertNotNull(b.getLicenseKey(), "paid plugin issues a license key");

        BillingService.DeveloperRevenue rev = billingService.revenue("dev_x");
        assertEquals(900, rev.grossCents());
        assertEquals(630, rev.netCents());          // 70% share
        assertEquals(630, rev.balanceCents());

        billingService.recordPayout("dev_x", 600, "USD", "monthly");
        assertEquals(30, billingService.revenue("dev_x").balanceCents());
    }

    @Test
    void instanceApiKey_authenticates() {
        InstanceService.IssuedKey k = instanceService.issueKey("inst1", "k1");
        assertTrue(k.plaintext().startsWith("wk_inst_"));
        Instance i = instanceService.authenticate(k.plaintext()).orElseThrow();
        assertEquals("inst1", i.getId());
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
