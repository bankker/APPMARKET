package ai.wukong.market.developer;

import ai.wukong.plugin.contract.manifest.PluginManifest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManifestValidatorTest {

    private final ManifestValidator validator = new ManifestValidator();

    private PluginManifest base(String id, String version) {
        PluginManifest m = new PluginManifest();
        m.setSchemaVersion("v1");
        PluginManifest.PluginMeta meta = new PluginManifest.PluginMeta();
        meta.setId(id);
        meta.setName("Name");
        meta.setVersion(version);
        m.setPlugin(meta);
        return m;
    }

    private PluginManifest.ManifestAiApplication aiApp(String code) {
        PluginManifest.ManifestAiApplication a = new PluginManifest.ManifestAiApplication();
        a.setCode(code);
        a.setLabel("App");
        return a;
    }

    @Test
    void validAiAppManifest_passes() {
        PluginManifest m = base("acme.x", "1.0.0");
        m.setAiApplications(List.of(aiApp("acme_assistant")));
        m.setRequestedScopes(List.of("customer:view"));
        assertTrue(validator.validate(m, "ai_app").valid());
    }

    @Test
    void reservedAiAppCode_isRejected() {
        PluginManifest m = base("acme.x", "1.0.0");
        m.setAiApplications(List.of(aiApp("knowledge")));   // reserved built-in (§3.2)
        var result = validator.validate(m, "ai_app");
        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(i -> i.field().contains("code")));
    }

    @Test
    void wrongSchemaVersion_isRejected() {
        PluginManifest m = base("acme.x", "1.0.0");
        m.setSchemaVersion("v2");
        m.setAiApplications(List.of(aiApp("acme_a")));
        assertFalse(validator.validate(m, "ai_app").valid());
    }

    @Test
    void themeDeclaringAiApplications_failsTypeConsistency() {
        PluginManifest m = base("acme.theme", "1.0.0");
        PluginManifest.ThemeTokens t = new PluginManifest.ThemeTokens();
        t.setName("dark");
        m.setThemeTokens(t);
        m.setAiApplications(List.of(aiApp("acme_a")));   // forbidden for a declarative theme
        var result = validator.validate(m, "theme");
        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(i -> i.field().equals("aiApplications")));
    }

    @Test
    void dataExtensionWithoutCustomFields_isRejected() {
        PluginManifest m = base("acme.data", "1.0.0");
        assertFalse(validator.validate(m, "data_extension").valid());
    }

    @Test
    void badScopeShape_isRejected() {
        PluginManifest m = base("acme.x", "1.0.0");
        m.setAiApplications(List.of(aiApp("acme_a")));
        m.setRequestedScopes(List.of("not-a-scope"));
        assertFalse(validator.validate(m, "ai_app").valid());
    }

    @Test
    void unknownType_isRejected() {
        PluginManifest m = base("acme.x", "1.0.0");
        assertFalse(validator.validate(m, "nonsense_type").valid());
    }

    @Test
    void customFieldWithBadEntity_isRejected() {
        PluginManifest m = base("acme.data", "1.0.0");
        PluginManifest.ManifestCustomField f = new PluginManifest.ManifestCustomField();
        f.setEntity("invoice");   // not an allowed entity
        f.setType("text");
        f.setLabel("X");
        m.setCustomFields(List.of(f));
        assertFalse(validator.validate(m, "data_extension").valid());
    }
}
