package ai.wukong.market.install.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PluginLicenseRepository extends JpaRepository<PluginLicense, Long> {

    Optional<PluginLicense> findByInstanceIdAndPluginId(String instanceId, String pluginId);

    Optional<PluginLicense> findByLicenseKey(String licenseKey);

    java.util.List<PluginLicense> findByInstanceId(String instanceId);
}
