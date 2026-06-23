package ai.wukong.market.install;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.instance.InstanceAuthenticator;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.plugin.contract.dto.InstallBundle;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * §2.5 install. Authenticated by {@code Authorization: Bearer <instanceApiKey>}; the body's
 * {@code instanceId} must match the authenticated instance (the key binds to one instance).
 */
@RestController
@RequestMapping("/api/v1")
public class InstallController {

    private final InstanceAuthenticator instanceAuth;
    private final InstallService installService;

    public InstallController(InstanceAuthenticator instanceAuth, InstallService installService) {
        this.instanceAuth = instanceAuth;
        this.installService = installService;
    }

    public record InstallRequest(String instanceId, String version) {
    }

    @PostMapping("/plugins/{pluginId}/install")
    public InstallBundle install(HttpServletRequest request, @PathVariable String pluginId,
                                 @RequestBody InstallRequest body) {
        Instance instance = instanceAuth.require(request);
        if (body.instanceId() != null && !instance.getId().equals(body.instanceId())) {
            throw ApiException.forbidden("instanceId does not match the authenticated instance");
        }
        return installService.install(instance.getId(), pluginId, body.version());
    }
}
