package ai.wukong.plugin.contract.signing;

import java.nio.charset.StandardCharsets;

/**
 * The one place that fixes <b>what bytes get signed</b> — so WukongMarket (signer) and the CRM
 * instance (verifier) can never disagree.
 *
 * <p>Contract §4 says "signature over contentHash" where {@code contentHash} is the lowercase-hex
 * SHA-256 of the artifact bytes (§2.3). "Over the hash" is ambiguous between the raw 32 digest
 * bytes and the hex string; v1 fixes it as <b>the UTF-8 bytes of the lowercase-hex contentHash
 * string</b>. The algorithm is fixed to {@code SHA256withRSA} (§4.4).</p>
 */
public final class SignatureScheme {

    /** Fixed signature algorithm for contract v1 (JCA {@link java.security.Signature} name). */
    public static final String ALGORITHM = "SHA256withRSA";

    /** Public-key algorithm used to parse pinned keys / generate the keypair. */
    public static final String KEY_ALGORITHM = "RSA";

    /** Digest used to compute {@code contentHash}. */
    public static final String DIGEST_ALGORITHM = "SHA-256";

    private SignatureScheme() {
    }

    /**
     * The exact bytes that are signed and verified, derived from the lowercase-hex content hash.
     *
     * @param contentHash lowercase-hex SHA-256 of the artifact bytes
     * @return UTF-8 bytes of {@code contentHash}
     */
    public static byte[] signingInput(String contentHash) {
        if (contentHash == null || contentHash.isBlank()) {
            throw new IllegalArgumentException("contentHash must be non-empty");
        }
        return contentHash.toLowerCase().getBytes(StandardCharsets.UTF_8);
    }
}
