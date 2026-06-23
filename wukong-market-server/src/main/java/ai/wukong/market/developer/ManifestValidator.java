package ai.wukong.market.developer;

import ai.wukong.market.developer.ManifestValidationResult.Issue;
import ai.wukong.market.registry.PluginType;
import ai.wukong.plugin.contract.ContractConstants;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates a v1 plugin manifest (§3) and enforces the design's {@code type ⇔ manifest} consistency
 * rule. This is byte-compatible with the instance parser: it validates exactly the v1 fields and
 * rejects reserved AI-app codes (§3.2) before a version can be published.
 */
@Component
public class ManifestValidator {

    private static final Set<String> CUSTOM_FIELD_ENTITIES = Set.of("customer", "contact", "relation", "product");
    private static final Set<String> CUSTOM_FIELD_TYPES = Set.of(
            "text", "textarea", "number", "date", "datetime", "select", "multiselect", "checkbox");
    private static final Pattern SCOPE = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*:[a-zA-Z_][a-zA-Z0-9_]*$");

    /**
     * @param declaredType the type the developer is publishing as (code), or null to skip the
     *                     type⇔manifest consistency check (pure schema validation).
     */
    public ManifestValidationResult validate(PluginManifest m, String declaredType) {
        List<Issue> issues = new ArrayList<>();
        if (m == null) {
            issues.add(Issue.error("manifest", "manifest is required"));
            return new ManifestValidationResult(false, issues);
        }

        // schemaVersion
        if (!ContractConstants.MANIFEST_SCHEMA_VERSION.equals(m.getSchemaVersion())) {
            issues.add(Issue.error("schemaVersion",
                    "must be \"" + ContractConstants.MANIFEST_SCHEMA_VERSION + "\""));
        }

        // plugin meta
        if (m.getPlugin() == null) {
            issues.add(Issue.error("plugin", "plugin {id,name,version} is required"));
        } else {
            requireText(issues, "plugin.id", m.getPlugin().getId());
            requireText(issues, "plugin.name", m.getPlugin().getName());
            requireText(issues, "plugin.version", m.getPlugin().getVersion());
        }

        // customFields
        if (m.getCustomFields() != null) {
            for (int i = 0; i < m.getCustomFields().size(); i++) {
                var f = m.getCustomFields().get(i);
                String at = "customFields[" + i + "]";
                if (f.getEntity() == null || !CUSTOM_FIELD_ENTITIES.contains(f.getEntity())) {
                    issues.add(Issue.error(at + ".entity", "must be one of " + CUSTOM_FIELD_ENTITIES));
                }
                if (f.getType() == null || !CUSTOM_FIELD_TYPES.contains(f.getType())) {
                    issues.add(Issue.error(at + ".type", "must be one of " + CUSTOM_FIELD_TYPES));
                }
                requireText(issues, at + ".label", f.getLabel());
            }
        }

        // aiApplications — reject reserved codes (§3.2)
        if (m.getAiApplications() != null) {
            for (int i = 0; i < m.getAiApplications().size(); i++) {
                var app = m.getAiApplications().get(i);
                String at = "aiApplications[" + i + "]";
                requireText(issues, at + ".code", app.getCode());
                requireText(issues, at + ".label", app.getLabel());
                if (ContractConstants.isReservedAiAppCode(app.getCode())) {
                    issues.add(Issue.error(at + ".code",
                            "\"" + app.getCode() + "\" is a reserved built-in code and cannot be used"));
                }
            }
        }

        // requestedScopes shape (module:action)
        if (m.getRequestedScopes() != null) {
            for (String scope : m.getRequestedScopes()) {
                if (scope == null || !SCOPE.matcher(scope).matches()) {
                    issues.add(Issue.error("requestedScopes",
                            "scope \"" + scope + "\" must be module:action"));
                }
            }
        }

        // type ⇔ manifest consistency
        if (declaredType != null) {
            PluginType type = PluginType.fromCode(declaredType).orElse(null);
            if (type == null) {
                issues.add(Issue.error("type", "unknown plugin type \"" + declaredType + "\""));
            } else {
                checkTypeConsistency(issues, type, m);
            }
        }

        boolean valid = issues.stream().noneMatch(i -> "error".equals(i.severity()));
        return new ManifestValidationResult(valid, issues);
    }

    private void checkTypeConsistency(List<Issue> issues, PluginType type, PluginManifest m) {
        boolean hasAiApps = notEmpty(m.getAiApplications());
        boolean hasCustomFields = notEmpty(m.getCustomFields());
        boolean hasEndpoints = m.getEndpoints() != null && m.getEndpoints().getBaseUrl() != null
                && !m.getEndpoints().getBaseUrl().isBlank();
        boolean hasEvents = notEmpty(m.getEventSubscriptions());
        boolean hasUi = notEmpty(m.getUiExtensions());
        boolean hasTheme = m.getThemeTokens() != null;
        boolean hasScopes = notEmpty(m.getRequestedScopes());

        switch (type) {
            case THEME -> {
                if (!hasTheme) {
                    issues.add(Issue.error("themeTokens", "type 'theme' must declare themeTokens"));
                }
                forbid(issues, type, "aiApplications", hasAiApps);
                forbid(issues, type, "customFields", hasCustomFields);
                forbid(issues, type, "endpoints", hasEndpoints);
                forbid(issues, type, "requestedScopes", hasScopes);
                forbid(issues, type, "uiExtensions", hasUi);
            }
            case DATA_EXTENSION -> {
                if (!hasCustomFields) {
                    issues.add(Issue.error("customFields", "type 'data_extension' must declare customFields"));
                }
                forbid(issues, type, "aiApplications", hasAiApps);
                forbid(issues, type, "endpoints", hasEndpoints);
                forbid(issues, type, "uiExtensions", hasUi);
            }
            case AUTOMATION -> {
                if (!hasEvents) {
                    issues.add(Issue.error("eventSubscriptions",
                            "type 'automation' must declare eventSubscriptions"));
                }
                forbid(issues, type, "aiApplications", hasAiApps);
                forbid(issues, type, "uiExtensions", hasUi);
            }
            case AI_SKILL, AI_APP -> {
                if (!hasAiApps) {
                    issues.add(Issue.error("aiApplications",
                            "type '" + type.code() + "' must declare aiApplications"));
                }
                forbid(issues, type, "uiExtensions", hasUi);
            }
            case AI_PROVIDER -> forbid(issues, type, "uiExtensions", hasUi);
            case INTEGRATION -> {
                if (!hasEndpoints && !hasEvents) {
                    issues.add(Issue.error("endpoints",
                            "type 'integration' must declare endpoints.baseUrl or eventSubscriptions"));
                }
                forbid(issues, type, "uiExtensions", hasUi);
            }
            case UI_MODULE, WIDGET -> {
                if (!hasUi) {
                    issues.add(Issue.error("uiExtensions",
                            "type '" + type.code() + "' must declare uiExtensions"));
                }
            }
        }
    }

    private static void forbid(List<Issue> issues, PluginType type, String field, boolean present) {
        if (present) {
            issues.add(Issue.error(field,
                    "type '" + type.code() + "' (" + type.trustTier().code() + ") must not declare " + field));
        }
    }

    private static boolean notEmpty(List<?> list) {
        return list != null && !list.isEmpty();
    }

    private static void requireText(List<Issue> issues, String field, String value) {
        if (value == null || value.isBlank()) {
            issues.add(Issue.error(field, "is required"));
        }
    }
}
