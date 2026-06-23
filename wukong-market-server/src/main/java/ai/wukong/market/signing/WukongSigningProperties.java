package ai.wukong.market.signing;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds {@code wukong.signing.*}. The signing <b>private key</b> is supplied at runtime via a secret
 * store / KMS (env var or mounted file) and is NEVER committed (contract §4). For local dev only, an
 * ephemeral key may be generated on startup.
 */
@ConfigurationProperties(prefix = "wukong.signing")
public class WukongSigningProperties {

    private boolean enabled = true;

    /** Published as {@code signingKeyId} so instances pin the matching public key. */
    private String keyId = "wm-key-dev";

    /** PKCS#8 PEM private key (typically injected from a secret store via env). */
    private String privateKeyPem;

    /** Path to a PKCS#8 PEM private key file (alternative to {@link #privateKeyPem}). */
    private String privateKeyPath;

    /** X.509 PEM public key (for self-verify + the out-of-band key endpoint). */
    private String publicKeyPem;

    /** Path to an X.509 PEM public key file (alternative to {@link #publicKeyPem}). */
    private String publicKeyPath;

    /**
     * DEV ONLY. If true and no key is configured, generate an ephemeral RSA keypair at startup (logged
     * with a warning). Never enable in production — the public key changes per restart, breaking pins.
     */
    private boolean devEphemeralKey = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getKeyId() {
        return keyId;
    }

    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }

    public String getPrivateKeyPem() {
        return privateKeyPem;
    }

    public void setPrivateKeyPem(String privateKeyPem) {
        this.privateKeyPem = privateKeyPem;
    }

    public String getPrivateKeyPath() {
        return privateKeyPath;
    }

    public void setPrivateKeyPath(String privateKeyPath) {
        this.privateKeyPath = privateKeyPath;
    }

    public String getPublicKeyPem() {
        return publicKeyPem;
    }

    public void setPublicKeyPem(String publicKeyPem) {
        this.publicKeyPem = publicKeyPem;
    }

    public String getPublicKeyPath() {
        return publicKeyPath;
    }

    public void setPublicKeyPath(String publicKeyPath) {
        this.publicKeyPath = publicKeyPath;
    }

    public boolean isDevEphemeralKey() {
        return devEphemeralKey;
    }

    public void setDevEphemeralKey(boolean devEphemeralKey) {
        this.devEphemeralKey = devEphemeralKey;
    }
}
