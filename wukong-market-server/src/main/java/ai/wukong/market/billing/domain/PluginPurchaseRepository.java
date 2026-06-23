package ai.wukong.market.billing.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PluginPurchaseRepository extends JpaRepository<PluginPurchase, Long> {

    List<PluginPurchase> findByDeveloperId(String developerId);

    List<PluginPurchase> findByPluginId(String pluginId);

    List<PluginPurchase> findByInstanceId(String instanceId);
}
