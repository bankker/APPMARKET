package ai.wukong.market.developer.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DeveloperAccountRepository extends JpaRepository<DeveloperAccount, String> {

    @Query("select a from DeveloperAccount a where lower(a.email) = lower(:email)")
    Optional<DeveloperAccount> findByEmailIgnoreCase(@Param("email") String email);

    boolean existsByEmailIgnoreCase(String email);
}
