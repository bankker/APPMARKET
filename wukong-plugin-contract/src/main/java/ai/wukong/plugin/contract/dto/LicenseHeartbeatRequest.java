package ai.wukong.plugin.contract.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * License heartbeat request (§2.6). Implemented in M4.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LicenseHeartbeatRequest {
    private String instanceId;
    private String pluginId;
    private String version;
    private String licenseKey;
}
