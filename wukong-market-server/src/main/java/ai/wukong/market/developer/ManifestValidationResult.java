package ai.wukong.market.developer;

import java.util.List;

/**
 * Result of validating a v1 manifest (for the live-validation editor and publish gate).
 * {@code valid} is true when there are no {@code error}-severity issues.
 */
public record ManifestValidationResult(boolean valid, List<Issue> issues) {

    /** {@code severity} is {@code error} or {@code warning}. */
    public record Issue(String severity, String field, String message) {
        public static Issue error(String field, String message) {
            return new Issue("error", field, message);
        }

        public static Issue warning(String field, String message) {
            return new Issue("warning", field, message);
        }
    }

    public List<Issue> errors() {
        return issues.stream().filter(i -> "error".equals(i.severity())).toList();
    }

    public String summary() {
        return errors().stream()
                .map(i -> i.field() + ": " + i.message())
                .reduce((a, b) -> a + "; " + b)
                .orElse("invalid manifest");
    }
}
