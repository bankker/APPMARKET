package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.error.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;

/** Stores/reads the authenticated {@link Developer} on the request (set by the dev-key filter). */
public final class DeveloperContext {

    public static final String ATTRIBUTE = "wukong.developer";

    private DeveloperContext() {
    }

    public static void set(HttpServletRequest request, Developer developer) {
        request.setAttribute(ATTRIBUTE, developer);
    }

    public static Developer require(HttpServletRequest request) {
        Object d = request.getAttribute(ATTRIBUTE);
        if (d instanceof Developer dev) {
            return dev;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Developer API key required");
    }
}
