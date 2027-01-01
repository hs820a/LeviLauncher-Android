// Ak7 - Sa7 File&Code © 2026
package org.levimc.launcher.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReleaseTagTest {
    @Test
    public void readsTheBuildNumberOfAReleaseTag() {
        assertEquals(12, ReleaseTag.build("ak7-12"));
        assertEquals(-1, ReleaseTag.build("1.7.8"));
        assertEquals(-1, ReleaseTag.build("ak7-x"));
        assertEquals(-1, ReleaseTag.build(null));
    }

    @Test
    public void onlyAHigherBuildIsAnUpdate() {
        assertTrue(ReleaseTag.isNewer("ak7-13", 12));
        assertFalse(ReleaseTag.isNewer("ak7-12", 12));
        assertFalse(ReleaseTag.isNewer("ak7-11", 12));
        assertFalse(ReleaseTag.isNewer("v9.9.9", 12));
        // a build made outside CI has no number and is never offered an update
        assertFalse(ReleaseTag.isNewer("ak7-13", 0));
    }
}
