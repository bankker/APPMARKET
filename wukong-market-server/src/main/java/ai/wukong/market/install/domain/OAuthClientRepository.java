package ai.wukong.market.install.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OAuthClientRepository extends JpaRepository<OAuthClient, String> {

    Optional<OAuthClient> findByInstanceIdAndPluginId(String instanceId, String pluginId);
}
