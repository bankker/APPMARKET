package ai.wukong.market.install.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PluginInstallRepository extends JpaRepository<PluginInstall, Long> {

    Optional<PluginInstall> findByInstanceIdAndPluginId(String instanceId, String pluginId);

    long countByPluginId(String pluginId);
}
