package ai.wukong.plugin.contract.dto;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One row in the public catalog listing (§2.1).
 *
 * <pre>{ pluginId, name, summary, category, iconUrl, latestVersion, rating, installCount, pricing }</pre>
 */
@Data
@Builder
@NoArgsConstructor
@lombok.AllArgsConstructor
public class CatalogItem {
    private String pluginId;
    private String name;
    private String summary;
    private String category;
    private String iconUrl;
    private String latestVersion;
    /** 0–5, or null when unrated. */
    private Double rating;
    private long installCount;
    private Pricing pricing;
}
