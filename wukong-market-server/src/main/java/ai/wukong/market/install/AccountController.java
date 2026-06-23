package ai.wukong.market.install;

import ai.wukong.market.instance.InstanceAuthenticator;
import ai.wukong.market.instance.domain.Instance;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Instance-facing account management for the consumer portal (list installs, uninstall, billing).
 * Authenticated by {@code Bearer <instanceApiKey>}; an instance only ever sees/affects its own data.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final InstanceAuthenticator instanceAuth;
    private final InstallService installService;
    private final AccountService accountService;

    public AccountController(InstanceAuthenticator instanceAuth, InstallService installService,
                            AccountService accountService) {
        this.instanceAuth = instanceAuth;
        this.installService = installService;
        this.accountService = accountService;
    }

    @GetMapping("/installs")
    public List<InstallService.InstalledView> installs(HttpServletRequest request) {
        Instance instance = instanceAuth.require(request);
        return installService.listInstalls(instance.getId());
    }

    @PostMapping("/plugins/{pluginId}/uninstall")
    public void uninstall(HttpServletRequest request, @PathVariable String pluginId) {
        Instance instance = instanceAuth.require(request);
        installService.uninstall(instance.getId(), pluginId);
    }

    @GetMapping("/account/billing")
    public AccountService.AccountBilling billing(HttpServletRequest request) {
        Instance instance = instanceAuth.require(request);
        return accountService.billing(instance.getId());
    }
}
