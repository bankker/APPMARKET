package ai.wukong.market.registry;

import java.util.Arrays;
import java.util.Optional;

/**
 * Plugin form (形态) and its deterministic trust tier (per the product design IA). The {@code type}
 * decides the install UX and constrains what the manifest may declare; the {@code trustTier} drives
 * the consent flow on the instance.
 *
 * <p>Marketplace-internal for now — not part of the v1 wire contract (see PRODUCT_DESIGN_NOTES.md;
 * a deliberate v1.1 bump would expose it on the public catalog).</p>
 */
public enum PluginType {
    THEME("theme", TrustTier.DECLARATIVE),
    DATA_EXTENSION("data_extension", TrustTier.DECLARATIVE),
    AUTOMATION("automation", TrustTier.DECLARATIVE),

    AI_SKILL("ai_skill", TrustTier.CONNECTED),
    AI_PROVIDER("ai_provider", TrustTier.CONNECTED),
    INTEGRATION("integration", TrustTier.CONNECTED),
    AI_APP("ai_app", TrustTier.CONNECTED),

    UI_MODULE("ui_module", TrustTier.SANDBOXED),
    WIDGET("widget", TrustTier.SANDBOXED);

    public enum TrustTier {
        DECLARATIVE("declarative"),
        CONNECTED("connected"),
        SANDBOXED("sandboxed");

        private final String code;

        TrustTier(String code) {
            this.code = code;
        }

        public String code() {
            return code;
        }
    }

    private final String code;
    private final TrustTier trustTier;

    PluginType(String code, TrustTier trustTier) {
        this.code = code;
        this.trustTier = trustTier;
    }

    public String code() {
        return code;
    }

    public TrustTier trustTier() {
        return trustTier;
    }

    public static Optional<PluginType> fromCode(String code) {
        return Arrays.stream(values()).filter(t -> t.code.equals(code)).findFirst();
    }
}
