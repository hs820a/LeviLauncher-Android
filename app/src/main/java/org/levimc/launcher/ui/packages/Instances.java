package org.levimc.launcher.ui.packages;

import android.content.Context;
import android.text.TextUtils;
import org.levimc.launcher.core.packages.PackageService;
import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.core.versions.VersionManager;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Helpers for naming and comparing game instances. */
public final class Instances {
    private Instances() {
    }

    public static List<GameVersion> all(Context context) {
        VersionManager vm = VersionManager.get(context);
        List<GameVersion> out = new ArrayList<>();
        if (vm.getInstalledVersions() != null) {
            out.addAll(vm.getInstalledVersions());
        }
        if (vm.getCustomVersions() != null) {
            out.addAll(vm.getCustomVersions());
        }
        return out;
    }

    public static GameVersion selected(Context context) {
        return VersionManager.get(context).getSelectedVersion();
    }

    public static boolean same(GameVersion a, GameVersion b) {
        if (a == null || b == null) {
            return a == b;
        }
        if (a.versionDir != null && b.versionDir != null) {
            return a.versionDir.getAbsolutePath().equals(b.versionDir.getAbsolutePath());
        }
        return a.isInstalled == b.isInstalled && Objects.equals(a.directoryName, b.directoryName);
    }

    public static int indexOf(List<GameVersion> list, GameVersion v) {
        for (int i = 0; i < list.size(); i++) {
            if (same(list.get(i), v)) {
                return i;
            }
        }
        return -1;
    }

    public static String displayName(GameVersion version) {
        if (version == null) {
            return "";
        }
        String name = version.displayName == null ? "" : version.displayName.trim();
        String code = version.versionCode;
        if (!TextUtils.isEmpty(name) && !TextUtils.isEmpty(code)) {
            String suffix = " (" + code + ")";
            if (name.endsWith(suffix)) {
                name = name.substring(0, name.length() - suffix.length()).trim();
            }
        }
        if (!TextUtils.isEmpty(name)) {
            return name;
        }
        if (!TextUtils.isEmpty(version.directoryName)) {
            return version.directoryName;
        }
        return code == null ? "" : code;
    }

    public static String gameVersion(GameVersion version) {
        return version == null || version.versionCode == null ? "" : version.versionCode.trim();
    }

    public static String targetName(Context context, GameVersion version) {
        if (version == null) {
            return "";
        }
        File dir = PackageService.get().workspaceDir(version);
        return dir.getName();
    }
}
