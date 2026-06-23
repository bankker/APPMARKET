package ai.wukong.market.instance;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.market.instance.domain.InstanceApiKey;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Operator/admin onboarding for instances/tenants (M6) — behind the admin token. Registers an
 * instance and issues its first {@code wk_inst} key (plaintext shown ONCE).
 */
@RestController
@RequestMapping("/api/admin/v1/instances")
public class AdminInstanceController {

    private final InstanceService instances;

    public AdminInstanceController(InstanceService instances) {
        this.instances = instances;
    }

    public record RegisterInstanceRequest(String id, String name, String baseUrl) {
    }

    public record InstanceView(String id, String name, String baseUrl, String status) {
        static InstanceView of(Instance i) {
            return new InstanceView(i.getId(), i.getName(), i.getBaseUrl(), i.getStatus());
        }
    }

    public record IssuedInstanceKey(String id, String masked, String plaintext) {
    }

    public record RegisteredInstance(InstanceView instance, IssuedInstanceKey firstKey) {
    }

    @GetMapping
    public List<InstanceView> list() {
        return instances.list().stream().map(InstanceView::of).toList();
    }

    @PostMapping
    public RegisteredInstance register(@RequestBody RegisterInstanceRequest req) {
        if (req.id() == null || req.id().isBlank() || req.name() == null || req.name().isBlank()) {
            throw ApiException.invalidRequest("id and name are required");
        }
        if (instances.exists(req.id())) {
            throw ApiException.conflict("instance already exists: " + req.id());
        }
        Instance i = instances.register(req.id(), req.name(), req.baseUrl());
        InstanceService.IssuedKey key = instances.issueKey(i.getId(), "initial instance key");
        return new RegisteredInstance(InstanceView.of(i),
                new IssuedInstanceKey(key.record().getId(), key.record().getKeyPrefix(), key.plaintext()));
    }

    @PostMapping("/{instanceId}/keys")
    public IssuedInstanceKey issueKey(@PathVariable String instanceId,
                                      @RequestParam(defaultValue = "instance key") String name) {
        requireInstance(instanceId);
        InstanceService.IssuedKey key = instances.issueKey(instanceId, name);
        return new IssuedInstanceKey(key.record().getId(), key.record().getKeyPrefix(), key.plaintext());
    }

    public record InstanceKeyView(String id, String name, String masked, boolean revoked,
                                  Instant lastUsedAt, Instant createdAt) {
        static InstanceKeyView of(InstanceApiKey k) {
            return new InstanceKeyView(k.getId(), k.getName(), k.getKeyPrefix(), k.isRevoked(),
                    k.getLastUsedAt(), k.getCreatedAt());
        }
    }

    @GetMapping("/{instanceId}/keys")
    public List<InstanceKeyView> keys(@PathVariable String instanceId) {
        requireInstance(instanceId);
        return instances.listKeys(instanceId).stream().map(InstanceKeyView::of).toList();
    }

    @DeleteMapping("/{instanceId}/keys/{keyId}")
    public void revokeKey(@PathVariable String instanceId, @PathVariable String keyId) {
        requireInstance(instanceId);
        instances.revokeKey(instanceId, keyId);
    }

    /** Suspend or reactivate an instance (a suspended instance cannot authenticate). */
    @PostMapping("/{instanceId}/status")
    public InstanceView setStatus(@PathVariable String instanceId, @RequestParam String status) {
        requireInstance(instanceId);
        if (!Set.of("active", "suspended").contains(status)) {
            throw ApiException.invalidRequest("status must be active or suspended");
        }
        instances.setStatus(instanceId, status);
        return InstanceView.of(instances.list().stream()
                .filter(i -> i.getId().equals(instanceId)).findFirst().orElseThrow());
    }

    private void requireInstance(String instanceId) {
        if (!instances.exists(instanceId)) {
            throw ApiException.notFound("instance not found: " + instanceId);
        }
    }
}
