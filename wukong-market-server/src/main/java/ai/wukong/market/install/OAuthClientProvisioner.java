package ai.wukong.market.install;

import ai.wukong.market.common.ApiKeys;
import ai.wukong.market.install.domain.OAuthClient;
import ai.wukong.market.install.domain.OAuthClientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Provisions the OAuth client for an (instance, plugin): allocates {@code client_id} + a one-time
 * {@code client_secret} (contract §1, §5). WukongMarket only keeps the secret hash for audit — the
 * instance stores the authoritative hash and issues tokens itself.
 *
 * <p>Idempotent per (instance, plugin): re-install reuses the {@code client_id} and <b>rotates</b>
 * the secret (a fresh one-time plaintext), since the prior plaintext was never retained.</p>
 */
@Service
public class OAuthClientProvisioner {

    private final OAuthClientRepository clients;

    public OAuthClientProvisioner(OAuthClientRepository clients) {
        this.clients = clients;
    }

    /** A provisioned client: the stored record + the one-time plaintext secret. */
    public record Provisioned(OAuthClient client, String clientSecret) {
    }

    @Transactional
    public Provisioned provision(String instanceId, String pluginId, List<String> scopes) {
        ApiKeys.Generated secret = ApiKeys.generate("wk_sec");
        String scopeCsv = scopes == null ? "" : String.join(",", scopes);

        OAuthClient client = clients.findByInstanceIdAndPluginId(instanceId, pluginId).orElse(null);
        if (client == null) {
            client = new OAuthClient();
            client.setClientId(newClientId(pluginId));
            client.setInstanceId(instanceId);
            client.setPluginId(pluginId);
        } else {
            client.setRotatedAt(Instant.now());
        }
        client.setClientSecretHash(secret.hash());
        client.setScopes(scopeCsv);
        clients.save(client);
        return new Provisioned(client, secret.plaintext());
    }

    /** Remove the provisioned client for an (instance, plugin) — used on uninstall. */
    @Transactional
    public void revoke(String instanceId, String pluginId) {
        clients.findByInstanceIdAndPluginId(instanceId, pluginId).ifPresent(clients::delete);
    }

    private static String newClientId(String pluginId) {
        String slug = pluginId.replaceAll("[^a-zA-Z0-9]", "_");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40);
        }
        return "plg_" + slug + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }
}
