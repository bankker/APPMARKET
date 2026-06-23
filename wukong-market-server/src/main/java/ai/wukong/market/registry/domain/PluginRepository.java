package ai.wukong.market.registry.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PluginRepository extends JpaRepository<Plugin, String> {

    /**
     * Catalog search (§2.1): published plugins, optional category filter, optional free-text {@code q}
     * over name/summary. Null/blank filters are ignored.
     */
    @Query("""
            select p from Plugin p
            where p.status = 'published'
              and (:category is null or p.category = :category)
              and (:q is null
                   or lower(p.name) like lower(concat('%', :q, '%'))
                   or lower(p.summary) like lower(concat('%', :q, '%')))
            """)
    Page<Plugin> search(@Param("category") String category,
                        @Param("q") String q,
                        Pageable pageable);
}
