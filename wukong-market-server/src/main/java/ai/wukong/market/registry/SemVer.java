package ai.wukong.market.registry;

import java.util.Comparator;
import java.util.regex.Pattern;

/**
 * Minimal SemVer ordering used to sort {@code versions[]} and pick {@code latestVersion} (decision F).
 * Pre-release versions (containing '-') sort below their release and are not chosen as latest.
 * Non-SemVer strings fall back to lexicographic comparison so the registry never crashes on odd input.
 */
public final class SemVer {

    private static final Pattern SEMVER = Pattern.compile(
            "^(\\d+)\\.(\\d+)\\.(\\d+)(?:-([0-9A-Za-z.-]+))?(?:\\+[0-9A-Za-z.-]+)?$");

    /** Ascending comparator (oldest first). */
    public static final Comparator<String> ASCENDING = SemVer::compare;

    private SemVer() {
    }

    public static boolean isPrerelease(String v) {
        var m = SEMVER.matcher(v == null ? "" : v.trim());
        return m.matches() && m.group(4) != null;
    }

    public static int compare(String a, String b) {
        var ma = SEMVER.matcher(a == null ? "" : a.trim());
        var mb = SEMVER.matcher(b == null ? "" : b.trim());
        boolean va = ma.matches();
        boolean vb = mb.matches();
        if (!va || !vb) {
            return String.valueOf(a).compareTo(String.valueOf(b));
        }
        for (int i = 1; i <= 3; i++) {
            int cmp = Integer.compare(Integer.parseInt(ma.group(i)), Integer.parseInt(mb.group(i)));
            if (cmp != 0) {
                return cmp;
            }
        }
        // release (no pre-release) outranks a pre-release of the same x.y.z
        String pa = ma.group(4);
        String pb = mb.group(4);
        if (pa == null && pb == null) {
            return 0;
        }
        if (pa == null) {
            return 1;
        }
        if (pb == null) {
            return -1;
        }
        return pa.compareTo(pb);
    }
}
