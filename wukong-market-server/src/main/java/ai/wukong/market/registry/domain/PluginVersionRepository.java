package ai.wukong.market.registry.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PluginVersionRepository extends JpaRepository<PluginVersion, Long> {

    List<PluginVersion> findByPluginId(String pluginId);

    Optional<PluginVersion> findByPluginIdAndVersion(String pluginId, String version);

    boolean existsByPluginIdAndVersion(String pluginId, String version);
}
