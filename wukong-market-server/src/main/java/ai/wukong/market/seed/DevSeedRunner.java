package ai.wukong.market.seed;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.domain.DeveloperRepository;
import ai.wukong.market.registry.PluginType;
import ai.wukong.market.registry.PublishService;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Seeds one sample plugin (two versions) via the real {@link PublishService}, so the seeded versions
 * are hashed, stored and <b>signed</b> exactly like a developer publish. Active only when
 * {@code wukong.seed.enabled=true} (the {@code local} profile).
 */
@Component
@ConditionalOnProperty(name = "wukong.seed.enabled", havingValue = "true")
public class DevSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedRunner.class);
    private static final String PLUGIN_ID = "acme.invoice-sync";

    private final PluginRepository plugins;
    private final DeveloperRepository developers;
    private final PublishService publish;
    private final ObjectMapper objectMapper;

    public DevSeedRunner(PluginRepository plugins, DeveloperRepository developers,
                         PublishService publish, ObjectMapper objectMapper) {
        this.plugins = plugins;
        this.developers = developers;
        this.publish = publish;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (plugins.existsById(PLUGIN_ID)) {
            return;
        }
        log.info("Seeding sample plugin '{}'", PLUGIN_ID);

        if (!developers.existsById("dev_acme")) {
            Developer dev = new Developer();
            dev.setId("dev_acme");
            dev.setName("Acme Corp");
            dev.setEmail("dev@acme.example");
            dev.setVerified(true);
            dev.setOfficial(false);
            developers.save(dev);
        }

        Plugin p = new Plugin();
        p.setPluginId(PLUGIN_ID);
        p.setName("Invoice Sync");
        p.setSummary("Sync invoices into the CRM as custom fields and tasks.");
        p.setDescription("Acme Invoice Sync keeps customer invoices in lockstep with the CRM.");
        p.setAuthor("Acme Corp");
        p.setDeveloperId("dev_acme");
        p.setType(PluginType.AI_APP.code());
        p.setTrustTier(PluginType.AI_APP.trustTier().code());
        p.setCategory("finance");
        p.setReviewState("approved");
        p.setIconUrl("https://cdn.example/acme-invoice/icon.png");
        p.setRating(4.6);
        p.setInstallCount(128);
        p.setStatus("published");
        p.setPricingModel("subscription");
        p.setPricingAmountCents(900L);
        p.setPricingCurrency("USD");
        p.setPricingPeriod("month");
        p.setPricingTrialDays(14);
        p.setScreenshots(List.of(
                "https://cdn.example/acme-invoice/s1.png",
                "https://cdn.example/acme-invoice/s2.png"));
        plugins.save(p);

        // PublishService hashes, stores and signs each version; latestVersion is recomputed there.
        publish.publishVersion(PLUGIN_ID, "1.0.0", manifestJson("1.0.0"), artifact("1.0.0"), "application/zip");
        publish.publishVersion(PLUGIN_ID, "1.1.0", manifestJson("1.1.0"), artifact("1.1.0"), "application/zip");
        log.info("Seed complete for '{}'", PLUGIN_ID);
    }

    private byte[] artifact(String version) {
        return ("ARTIFACT::" + PLUGIN_ID + "@" + version).getBytes(StandardCharsets.UTF_8);
    }

    private String manifestJson(String version) throws Exception {
        return objectMapper.writeValueAsString(buildManifest(version));
    }

    private PluginManifest buildManifest(String version) {
        PluginManifest m = new PluginManifest();
        m.setSchemaVersion("v1");

        PluginManifest.PluginMeta meta = new PluginManifest.PluginMeta();
        meta.setId(PLUGIN_ID);
        meta.setName("Invoice Sync");
        meta.setVersion(version);
        m.setPlugin(meta);

        m.setRequestedScopes(List.of("customer:view", "task:create"));

        PluginManifest.Endpoints endpoints = new PluginManifest.Endpoints();
        endpoints.setBaseUrl("https://plugin.acme.example");
        endpoints.setHealth("/healthz");
        m.setEndpoints(endpoints);

        PluginManifest.ManifestCustomField field = new PluginManifest.ManifestCustomField();
        field.setEntity("customer");
        field.setLabel("Invoice ID");
        field.setType("text");
        field.setRequired(false);
        field.setSearchable(false);
        field.setShowInList(true);
        field.setUnique(false);
        m.setCustomFields(List.of(field));

        PluginManifest.ManifestAiApplication app = new PluginManifest.ManifestAiApplication();
        app.setCode("acme_invoice");
        app.setLabel("Invoice Assistant");
        app.setIconName("doc");
        app.setDescription("Answers questions about invoices.");
        app.setSystemPrompt("You are an invoice assistant.");
        app.setDefaultRagEnabled(false);
        app.setToolGroups(List.of("knowledge"));
        app.setRecommendedQuestions(List.of("What is overdue?", "Total this month?"));
        m.setAiApplications(List.of(app));

        PluginManifest.EventSubscription sub = new PluginManifest.EventSubscription();
        sub.setEvent("customer.created");
        sub.setEndpoint("/hooks/customer-created");
        m.setEventSubscriptions(List.of(sub));

        return m;
    }
}
