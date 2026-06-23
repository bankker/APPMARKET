package ai.wukong.plugin.contract.signing;

import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** SHA-256 helpers producing the lowercase-hex {@code contentHash} used across the contract. */
public final class HashUtil {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private HashUtil() {
    }

    /** Lowercase-hex SHA-256 of the given bytes. */
    public static String sha256Hex(byte[] bytes) {
        return toHex(digest().digest(bytes));
    }

    /** Lowercase-hex SHA-256 of a stream, read in chunks (does not close the stream). */
    public static String sha256Hex(InputStream in) {
        try {
            MessageDigest md = digest();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                md.update(buf, 0, n);
            }
            return toHex(md.digest());
        } catch (java.io.IOException e) {
            throw new SignatureException("failed reading stream for hashing", e);
        }
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance(SignatureScheme.DIGEST_ALGORITHM);
        } catch (NoSuchAlgorithmException e) {
            throw new SignatureException("SHA-256 unavailable", e);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }
}
