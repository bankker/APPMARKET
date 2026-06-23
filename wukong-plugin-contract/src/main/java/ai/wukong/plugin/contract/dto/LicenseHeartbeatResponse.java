package ai.wukong.plugin.contract.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * License heartbeat response (§2.6): {@code { valid, status, graceSeconds, checkedAt }}.
 * {@code status} is one of {@code active | expired | revoked}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LicenseHeartbeatResponse {
    private boolean valid;
    private String status;
    private long graceSeconds;
    /** ISO-8601 UTC instant. */
    private String checkedAt;
}
