package ai.wukong.market.instance.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InstanceApiKeyRepository extends JpaRepository<InstanceApiKey, String> {

    Optional<InstanceApiKey> findByKeyHashAndRevokedFalse(String keyHash);

    List<InstanceApiKey> findByInstanceId(String instanceId);
}
