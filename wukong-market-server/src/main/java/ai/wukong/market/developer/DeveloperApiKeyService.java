package ai.wukong.market.developer;

import ai.wukong.market.common.ApiKeys;
import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.domain.DeveloperApiKey;
import ai.wukong.market.developer.domain.DeveloperApiKeyRepository;
import ai.wukong.market.developer.domain.DeveloperRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Issues, authenticates, lists and revokes developer publish keys (scope {@code publish,sign}). */
@Service
public class DeveloperApiKeyService {

    private static final String TOKEN_PREFIX = "wk_pub";

    private final DeveloperApiKeyRepository keys;
    private final DeveloperRepository developers;

    public DeveloperApiKeyService(DeveloperApiKeyRepository keys, DeveloperRepository developers) {
        this.keys = keys;
        this.developers = developers;
    }

    /** A newly issued key: persisted record + one-time plaintext (never stored). */
    public record IssuedKey(DeveloperApiKey record, String plaintext) {
    }

    @Transactional
    public IssuedKey issue(String developerId, String name) {
        ApiKeys.Generated g = ApiKeys.generate(TOKEN_PREFIX);
        DeveloperApiKey k = new DeveloperApiKey();
        k.setId("dak_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        k.setDeveloperId(developerId);
        k.setName(name);
        k.setKeyHash(g.hash());
        k.setKeyPrefix(g.masked());
        k.setScopes("publish,sign");
        keys.save(k);
        return new IssuedKey(k, g.plaintext());
    }

    /** Resolve a bearer plaintext to its developer, touching {@code lastUsedAt}. */
    @Transactional
    public Optional<Developer> authenticate(String plaintext) {
        return keys.findByKeyHashAndRevokedFalse(ApiKeys.hash(plaintext))
                .flatMap(k -> {
                    k.setLastUsedAt(Instant.now());
                    keys.save(k);
                    return developers.findById(k.getDeveloperId());
                });
    }

    @Transactional(readOnly = true)
    public List<DeveloperApiKey> list(String developerId) {
        return keys.findByDeveloperId(developerId);
    }

    @Transactional
    public void revoke(String developerId, String keyId) {
        keys.findById(keyId)
                .filter(k -> k.getDeveloperId().equals(developerId))
                .ifPresent(k -> {
                    k.setRevoked(true);
                    keys.save(k);
                });
    }
}
