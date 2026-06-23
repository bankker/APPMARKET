package ai.wukong.plugin.contract.dto;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Plugin detail (§2.2):
 * <pre>{ pluginId, name, description, author, category, iconUrl, screenshots:[], versions:[],
 *        latestVersion, requestedScopes:[], pricing }</pre>
 */
@Data
@Builder
@NoArgsConstructor
@lombok.AllArgsConstructor
public class PluginDetail {
    private String pluginId;
    private String name;
    private String description;
    private String author;
    private String category;
    private String iconUrl;
    private List<String> screenshots;
    /** Published versions, ascending by SemVer. */
    private List<String> versions;
    private String latestVersion;
    private List<String> requestedScopes;
    private Pricing pricing;
}
