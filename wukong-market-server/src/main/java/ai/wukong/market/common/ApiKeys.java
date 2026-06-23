package ai.wukong.market.common;

import ai.wukong.plugin.contract.signing.HashUtil;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates bearer API keys (developer publish keys, instance keys). The plaintext is shown once;
 * only its sha256 hash is persisted. The masked prefix is safe to display.
 */
public final class ApiKeys {

    private static final SecureRandom RNG = new SecureRandom();

    private ApiKeys() {
    }

    /** A freshly generated key: the one-time {@code plaintext}, a {@code masked} display form, and the stored {@code hash}. */
    public record Generated(String plaintext, String masked, String hash) {
    }

    /**
     * @param tokenPrefix human-readable prefix, e.g. {@code "wk_pub"} (developer) or {@code "wk_inst"} (instance)
     */
    public static Generated generate(String tokenPrefix) {
        byte[] raw = new byte[24];
        RNG.nextBytes(raw);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        String plaintext = tokenPrefix + "_" + secret;
        String masked = tokenPrefix + "_…" + secret.substring(secret.length() - 4);
        return new Generated(plaintext, masked, hash(plaintext));
    }

    /** sha256 hex of a plaintext key, for storage/lookup. */
    public static String hash(String plaintext) {
        return HashUtil.sha256Hex(plaintext.getBytes(StandardCharsets.UTF_8));
    }
}
