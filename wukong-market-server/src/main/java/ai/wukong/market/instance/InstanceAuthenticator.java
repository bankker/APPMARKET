package ai.wukong.market.instance;

import ai.wukong.market.error.ApiException;
import ai.wukong.market.instance.domain.Instance;
import ai.wukong.market.security.BearerSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Resolves the {@code Authorization: Bearer <instanceApiKey>} on instance-facing endpoints
 * (§2.5/§2.6). Controller-level (rather than a servlet filter) so the public catalog GETs under the
 * same {@code /api/v1} prefix stay anonymous.
 */
@Component
public class InstanceAuthenticator {

    private final InstanceService instances;

    public InstanceAuthenticator(InstanceService instances) {
        this.instances = instances;
    }

    public Instance require(HttpServletRequest request) {
        String token = BearerSupport.bearer(request)
                .orElseThrow(() -> ApiException.unauthorized("Missing instance API key"));
        return instances.authenticate(token)
                .orElseThrow(() -> ApiException.unauthorized("Invalid or revoked instance API key"));
    }
}
