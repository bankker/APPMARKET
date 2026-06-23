package ai.wukong.market.signing;

import ai.wukong.plugin.contract.signing.HashUtil;
import ai.wukong.plugin.contract.signing.LocalRsaSignatureSigner;
import ai.wukong.plugin.contract.signing.PemKeys;
import ai.wukong.plugin.contract.signing.SignatureScheme;
import ai.wukong.plugin.contract.signing.SignatureSigner;
import ai.wukong.plugin.contract.signing.SignatureVerifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.List;

/**
 * Signs artifact content hashes with the marketplace private key and exposes the public key(s) for
 * out-of-band pinning (contract §4). The private key is loaded from a secret store / KMS (env or
 * mounted file) and never logged.
 *
 * <p>This composes the dependency-free {@link SignatureSigner} from the shared contract, so what we
 * sign is byte-identical to what the instance verifies. The {@link SignatureSigner} seam also lets a
 * future KMS-backed implementation drop in without touching callers.</p>
 */
@Service
@ConditionalOnProperty(name = "wukong.signing.enabled", havingValue = "true", matchIfMissing = true)
public class SigningService {

    private static final Logger log = LoggerFactory.getLogger(SigningService.class);

    private final String keyId;
    private final SignatureSigner signer;
    private final PublicKey publicKey;

    public SigningService(WukongSigningProperties props) {
        this.keyId = props.getKeyId();
        KeyMaterial km = resolveKeyMaterial(props);
        this.signer = new LocalRsaSignatureSigner(keyId, km.privateKey());
        this.publicKey = km.publicKey();
        assertKeyPairConsistent();
        log.info("Signing service ready (keyId={}, alg={})", keyId, SignatureScheme.ALGORITHM);
    }

    /**
     * Fail fast if the public key we will publish does not verify our own signatures — a separately
     * supplied public key could otherwise split the trust root from the actual signer (§4).
     */
    private void assertKeyPairConsistent() {
        String probe = HashUtil.sha256Hex(new byte[]{0});
        if (!SignatureVerifier.verifyContentHash(probe, signer.signContentHash(probe), publicKey)) {
            throw new IllegalStateException(
                    "Configured signing public key does not match the private key (keyId=" + keyId + ")");
        }
    }

    /** Sign a content hash, returning the values for {@code VersionMetadata}. */
    public SignedHash sign(String contentHash) {
        return new SignedHash(signer.signContentHash(contentHash), keyId, signer.signatureAlg());
    }

    /** Self-verify a signature against our own public key (defense-in-depth). */
    public boolean verify(String contentHash, String signature) {
        return SignatureVerifier.verifyContentHash(contentHash, signature, publicKey);
    }

    /** Public key(s) for operators to pin on the instance ({@code marketplace.signing.publicKeys}). */
    public List<PublicKeyView> publicKeys() {
        return List.of(new PublicKeyView(keyId, toPublicPem(publicKey), SignatureScheme.ALGORITHM, "active"));
    }

    public String currentKeyId() {
        return keyId;
    }

    // ---- key resolution ----

    private record KeyMaterial(java.security.PrivateKey privateKey, PublicKey publicKey) {
    }

    private KeyMaterial resolveKeyMaterial(WukongSigningProperties props) {
        String privPem = readInline(props.getPrivateKeyPem(), props.getPrivateKeyPath(), "private key");
        if (privPem != null) {
            java.security.PrivateKey priv = PemKeys.privateKeyFromPem(privPem);
            String pubPem = readInline(props.getPublicKeyPem(), props.getPublicKeyPath(), "public key");
            PublicKey pub = (pubPem != null) ? PemKeys.publicKeyFromPem(pubPem) : derivePublicKey(priv);
            return new KeyMaterial(priv, pub);
        }
        if (props.isDevEphemeralKey()) {
            log.warn("⚠ No signing key configured — generating an EPHEMERAL dev keypair (keyId={}). "
                    + "Do NOT use in production; the public key changes on every restart.", keyId);
            KeyPair kp = generateEphemeral();
            return new KeyMaterial(kp.getPrivate(), kp.getPublic());
        }
        throw new IllegalStateException(
                "No signing key configured. Set wukong.signing.private-key-pem (or -path) from a "
                        + "secret store/KMS, or enable wukong.signing.dev-ephemeral-key for local dev.");
    }

    private static String readInline(String inline, String path, String what) {
        if (inline != null && !inline.isBlank()) {
            return inline;
        }
        if (path != null && !path.isBlank()) {
            try {
                return Files.readString(Path.of(path));
            } catch (Exception e) {
                throw new IllegalStateException("Failed to read " + what + " from " + path, e);
            }
        }
        return null;
    }

    private static PublicKey derivePublicKey(java.security.PrivateKey priv) {
        if (priv instanceof RSAPrivateCrtKey crt) {
            try {
                return KeyFactory.getInstance(SignatureScheme.KEY_ALGORITHM)
                        .generatePublic(new RSAPublicKeySpec(crt.getModulus(), crt.getPublicExponent()));
            } catch (Exception e) {
                throw new IllegalStateException("Could not derive public key from private key", e);
            }
        }
        throw new IllegalStateException(
                "Public key not provided and cannot be derived; set wukong.signing.public-key-pem");
    }

    private static KeyPair generateEphemeral() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance(SignatureScheme.KEY_ALGORITHM);
            g.initialize(2048);
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate ephemeral keypair", e);
        }
    }

    private static String toPublicPem(PublicKey key) {
        String b64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(key.getEncoded());
        return "-----BEGIN PUBLIC KEY-----\n" + b64 + "\n-----END PUBLIC KEY-----\n";
    }

    /** Signature values for a content hash. */
    public record SignedHash(String signature, String signingKeyId, String signatureAlg) {
    }

    /** A pinnable public key. */
    public record PublicKeyView(String keyId, String pem, String alg, String status) {
    }
}
