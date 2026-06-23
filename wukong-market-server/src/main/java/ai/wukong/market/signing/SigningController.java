package ai.wukong.market.signing;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes the marketplace signing public key(s) for operators to pin on each instance
 * ({@code marketplace.signing.publicKeys}, contract §4.5).
 *
 * <p><b>Transparency only — not a trust root.</b> Per §4.5 the instance must NOT auto-trust a key
 * delivered in-band; an operator copies the key out-of-band into the instance's pinned-key config.
 * This endpoint exists so that copy step is convenient and auditable.</p>
 */
@RestController
@RequestMapping("/api/v1/signing")
@ConditionalOnProperty(name = "wukong.signing.enabled", havingValue = "true", matchIfMissing = true)
public class SigningController {

    private final SigningService signing;

    public SigningController(SigningService signing) {
        this.signing = signing;
    }

    /** {@code GET /api/v1/signing/keys} → the public key(s) to pin out-of-band. */
    @GetMapping("/keys")
    public List<SigningService.PublicKeyView> keys() {
        return signing.publicKeys();
    }
}
