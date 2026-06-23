package ai.wukong.plugin.contract.signing;

import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;

/**
 * Verifies an artifact signature against a pinned public key — the operation the CRM instance runs
 * before install (§4 step 2). Stateless; safe to share.
 *
 * <p>Verification = recompute SHA-256 of the artifact bytes, confirm it equals the declared
 * {@code contentHash}, then verify the base64 {@code signature} over
 * {@link SignatureScheme#signingInput(String)} with the pinned key. Any mismatch ⇒ refuse install.</p>
 */
public final class SignatureVerifier {

    private SignatureVerifier() {
    }

    /**
     * Full pre-install check: hash match + signature validity.
     *
     * @param artifactBytes the downloaded artifact
     * @param expectedContentHash {@code contentHash} from {@code VersionMetadata}
     * @param base64Signature {@code signature} from {@code VersionMetadata}
     * @param pinnedPublicKey the locally pinned public key for the declared {@code signingKeyId}
     * @return true only if the artifact is intact AND the signature is valid
     */
    public static boolean verifyArtifact(byte[] artifactBytes,
                                         String expectedContentHash,
                                         String base64Signature,
                                         PublicKey pinnedPublicKey) {
        String actual = HashUtil.sha256Hex(artifactBytes);
        if (!actual.equalsIgnoreCase(expectedContentHash)) {
            return false;
        }
        return verifyContentHash(expectedContentHash, base64Signature, pinnedPublicKey);
    }

    /**
     * Verify a signature over an already-trusted {@code contentHash} (e.g. when the hash was checked
     * separately or streamed).
     */
    public static boolean verifyContentHash(String contentHash,
                                            String base64Signature,
                                            PublicKey pinnedPublicKey) {
        if (base64Signature == null || base64Signature.isBlank()) {
            return false;
        }
        try {
            byte[] sig = Base64.getDecoder().decode(base64Signature);
            Signature verifier = Signature.getInstance(SignatureScheme.ALGORITHM);
            verifier.initVerify(pinnedPublicKey);
            verifier.update(SignatureScheme.signingInput(contentHash));
            return verifier.verify(sig);
        } catch (IllegalArgumentException e) {
            // malformed base64 signature ⇒ not valid (do not leak as a crash)
            return false;
        } catch (Exception e) {
            throw new SignatureException("signature verification failed", e);
        }
    }
}
