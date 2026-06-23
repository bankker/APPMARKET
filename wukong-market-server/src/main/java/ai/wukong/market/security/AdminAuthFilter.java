package ai.wukong.market.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

/**
 * Authenticates {@code /api/admin/v1/**} with a static operator token. Uses constant-time comparison;
 * if no token is configured, the admin surface is denied entirely (fail closed).
 */
public class AdminAuthFilter extends OncePerRequestFilter {

    private final WukongAdminProperties props;
    private final ObjectMapper mapper;

    public AdminAuthFilter(WukongAdminProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!props.isConfigured()) {
            BearerSupport.writeError(response, mapper, HttpStatus.SERVICE_UNAVAILABLE.value(),
                    "unauthorized", "Admin surface is disabled (no wukong.admin.token configured)");
            return;
        }
        Optional<String> token = BearerSupport.bearer(request);
        if (token.isEmpty() || !constantTimeEquals(token.get(), props.getToken())) {
            BearerSupport.writeError(response, mapper, HttpStatus.UNAUTHORIZED.value(),
                    "unauthorized", "Invalid admin token");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
