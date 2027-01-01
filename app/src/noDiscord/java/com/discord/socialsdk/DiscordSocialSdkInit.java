// Ak7 - Sa7 File&Code © 2026
package com.discord.socialsdk;

import android.app.Activity;

/** Compiled only when the Discord SDK is absent; Rich Presence then turns itself off. */
public final class DiscordSocialSdkInit {
    private DiscordSocialSdkInit() {}

    public static void setEngineActivity(Activity activity) {
        throw new UnsatisfiedLinkError("Built without the Discord Social SDK");
    }
}
