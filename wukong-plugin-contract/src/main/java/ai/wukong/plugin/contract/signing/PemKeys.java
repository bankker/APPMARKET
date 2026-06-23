package ai.wukong.plugin.contract.signing;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Minimal, dependency-free PEM codec for the keys this contract uses:
 * X.509 {@code SubjectPublicKeyInfo} (BEGIN PUBLIC KEY) and PKCS#8 (BEGIN PRIVATE KEY) — the
 * formats produced by {@code openssl genpkey -algorithm RSA}.
 */
public final class PemKeys {

    private PemKeys() {
    }

    /** Parse an RSA public key from a {@code -----BEGIN PUBLIC KEY-----} PEM string. */
    public static PublicKey publicKeyFromPem(String pem) {
        byte[] der = decodePem(pem, "PUBLIC KEY");
        try {
            return KeyFactory.getInstance(SignatureScheme.KEY_ALGORITHM)
                    .generatePublic(new X509EncodedKeySpec(der));
        } catch (Exception e) {
            throw new SignatureException("invalid RSA public key PEM", e);
        }
    }

    /** Parse an RSA private key from a {@code -----BEGIN PRIVATE KEY-----} (PKCS#8) PEM string. */
    public static PrivateKey privateKeyFromPem(String pem) {
        byte[] der = decodePem(pem, "PRIVATE KEY");
        try {
            return KeyFactory.getInstance(SignatureScheme.KEY_ALGORITHM)
                    .generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception e) {
            throw new SignatureException("invalid RSA private key PEM (expected PKCS#8)", e);
        }
    }

    private static byte[] decodePem(String pem, String type) {
        if (pem == null || pem.isBlank()) {
            throw new SignatureException("empty PEM for " + type);
        }
        String normalized = pem
                .replace("-----BEGIN " + type + "-----", "")
                .replace("-----END " + type + "-----", "")
                .replaceAll("\\s", "");
        try {
            return Base64.getDecoder().decode(normalized);
        } catch (IllegalArgumentException e) {
            throw new SignatureException("malformed base64 in " + type + " PEM", e);
        }
    }
}
