// Ak7 - Sa7 File&Code © 2026
package org.levimc.launcher.util;

/** Releases of this fork are tagged ak7-&lt;CI run number&gt;; a higher number is a newer build. */
public final class ReleaseTag {
    private static final String PREFIX = "ak7-";

    private ReleaseTag() {
    }

    public static int build(String tag) {
        if (tag == null || !tag.startsWith(PREFIX)) return -1;
        try {
            return Integer.parseInt(tag.substring(PREFIX.length()));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean isNewer(String tag, int installedBuild) {
        return installedBuild > 0 && build(tag) > installedBuild;
    }
}
