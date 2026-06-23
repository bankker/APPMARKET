package ai.wukong.market.install;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.instance.InstanceAuthenticator;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.plugin.contract.dto.LicenseHeartbeatRequest;
import ai.wukong.plugin.contract.dto.LicenseHeartbeatResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** §2.6 license heartbeat. Authenticated by {@code Bearer <instanceApiKey>}. */
@RestController
@RequestMapping("/api/v1")
public class LicenseController {

    private final InstanceAuthenticator instanceAuth;
    private final LicenseService licenseService;

    public LicenseController(InstanceAuthenticator instanceAuth, LicenseService licenseService) {
        this.instanceAuth = instanceAuth;
        this.licenseService = licenseService;
    }

    @PostMapping("/licenses/heartbeat")
    public LicenseHeartbeatResponse heartbeat(HttpServletRequest request,
                                              @RequestBody LicenseHeartbeatRequest body) {
        Instance instance = instanceAuth.require(request);
        if (body.getInstanceId() != null && !instance.getId().equals(body.getInstanceId())) {
            throw ApiException.forbidden("instanceId does not match the authenticated instance");
        }
        // Trust the authenticated instance, never the body, for the license lookup.
        return licenseService.heartbeat(instance.getId(), body.getPluginId(), body.getLicenseKey());
    }
}
