package ai.wukong.market.developer.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeveloperApiKeyRepository extends JpaRepository<DeveloperApiKey, String> {

    Optional<DeveloperApiKey> findByKeyHashAndRevokedFalse(String keyHash);

    List<DeveloperApiKey> findByDeveloperId(String developerId);
}
