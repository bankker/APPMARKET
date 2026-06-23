package ai.wukong.plugin.contract.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Standard error envelope (§0/§2): {@code { "error": "<code>", "message": "<text>" }}.
 *
 * <p>v1 {@code error} codes (the contract did not enumerate these): {@code not_found},
 * {@code invalid_request}, {@code unauthorized}, {@code forbidden}, {@code version_conflict},
 * {@code signature_unavailable}, {@code internal}.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiError {
    private String error;
    private String message;
}
