package ai.wukong.market.error;

import org.springframework.http.HttpStatus;

/**
 * Carries a contract error {@code code} (see {@link ai.wukong.plugin.contract.dto.ApiError}) and the
 * HTTP status to emit. Thrown by services; rendered by {@link ApiExceptionHandler}.
 */
public class ApiException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", message);
    }

    public static ApiException invalidRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    public static ApiException versionConflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "version_conflict", message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "conflict", message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "forbidden", message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", message);
    }

    public static ApiException signatureUnavailable(String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "signature_unavailable", message);
    }
}
