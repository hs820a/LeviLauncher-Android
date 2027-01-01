package org.levimc.launcher.ui.packages;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.divider.MaterialDividerItemDecoration;

import org.levimc.launcher.R;
import org.levimc.launcher.ui.widget.LauncherPopup;
import org.levimc.launcher.ui.widget.UiKit;
import org.levimc.launcher.ui.dialogs.SimpleTextWatcher;
import org.levimc.launcher.core.mods.Mod;
import org.levimc.launcher.core.mods.ModManager;
import org.levimc.launcher.core.packages.Catalog;
import org.levimc.launcher.core.packages.LegacyVariants;
import org.levimc.launcher.core.packages.CatalogModels;
import org.levimc.launcher.core.packages.InstallPlanner;
import org.levimc.launcher.core.packages.InstalledPackages;
import org.levimc.launcher.core.packages.LeviLamina;
import org.levimc.launcher.core.packages.PackageService;
import org.levimc.launcher.core.packages.engine.Cancel;
import org.levimc.launcher.core.packages.engine.PackageEngine;
import org.levimc.launcher.core.versions.GameVersion;
import org.levimc.launcher.ui.animation.DynamicAnim;
import org.levimc.launcher.ui.dialogs.CustomAlertDialog;
import org.levimc.launcher.ui.views.ContentActionPopup;
import org.levimc.launcher.util.UIHelper;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Installed-package data used by the Mods screens. */
public final class InstalledMods {
    private InstalledMods() {
    }

    public final static class Model {
        private Model() {
        }

        public enum Filter {
            ALL, EXPLICIT, DEPENDENCY
        }

        public enum UpdateState {
            AVAILABLE,
            LATEST,
            /** A newer version exists, but none the instance's LeviLamina accepts; targetVersion is the newest. */
            INCOMPATIBLE,
            NO_SOURCE
        }

        public static final class ModEntry {
            public final String folder;
            public final String name;
            public final boolean enabled;

            public ModEntry(String folder, String name, boolean enabled) {
                this.folder = folder == null ? "" : folder;
                this.name = name == null ? "" : name;
                this.enabled = enabled;
            }

            public static ModEntry of(Mod mod) {
                return new ModEntry(mod.getId(), mod.getDisplayName(), mod.isEnabled());
            }

            public static List<ModEntry> of(@Nullable List<Mod> mods) {
                List<ModEntry> out = new ArrayList<>();
                if (mods != null) {
                    for (Mod m : mods) {
                        out.add(of(m));
                    }
                }
                return out;
            }
        }

        public static final class Row {
            public final InstalledPackages.Pkg pkg;
            public final String name;
            @Nullable
            public final String identifier;
            @Nullable
            public final CatalogModels.Pkg catalog;
            public final boolean leviLamina;
            public final List<String> folders;
            public final List<String> loadableFolders;
            public final boolean allEnabled;
            public final boolean anyEnabled;
            public final UpdateState update;
            public final String targetVersion;
            public final List<String> requiredBy;
            public final List<String> explicitRequiredBy;

            Row(InstalledPackages.Pkg pkg, String name, @Nullable String identifier, @Nullable CatalogModels.Pkg catalog,
                boolean leviLamina, List<String> loadableFolders, boolean allEnabled, boolean anyEnabled,
                UpdateState update, String targetVersion, List<String> requiredBy, List<String> explicitRequiredBy) {
                this.pkg = pkg;
                this.name = name;
                this.identifier = identifier;
                this.catalog = catalog;
                this.leviLamina = leviLamina;
                this.folders = pkg.folders;
                this.loadableFolders = Collections.unmodifiableList(loadableFolders);
                this.allEnabled = allEnabled;
                this.anyEnabled = anyEnabled;
                this.update = update;
                this.targetVersion = targetVersion;
                this.requiredBy = Collections.unmodifiableList(requiredBy);
                this.explicitRequiredBy = Collections.unmodifiableList(explicitRequiredBy);
            }

            @Nullable
            public CatalogModels.Availability targetAvailability(String rid) {
                if (catalog == null || targetVersion.isEmpty()) {
                    return null;
                }
                CatalogModels.Variant v = updateVariant(catalog, pkg.variant);
                CatalogModels.PackageFile file = v == null ? null : v.findFile(targetVersion);
                return file == null ? null : file.availability(rid);
            }

            public String key() {
                return PackageService.key(pkg.identity);
            }

            public boolean explicit() {
                return pkg.explicit;
            }

            public boolean notLoadable() {
                return loadableFolders.isEmpty();
            }

            public boolean canUpdate() {
                return update == UpdateState.AVAILABLE;
            }

            public boolean hasPackagePage() {
                return identifier != null;
            }

            public List<String> previewFolders() {
                return folders.size() <= PREVIEW_FOLDERS ? folders : folders.subList(0, PREVIEW_FOLDERS);
            }

            public int extraFolders() {
                return Math.max(0, folders.size() - PREVIEW_FOLDERS);
            }

            public boolean ownsFolder(String folder) {
                if (folder == null) {
                    return false;
                }
                for (String f : folders) {
                    if (f.equalsIgnoreCase(folder.trim())) {
                        return true;
                    }
                }
                return false;
            }

            @Override
            public String toString() {
                return "Row{" + pkg.identity + "@" + pkg.version + " " + name + " " + update + " " + targetVersion + "}";
            }
        }

        static final int PREVIEW_FOLDERS = 3;

        public static List<Row> build(InstalledPackages ws, @Nullable Catalog.Index index, @Nullable List<ModEntry> mods,
                                      String rid) {
            return build(ws, index, mods, rid, null, "");
        }

        /**
         * db and gameVersion: what tells, when LeviLamina is not installed, which LeviLamina an update may need
         * (none: any); with LeviLamina installed, an update is a version that LeviLamina accepts.
         */
        public static List<Row> build(InstalledPackages ws, @Nullable Catalog.Index index, @Nullable List<ModEntry> mods,
                                      String rid, @Nullable LeviLamina.Db db, String gameVersion) {
            String installedLoader = "";
            for (InstalledPackages.Pkg p : ws.packages()) {
                if (PackageService.isLeviLamina(p.id)) {
                    installedLoader = p.version;
                }
            }
            String loader = installedLoader;
            Predicate<CatalogModels.PackageFile> fitsLoader = f -> InstallPlanner.fitsLoader(f, loader, db, gameVersion);
            Map<String, ModEntry> modsByFolder = new HashMap<>();
            if (mods != null) {
                for (ModEntry m : mods) {
                    modsByFolder.put(folderKey(m.folder), m);
                }
            }
            Map<String, String> names = new HashMap<>();
            Map<String, CatalogModels.Pkg> catalog = new HashMap<>();
            for (InstalledPackages.Pkg p : ws.packages()) {
                CatalogModels.Pkg c = index == null ? null : findCatalog(index, p);
                if (c != null) {
                    catalog.put(p.identity, c);
                }
                names.put(p.identity, displayName(p, c, modsByFolder));
            }
            List<Row> rows = new ArrayList<>();
            for (InstalledPackages.Pkg p : ws.packages()) {
                CatalogModels.Pkg c = catalog.get(p.identity);
                boolean ll = PackageService.isLeviLamina(p.id);
                List<String> loadable = new ArrayList<>();
                boolean all = true;
                boolean any = false;
                for (String f : p.folders) {
                    ModEntry m = modsByFolder.get(folderKey(f));
                    if (m == null) {
                        continue;
                    }
                    loadable.add(f);
                    if (m.enabled) {
                        any = true;
                    } else {
                        all = false;
                    }
                }
                all = all && !loadable.isEmpty();
                String target = "";
                UpdateState update = UpdateState.NO_SOURCE;
                String identifier = PackageService.frontendIdentifier(p.id, p.variant);
                if (!ll && c != null && identifier != null) {
                    target = targetVersion(c, p.variant, rid, f -> true);
                    String fitting = targetVersion(c, p.variant, rid, fitsLoader);
                    if (!fitting.isEmpty() && CatalogModels.Versions.canUpdate(p.version, fitting)) {
                        target = fitting;
                        update = UpdateState.AVAILABLE;
                    } else if (!target.isEmpty()) {
                        update = CatalogModels.Versions.canUpdate(p.version, target) ? UpdateState.INCOMPATIBLE
                                : UpdateState.LATEST;
                    }
                }
                List<String> requiredBy = new ArrayList<>();
                for (InstalledPackages.Pkg d : ws.dependentsOf(p)) {
                    requiredBy.add(names.get(d.identity));
                }
                List<String> explicitRequiredBy = new ArrayList<>();
                for (InstalledPackages.Pkg d : ws.explicitDependentsOf(p)) {
                    explicitRequiredBy.add(names.get(d.identity));
                }
                rows.add(new Row(p, names.get(p.identity), identifier, c, ll, loadable, all, any, update,
                        update == UpdateState.NO_SOURCE ? "" : target, requiredBy, explicitRequiredBy));
            }
            rows.sort((a, b) -> {
                int r = a.name.compareToIgnoreCase(b.name);
                return r != 0 ? r : a.pkg.identity.compareToIgnoreCase(b.pkg.identity);
            });
            return rows;
        }

        @Nullable
        static CatalogModels.Pkg findCatalog(Catalog.Index index, InstalledPackages.Pkg p) {
            if (PackageService.frontendIdentifier(p.id, "") == null) {
                return null;
            }
            return index.find(p.id);
        }

        static String targetVersion(CatalogModels.Pkg c, String variant, String rid,
                                    Predicate<CatalogModels.PackageFile> fits) {
            CatalogModels.Variant v = updateVariant(c, variant);
            List<String> versions = v != null ? v.versions : c.versions;
            List<String> candidates = new ArrayList<>();
            for (String version : versions) {
                CatalogModels.PackageFile file = v != null ? v.findFile(version) : null;
                if (file == null || (file.availability(rid) != CatalogModels.Availability.UNAVAILABLE && fits.test(file))) {
                    candidates.add(version);
                }
            }
            return CatalogModels.Versions.pickTargetVersion(candidates);
        }

        @Nullable
        static CatalogModels.Variant updateVariant(CatalogModels.Pkg c, String variant) {
            // An installed legacy client variant ("client_lua") is the catalogue's variant it is folded into.
            String folded = LegacyVariants.foldName(variant);
            CatalogModels.Variant v = c.findVariant(folded);
            if (v == null && folded.isEmpty()) {
                v = c.defaultVariant();
            }
            return v;
        }

        @Nullable
        public static CatalogModels.Availability catalogAvailability(@Nullable Catalog.Index index, String identifier, String version,
                                                       String rid) {
            if (index == null) {
                return null;
            }
            PackageService.Request req = PackageService.Request.parse(identifier);
            if (req == null) {
                return null;
            }
            CatalogModels.Pkg c = index.find(req.packageId);
            if (c == null) {
                return null;
            }
            CatalogModels.Variant v;
            if (req.variant.isEmpty() && req.requestRef.equals(req.packageId)) {
                // "owner/repo#": the bare variant.
                v = c.findVariant("");
            } else if (req.variant.isEmpty()) {
                // The client variant, else the one the launcher falls back to.
                v = c.findVariant(PackageService.CLIENT_VARIANT);
                if (v == null) {
                    v = c.defaultVariant();
                }
            } else {
                v = c.findVariant(LegacyVariants.foldName(req.variant));
            }
            CatalogModels.PackageFile file = v == null ? null : v.findFile(version);
            return file == null ? null : file.availability(rid);
        }

        private static String displayName(InstalledPackages.Pkg p, @Nullable CatalogModels.Pkg c,
                                          Map<String, ModEntry> mods) {
            if (c != null && c.name != null && !c.name.trim().isEmpty()) {
                return c.name.trim();
            }
            ModEntry only = null;
            int count = 0;
            for (String f : p.folders) {
                ModEntry m = mods.get(folderKey(f));
                if (m != null) {
                    only = m;
                    count++;
                }
            }
            if (count == 1 && !only.name.trim().isEmpty()) {
                return only.name.trim();
            }
            return LegacyVariants.displayIdentity(p.identity);
        }

        public static List<Row> filter(List<Row> rows, Filter filter, boolean onlyEnabled, String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            List<Row> out = new ArrayList<>();
            for (Row r : rows) {
                if (filter == Filter.EXPLICIT && !r.explicit() || filter == Filter.DEPENDENCY && r.explicit()) {
                    continue;
                }
                if (onlyEnabled && !r.anyEnabled) {
                    continue;
                }
                if (!q.isEmpty() && !matches(r, q)) {
                    continue;
                }
                out.add(r);
            }
            return out;
        }

        private static boolean matches(Row r, String q) {
            if (r.name.toLowerCase(Locale.ROOT).contains(q) || r.pkg.identity.toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
            for (String f : r.folders) {
                if (f.toLowerCase(Locale.ROOT).contains(q)) {
                    return true;
                }
            }
            return false;
        }

        @Nullable
        public static Row ownerOf(List<Row> rows, String folder) {
            for (Row r : rows) {
                if (r.ownsFolder(folder)) {
                    return r;
                }
            }
            return null;
        }

        public static Map<String, Row> byFolder(List<Row> rows) {
            Map<String, Row> out = new HashMap<>();
            for (Row r : rows) {
                for (String f : r.folders) {
                    out.putIfAbsent(folderKey(f), r);
                }
            }
            return out;
        }

        public static String folderKey(String folder) {
            return folder == null ? "" : folder.trim().toLowerCase(Locale.ROOT);
        }
    }

    public final static class Loader {
        private Loader() {
        }

        public enum CatalogState {
            READY,
            LOADING,
            UNAVAILABLE
        }

        public static final class Snapshot {
            public final InstalledPackages workspace;
            public final List<InstalledMods.Model.Row> rows;
            public final CatalogState catalog;

            Snapshot(InstalledPackages workspace, List<InstalledMods.Model.Row> rows, CatalogState catalog) {
                this.workspace = workspace;
                this.rows = Collections.unmodifiableList(rows);
                this.catalog = catalog;
            }
        }

        static InstalledPackages workspace(GameVersion v) throws PackageService.Failure {
            return InstalledPackages.of(v);
        }

        /** The rows, with the LeviLamina database in memory for an instance without LeviLamina. */
        static List<InstalledMods.Model.Row> rows(GameVersion v, InstalledPackages ws, @Nullable Catalog.Index index,
                                                      @Nullable List<InstalledMods.Model.ModEntry> mods) {
            LeviLamina.DbClient.Result db = LeviLamina.DbClient.get().cached();
            return InstalledMods.Model.build(ws, index, mods, PackageService.rid(), db == null ? null : db.db,
                    Instances.gameVersion(v));
        }

        static Snapshot local(GameVersion v, InstalledPackages ws, List<InstalledMods.Model.ModEntry> mods) {
            Catalog.Result cached = Catalog.get().cached();
            Catalog.Index index = cached == null ? null : cached.index;
            CatalogState state = cached == null ? CatalogState.LOADING : cached.stale ? CatalogState.UNAVAILABLE : CatalogState.READY;
            return new Snapshot(ws, rows(v, ws, index, mods), state);
        }

        static Snapshot online(Cancel ctx, GameVersion v, InstalledPackages ws, List<InstalledMods.Model.ModEntry> mods,
                               boolean refresh) throws PackageService.Failure {
            Catalog.Index index = null;
            CatalogState state;
            try {
                Catalog.Result r = Catalog.get().load(ctx, refresh);
                index = r.index;
                state = r.stale ? CatalogState.UNAVAILABLE : CatalogState.READY;
            } catch (PackageService.Failure | RuntimeException e) {
                if (ctx.isCancelled()) throw PackageService.cancelled();
                PackageService.warn("installed packages: catalogue unavailable: "
                        + (e instanceof PackageService.Failure ? PackageService.message(e) : String.valueOf(e)));
                Catalog.Result cached = Catalog.get().cached();
                index = cached == null ? null : cached.index;
                state = CatalogState.UNAVAILABLE;
            }
            return new Snapshot(ws, rows(v, ws, index, mods), state);
        }

        public static void loadForMods(Cancel ctx, @Nullable GameVersion v, @Nullable List<Mod> mods,
                                       Consumer<List<InstalledMods.Model.Row>> onRows) {
            Handler main = new Handler(Looper.getMainLooper());
            if (v == null) {
                main.post(() -> {
                    if (!ctx.isCancelled()) {
                        onRows.accept(Collections.emptyList());
                    }
                });
                return;
            }
            List<InstalledMods.Model.ModEntry> entries = InstalledMods.Model.ModEntry.of(mods);
            PackageService.EXECUTOR.execute(() -> {
                List<InstalledMods.Model.Row> rows = Collections.emptyList();
                try {
                    InstalledPackages ws = workspace(v);
                    if (!ws.isEmpty()) {
                        // Badges and update chips only: the catalogue in memory or on disk, never the network.
                        rows = rows(v, ws, Catalog.get().offlineIndex(), entries);
                    }
                } catch (PackageService.Failure | RuntimeException e) {
                    if (ctx.isCancelled()) return;
                    PackageService.warn("cannot read the packages of " + v.directoryName + ": " + e.getMessage());
                }
                List<InstalledMods.Model.Row> out = rows;
                main.post(() -> {
                    if (!ctx.isCancelled()) {
                        onRows.accept(out);
                    }
                });
            });
        }
    }
}
