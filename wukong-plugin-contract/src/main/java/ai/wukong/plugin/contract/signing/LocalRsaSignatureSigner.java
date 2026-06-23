package ai.wukong.plugin.contract.signing;

import java.security.PrivateKey;
import java.security.Signature;
import java.util.Base64;

/**
 * Reference {@link SignatureSigner} that signs with an in-memory RSA private key. Intended for dev
 * and tests. In production, WukongMarket (M2) should back the signer with a KMS / secret store and
 * never hold the raw private key in process for long, but this class is interop-correct: it signs
 * exactly {@link SignatureScheme#signingInput(String)} with {@link SignatureScheme#ALGORITHM}.
 */
public final class LocalRsaSignatureSigner implements SignatureSigner {

    private final String keyId;
    private final PrivateKey privateKey;

    public LocalRsaSignatureSigner(String keyId, PrivateKey privateKey) {
        this.keyId = keyId;
        this.privateKey = privateKey;
    }

    /** Convenience: build from a PKCS#8 PEM private key string. */
    public static LocalRsaSignatureSigner fromPem(String keyId, String pkcs8Pem) {
        return new LocalRsaSignatureSigner(keyId, PemKeys.privateKeyFromPem(pkcs8Pem));
    }

    @Override
    public String signingKeyId() {
        return keyId;
    }

    @Override
    public String signContentHash(String contentHash) {
        try {
            Signature signer = Signature.getInstance(SignatureScheme.ALGORITHM);
            signer.initSign(privateKey);
            signer.update(SignatureScheme.signingInput(contentHash));
            return Base64.getEncoder().encodeToString(signer.sign());
        } catch (Exception e) {
            throw new SignatureException("signing failed", e);
        }
    }
}
