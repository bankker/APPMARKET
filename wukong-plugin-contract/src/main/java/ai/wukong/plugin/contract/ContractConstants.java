package ai.wukong.plugin.contract;

import java.util.Set;

/**
 * Shared constants for the WukongMarket integration contract (v1). Kept in the dependency-free
 * module so WukongMarket and the CRM instance reference the same literals.
 */
public final class ContractConstants {

    private ContractConstants() {
    }

    /** Contract/manifest version. Encoded in the API path ({@code /api/v1}) and {@code schemaVersion}. */
    public static final String CONTRACT_VERSION = "v1";

    /** Required value of {@code manifest.schemaVersion}; the instance rejects anything else. */
    public static final String MANIFEST_SCHEMA_VERSION = "v1";

    /** Base path of the control-plane API. */
    public static final String API_BASE_PATH = "/api/v1";

    /** Header carrying a webhook payload signature (event delivery). */
    public static final String HEADER_PLUGIN_SIGNATURE = "X-Plugin-Signature";

    /** Header carrying the event type on webhook delivery. */
    public static final String HEADER_PLUGIN_EVENT = "X-Plugin-Event";

    /**
     * Built-in AI-application codes reserved by the CRM (§3.2). The Developer Portal MUST reject
     * these as {@code aiApplications[].code} at publish time (exact, case-sensitive match).
     */
    public static final Set<String> RESERVED_AI_APP_CODES = Set.of(
            "general", "crm", "product", "project", "knowledge", "address_book", "relation");

    /** Pricing models (§2.1). */
    public static final String PRICING_FREE = "free";
    public static final String PRICING_ONE_TIME = "one_time";
    public static final String PRICING_SUBSCRIPTION = "subscription";

    /** License statuses (§2.6). */
    public static final String LICENSE_ACTIVE = "active";
    public static final String LICENSE_EXPIRED = "expired";
    public static final String LICENSE_REVOKED = "revoked";

    /** @return true if {@code code} collides with a built-in (and so must be rejected at publish). */
    public static boolean isReservedAiAppCode(String code) {
        return code != null && RESERVED_AI_APP_CODES.contains(code);
    }
}
