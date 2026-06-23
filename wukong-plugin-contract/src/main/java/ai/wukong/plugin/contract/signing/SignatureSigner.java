package ai.wukong.plugin.contract.signing;

/**
 * Produces signatures for artifact content hashes. WukongMarket supplies the implementation, backed
 * by a key in a KMS / secret store (M2) — the private key MUST NOT live in source. A reference
 * implementation over an in-memory PEM key is provided by {@link LocalRsaSignatureSigner} for dev
 * and tests.
 *
 * <p>The signed bytes are defined by {@link SignatureScheme#signingInput(String)}, so any
 * implementation is interoperable with {@link SignatureVerifier} by construction.</p>
 */
public interface SignatureSigner {

    /** Identifier of the key in use; published as {@code signingKeyId} so instances pick the pinned key. */
    String signingKeyId();

    /** JCA algorithm name; {@code SHA256withRSA} for v1. */
    default String signatureAlg() {
        return SignatureScheme.ALGORITHM;
    }

    /**
     * Sign the {@code contentHash}.
     *
     * @param contentHash lowercase-hex SHA-256 of the artifact
     * @return base64-encoded signature suitable for {@code VersionMetadata.signature}
     */
    String signContentHash(String contentHash);
}
