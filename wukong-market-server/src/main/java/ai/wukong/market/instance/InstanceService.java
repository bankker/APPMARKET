package ai.wukong.market.instance;

import ai.wukong.market.common.ApiKeys;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.market.instance.domain.InstanceApiKey;
import ai.wukong.market.instance.domain.InstanceApiKeyRepository;
import ai.wukong.market.instance.domain.InstanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Registers instances/tenants and issues/authenticates their API keys (contract §2 auth, M6 core). */
@Service
public class InstanceService {

    private static final String TOKEN_PREFIX = "wk_inst";

    private final InstanceRepository instances;
    private final InstanceApiKeyRepository keys;

    public InstanceService(InstanceRepository instances, InstanceApiKeyRepository keys) {
        this.instances = instances;
        this.keys = keys;
    }

    public record IssuedKey(InstanceApiKey record, String plaintext) {
    }

    @Transactional
    public Instance register(String id, String name, String baseUrl) {
        Instance i = new Instance();
        i.setId(id);
        i.setName(name);
        i.setBaseUrl(baseUrl);
        i.setStatus("active");
        return instances.save(i);
    }

    @Transactional
    public IssuedKey issueKey(String instanceId, String name) {
        ApiKeys.Generated g = ApiKeys.generate(TOKEN_PREFIX);
        InstanceApiKey k = new InstanceApiKey();
        k.setId("iak_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        k.setInstanceId(instanceId);
        k.setName(name);
        k.setKeyHash(g.hash());
        k.setKeyPrefix(g.masked());
        keys.save(k);
        return new IssuedKey(k, g.plaintext());
    }

    /** Resolve a bearer plaintext to an active instance, touching {@code lastUsedAt}. */
    @Transactional
    public Optional<Instance> authenticate(String plaintext) {
        return keys.findByKeyHashAndRevokedFalse(ApiKeys.hash(plaintext))
                .flatMap(k -> {
                    k.setLastUsedAt(Instant.now());
                    keys.save(k);
                    return instances.findById(k.getInstanceId());
                })
                .filter(i -> "active".equals(i.getStatus()));
    }

    @Transactional(readOnly = true)
    public List<Instance> list() {
        return instances.findAll();
    }

    @Transactional(readOnly = true)
    public List<InstanceApiKey> listKeys(String instanceId) {
        return keys.findByInstanceId(instanceId);
    }

    @Transactional
    public void revokeKey(String instanceId, String keyId) {
        keys.findById(keyId)
                .filter(k -> k.getInstanceId().equals(instanceId))
                .ifPresent(k -> {
                    k.setRevoked(true);
                    keys.save(k);
                });
    }

    @Transactional
    public void setStatus(String instanceId, String status) {
        instances.findById(instanceId).ifPresent(i -> {
            i.setStatus(status);
            instances.save(i);
        });
    }

    public boolean exists(String instanceId) {
        return instances.existsById(instanceId);
    }
}
