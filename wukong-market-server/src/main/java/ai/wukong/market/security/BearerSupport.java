package ai.wukong.market.security;

import ai.wukong.plugin.contract.dto.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.util.Optional;

/** Shared helpers for bearer-token filters: extract the token and render the contract error envelope. */
public final class BearerSupport {

    private BearerSupport() {
    }

    public static Optional<String> bearer(HttpServletRequest request) {
        String h = request.getHeader("Authorization");
        if (h != null && h.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = h.substring(7).trim();
            if (!token.isEmpty()) {
                return Optional.of(token);
            }
        }
        return Optional.empty();
    }

    public static void writeError(HttpServletResponse response, ObjectMapper mapper,
                                  int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getWriter(), new ApiError(code, message));
    }
}
