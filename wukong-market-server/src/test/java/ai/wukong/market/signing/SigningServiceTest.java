package ai.wukong.market.signing;

import ai.wukong.plugin.contract.signing.HashUtil;
import ai.wukong.plugin.contract.signing.PemKeys;
import ai.wukong.plugin.contract.signing.SignatureVerifier;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SigningServiceTest {

    private static WukongSigningProperties ephemeralProps() {
        WukongSigningProperties p = new WukongSigningProperties();
        p.setEnabled(true);
        p.setKeyId("wm-key-test");
        p.setDevEphemeralKey(true);
        return p;
    }

    @Test
    void signs_andSignatureVerifiesViaContractVerifierWithPublishedKey() {
        SigningService svc = new SigningService(ephemeralProps());
        String hash = HashUtil.sha256Hex("artifact-bytes".getBytes(StandardCharsets.UTF_8));

        SigningService.SignedHash sh = svc.sign(hash);
        assertEquals("wm-key-test", sh.signingKeyId());
        assertEquals("SHA256withRSA", sh.signatureAlg());
        assertTrue(svc.verify(hash, sh.signature()), "service self-verify");

        // The instance side: pin the published public key and verify with the shared contract verifier.
        List<SigningService.PublicKeyView> keys = svc.publicKeys();
        assertEquals(1, keys.size());
        assertEquals("wm-key-test", keys.get(0).keyId());
        assertTrue(keys.get(0).pem().contains("BEGIN PUBLIC KEY"));
        assertTrue(SignatureVerifier.verifyContentHash(hash, sh.signature(),
                        PemKeys.publicKeyFromPem(keys.get(0).pem())),
                "published public key must verify the signature (cross-repo interop)");
    }

    @Test
    void wrongHash_doesNotVerify() {
        SigningService svc = new SigningService(ephemeralProps());
        String hash = HashUtil.sha256Hex("a".getBytes(StandardCharsets.UTF_8));
        String sig = svc.sign(hash).signature();
        String otherHash = HashUtil.sha256Hex("b".getBytes(StandardCharsets.UTF_8));
        assertFalse(svc.verify(otherHash, sig));
    }

    @Test
    void noKeyAndNotEphemeral_failsFast() {
        WukongSigningProperties p = new WukongSigningProperties();
        p.setEnabled(true);
        p.setDevEphemeralKey(false);
        assertThrows(IllegalStateException.class, () -> new SigningService(p),
                "must refuse to start without a configured signing key in production mode");
    }
}
