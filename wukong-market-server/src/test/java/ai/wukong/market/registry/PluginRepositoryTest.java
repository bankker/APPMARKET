package ai.wukong.market.registry;

import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Catalog search query (§2.1): only published plugins, optional category + free-text filters.
 * Runs against embedded H2 with Hibernate-generated schema (Flyway disabled for the slice).
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PluginRepositoryTest {

    @Autowired
    PluginRepository plugins;

    private Plugin plugin(String id, String name, String category, String status) {
        Plugin p = new Plugin();
        p.setPluginId(id);
        p.setName(name);
        p.setSummary(name + " summary");
        p.setCategory(category);
        p.setStatus(status);
        p.setPricingModel("free");
        return p;
    }

    @Test
    void search_excludesUnpublished_andFiltersByCategoryAndQuery() {
        plugins.save(plugin("acme.invoice", "Invoice Sync", "finance", "published"));
        plugins.save(plugin("acme.draft", "Draft Tool", "finance", "unlisted"));
        plugins.save(plugin("acme.crm", "Contact Helper", "productivity", "published"));

        Page<Plugin> all = plugins.search(null, null, PageRequest.of(0, 20));
        assertEquals(2, all.getTotalElements(), "unlisted plugin must be excluded");

        Page<Plugin> finance = plugins.search("finance", null, PageRequest.of(0, 20));
        assertEquals(1, finance.getTotalElements());
        assertEquals("acme.invoice", finance.getContent().get(0).getPluginId());

        Page<Plugin> byQuery = plugins.search(null, "contact", PageRequest.of(0, 20));
        assertEquals(1, byQuery.getTotalElements());
        assertTrue(byQuery.getContent().get(0).getName().contains("Contact"));
    }
}
