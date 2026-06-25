package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.security.BearerSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Authenticates {@code /api/dev/v1/**} with a developer publish key
 * ({@code Authorization: Bearer wk_pub_...}) and binds the {@link Developer} to the request.
 * Registered for the dev path only (see {@code SecurityFilterConfig}).
 */
public class DeveloperApiKeyAuthFilter extends OncePerRequestFilter {

    private final DeveloperApiKeyService keys;
    private final ObjectMapper mapper;

    public DeveloperApiKeyAuthFilter(DeveloperApiKeyService keys, ObjectMapper mapper) {
        this.keys = keys;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // Self-serve register/login are public — they are how a developer obtains their first key.
        if (request.getServletPath().startsWith("/api/dev/v1/auth/")) {
            chain.doFilter(request, response);
            return;
        }
        Optional<String> token = BearerSupport.bearer(request);
        if (token.isEmpty()) {
            BearerSupport.writeError(response, mapper, HttpStatus.UNAUTHORIZED.value(),
                    "unauthorized", "Missing developer API key");
            return;
        }
        Optional<Developer> developer = keys.authenticate(token.get());
        if (developer.isEmpty()) {
            BearerSupport.writeError(response, mapper, HttpStatus.UNAUTHORIZED.value(),
                    "unauthorized", "Invalid or revoked developer API key");
            return;
        }
        DeveloperContext.set(request, developer.get());
        chain.doFilter(request, response);
    }
}
