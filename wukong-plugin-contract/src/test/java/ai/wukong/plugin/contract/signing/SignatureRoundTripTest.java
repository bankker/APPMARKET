package ai.wukong.plugin.contract.signing;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves signer ⇄ verifier interoperability — the guarantee that lets WukongMarket sign and the CRM
 * instance verify without drifting. If this passes, both sides agree on the signed bytes (§4).
 */
class SignatureRoundTripTest {

    private static KeyPair rsaKeyPair() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance(SignatureScheme.KEY_ALGORITHM);
        g.initialize(2048);
        return g.generateKeyPair();
    }

    @Test
    void signThenVerify_succeeds() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] artifact = "fake-plugin-artifact-bytes".getBytes(StandardCharsets.UTF_8);

        String contentHash = HashUtil.sha256Hex(artifact);
        SignatureSigner signer = new LocalRsaSignatureSigner("wm-key-test", kp.getPrivate());
        String signature = signer.signContentHash(contentHash);

        assertEquals("wm-key-test", signer.signingKeyId());
        assertEquals("SHA256withRSA", signer.signatureAlg());
        assertTrue(SignatureVerifier.verifyArtifact(artifact, contentHash, signature, kp.getPublic()),
                "freshly signed artifact must verify");
    }

    @Test
    void tamperedArtifact_failsHashCheck() throws Exception {
        KeyPair kp = rsaKeyPair();
        byte[] artifact = "original".getBytes(StandardCharsets.UTF_8);
        String contentHash = HashUtil.sha256Hex(artifact);
        String signature = new LocalRsaSignatureSigner("k", kp.getPrivate()).signContentHash(contentHash);

        byte[] tampered = "original-tampered".getBytes(StandardCharsets.UTF_8);
        assertFalse(SignatureVerifier.verifyArtifact(tampered, contentHash, signature, kp.getPublic()),
                "tampered bytes must fail the hash check");
    }

    @Test
    void wrongKey_failsSignature() throws Exception {
        KeyPair signing = rsaKeyPair();
        KeyPair other = rsaKeyPair();
        byte[] artifact = "bytes".getBytes(StandardCharsets.UTF_8);
        String contentHash = HashUtil.sha256Hex(artifact);
        String signature = new LocalRsaSignatureSigner("k", signing.getPrivate()).signContentHash(contentHash);

        assertFalse(SignatureVerifier.verifyArtifact(artifact, contentHash, signature, other.getPublic()),
                "signature from a different key must not verify");
    }

    @Test
    void pemRoundTrip_interoperates() throws Exception {
        KeyPair kp = rsaKeyPair();
        // emulate keys delivered as PEM (PKCS#8 private, X.509 public)
        String privPem = "-----BEGIN PRIVATE KEY-----\n"
                + java.util.Base64.getMimeEncoder().encodeToString(kp.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----";
        String pubPem = "-----BEGIN PUBLIC KEY-----\n"
                + java.util.Base64.getMimeEncoder().encodeToString(kp.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----";

        String contentHash = HashUtil.sha256Hex("artifact".getBytes(StandardCharsets.UTF_8));
        String signature = LocalRsaSignatureSigner.fromPem("wm-key-2026", privPem).signContentHash(contentHash);

        assertTrue(SignatureVerifier.verifyContentHash(contentHash, signature,
                PemKeys.publicKeyFromPem(pubPem)));
    }

    @Test
    void signingInput_isLowercaseHexUtf8() {
        byte[] input = SignatureScheme.signingInput("ABCdef");
        assertEquals("abcdef", new String(input, StandardCharsets.UTF_8),
                "signing input must be the lowercase-hex content hash as UTF-8");
    }
}
