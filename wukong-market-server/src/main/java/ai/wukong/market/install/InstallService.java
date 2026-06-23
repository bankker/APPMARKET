package ai.wukong.market.install;

import ai.wukong.market.billing.BillingService;
import ai.wukong.market.error.ApiException;
import ai.wukong.market.install.domain.PluginInstall;
import ai.wukong.market.install.domain.PluginInstallRepository;
import ai.wukong.market.registry.CatalogService;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.plugin.contract.dto.InstallBundle;
import ai.wukong.plugin.contract.dto.VersionMetadata;
import ai.wukong.plugin.contract.manifest.PluginManifest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the install bundle (§2.5 / §5): resolve the version, provision an OAuth client, issue a
 * license, record the install, and assemble the signed {@code VersionMetadata} the instance verifies
 * before install.
 */
@Service
public class InstallService {

    private final PluginRepository plugins;
    private final CatalogService catalog;
    private final OAuthClientProvisioner provisioner;
    private final LicenseService licenses;
    private final PluginInstallRepository installs;
    private final BillingService billing;

    public InstallService(PluginRepository plugins, CatalogService catalog,
                          OAuthClientProvisioner provisioner, LicenseService licenses,
                          PluginInstallRepository installs, BillingService billing) {
        this.plugins = plugins;
        this.catalog = catalog;
        this.provisioner = provisioner;
        this.licenses = licenses;
        this.installs = installs;
        this.billing = billing;
    }

    @Transactional
    public InstallBundle install(String instanceId, String pluginId, String requestedVersion) {
        Plugin plugin = plugins.findById(pluginId)
                .orElseThrow(() -> ApiException.notFound("Plugin not found: " + pluginId));
        if (!"published".equals(plugin.getStatus())) {
            throw ApiException.notFound("Plugin not available: " + pluginId);
        }

        String version = (requestedVersion == null || requestedVersion.isBlank())
                ? plugin.getLatestVersion() : requestedVersion;
        if (version == null) {
            throw ApiException.invalidRequest("Plugin has no published version: " + pluginId);
        }

        // Resolves the signed metadata (throws not_found if the version is unknown).
        VersionMetadata metadata = catalog.getVersionMetadata(pluginId, version);
        PluginManifest manifest = catalog.getParsedManifest(pluginId, version);
        List<String> scopes = manifest.getRequestedScopes() == null ? List.of() : manifest.getRequestedScopes();

        OAuthClientProvisioner.Provisioned client = provisioner.provision(instanceId, pluginId, scopes);
        String licenseKey = licenses.ensureLicense(instanceId, plugin);
        recordInstall(instanceId, plugin, version, client.client().getClientId());

        return InstallBundle.builder()
                .pluginId(pluginId)
                .version(version)
                .clientId(client.client().getClientId())
                .clientSecret(client.clientSecret())
                .requestedScopes(scopes)
                .endpoints(endpoints(manifest))
                .versionMetadata(metadata)
                .licenseKey(licenseKey)
                .build();
    }

    private void recordInstall(String instanceId, Plugin plugin, String version, String clientId) {
        PluginInstall install = installs.findByInstanceIdAndPluginId(instanceId, plugin.getPluginId())
                .orElse(null);
        if (install == null) {
            install = new PluginInstall();
            install.setInstanceId(instanceId);
            install.setPluginId(plugin.getPluginId());
            install.setInstalledAt(Instant.now());
            plugin.setInstallCount(plugin.getInstallCount() + 1);
            plugins.save(plugin);
            billing.recordPurchaseIfPaid(instanceId, plugin);   // paid plugins ⇒ purchase (M5)
        }
        install.setVersion(version);
        install.setClientId(clientId);
        install.setUpdatedAt(Instant.now());
        installs.save(install);
    }

    private Map<String, String> endpoints(PluginManifest manifest) {
        Map<String, String> map = new LinkedHashMap<>();
        if (manifest.getEndpoints() != null && manifest.getEndpoints().getBaseUrl() != null) {
            map.put("baseUrl", manifest.getEndpoints().getBaseUrl());
        }
        return map;
    }
}
