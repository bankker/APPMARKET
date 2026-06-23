package ai.wukong.plugin.contract.manifest;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Declarative plugin manifest, schema v1.
 *
 * <p><b>Byte-compatibility contract (§3 of INTEGRATION_CONTRACT.md).</b> This is the v1 wire
 * format. It is a <i>superset</i> of the CRM's {@code com.kakarote.ai_crm.entity.BO.PluginManifest}:
 * the CRM today parses only {@link #schemaVersion}, {@link #plugin}, {@link #customFields} and
 * {@link #aiApplications}; the remaining top-level fields ({@link #requestedScopes},
 * {@link #endpoints}, {@link #aiProviders}, {@link #themeTokens}, {@link #eventSubscriptions},
 * {@link #uiExtensions}) are accepted-and-ignored by the instance (Jackson
 * {@code fail-on-unknown=false}). For the four fields the CRM <i>does</i> parse, the JSON property
 * names of every nested type below MUST stay identical to the CRM class. That is the guarantee.</p>
 */
@Data
public class PluginManifest {

    /** REQUIRED. The instance rejects anything other than {@code "v1"}. */
    private String schemaVersion;

    private PluginMeta plugin;

    /** {@code module:action} permission strings the plugin declares (granted at install-time). */
    private List<String> requestedScopes;

    /** Out-of-process backend (P2). */
    private Endpoints endpoints;

    private List<ManifestCustomField> customFields;

    private List<ManifestAiApplication> aiApplications;

    /** Reserved (P1-b follow-up). */
    private List<Object> aiProviders;

    /** Reserved (partial). */
    private ThemeTokens themeTokens;

    private List<EventSubscription> eventSubscriptions;

    /** Reserved (P4, iframe sandbox). */
    private List<Object> uiExtensions;

    @Data
    public static class PluginMeta {
        private String id;
        private String name;
        private String version;
    }

    @Data
    public static class Endpoints {
        private String baseUrl;
        private String health;
    }

    /**
     * Byte-compatible with {@code PluginManifest.ManifestCustomField} on the instance.
     */
    @Data
    public static class ManifestCustomField {
        /** Entity: customer | contact | relation | product. */
        private String entity;
        /** REQUIRED display label. */
        private String label;
        /** text|textarea|number|date|datetime|select|multiselect|checkbox. */
        private String type;
        private String defaultValue;
        private String placeholder;
        private Boolean required;
        private Boolean searchable;
        private Boolean showInList;
        private Boolean unique;
    }

    /**
     * Byte-compatible with {@code PluginManifest.ManifestAiApplication} on the instance.
     */
    @Data
    public static class ManifestAiApplication {
        /** Application code; must NOT collide with built-ins (reserved codes are rejected at publish). */
        private String code;
        private String label;
        private String iconName;
        private String description;
        private String systemPrompt;
        private Boolean defaultRagEnabled;
        /** Built-in tool groups load tools; custom groups are inert until the P1-b follow-up. */
        private List<String> toolGroups;
        private List<String> recommendedQuestions;
    }

    @Data
    public static class ThemeTokens {
        private String name;
        private Map<String, String> variables;
    }

    @Data
    public static class EventSubscription {
        private String event;
        private String endpoint;
    }
}
