package ai.wukong.plugin.contract.signing;

/** Raised when signing or verification cannot be performed (bad key, bad encoding, JCA failure). */
public class SignatureException extends RuntimeException {
    public SignatureException(String message, Throwable cause) {
        super(message, cause);
    }

    public SignatureException(String message) {
        super(message);
    }
}
