package ai.wukong.market.review.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PluginReviewRepository extends JpaRepository<PluginReview, Long> {

    List<PluginReview> findByState(String state);

    List<PluginReview> findByPluginIdOrderByCreatedAtDesc(String pluginId);
}
