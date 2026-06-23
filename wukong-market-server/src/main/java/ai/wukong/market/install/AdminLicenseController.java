package ai.wukong.market.install;

import ai.wukong.market.error.ApiException;
import ai.wukong.plugin.contract.ContractConstants;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/** Admin license governance (M5/M6) — revoke or expire a license so heartbeat disables it (§6). */
@RestController
@RequestMapping("/api/admin/v1/licenses")
public class AdminLicenseController {

    private static final Set<String> SETTABLE = Set.of(
            ContractConstants.LICENSE_ACTIVE, ContractConstants.LICENSE_EXPIRED, ContractConstants.LICENSE_REVOKED);

    private final LicenseService licenses;

    public AdminLicenseController(LicenseService licenses) {
        this.licenses = licenses;
    }

    public record LicenseStatusRequest(String instanceId, String pluginId, String status) {
    }

    @PostMapping("/status")
    public void setStatus(@RequestBody LicenseStatusRequest req) {
        if (req.instanceId() == null || req.pluginId() == null || !SETTABLE.contains(req.status())) {
            throw ApiException.invalidRequest("instanceId, pluginId and status (active|expired|revoked) required");
        }
        if (!licenses.setStatus(req.instanceId(), req.pluginId(), req.status())) {
            throw ApiException.notFound("license not found for " + req.instanceId() + "/" + req.pluginId());
        }
    }
}
