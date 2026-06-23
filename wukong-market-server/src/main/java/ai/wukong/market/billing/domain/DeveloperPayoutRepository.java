package ai.wukong.market.billing.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeveloperPayoutRepository extends JpaRepository<DeveloperPayout, Long> {

    List<DeveloperPayout> findByDeveloperId(String developerId);
}
