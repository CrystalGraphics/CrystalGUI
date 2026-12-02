package com.crystalgui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.provider.Providers;
import com.crystalgui.text.syntax.LanguageKinds;
import com.crystalgui.ui.dom.NodeKinds;
import com.crystalgui.widget.surface.extension.SurfaceExtension;
import com.crystalgui.workbench.extension.WorkbenchExtension;

/**
 * Every {@link CrystalGuiPlugin} on the classpath, run once, and what they listed: the one place CrystalGUI discovers
 * what jars add. Each registry reads its own slice.
 *
 * <pre>{@code
 * CrystalGuiPlugins.load();                                   // common pre-init; any registry also calls it
 * for (ApplicationKind kind : CrystalGuiPlugins.applications()) registry.install(kind);
 * for (Supplier<? extends NodeKinds> group : CrystalGuiPlugins.elements()) group.get().register();
 * for (String theme : CrystalGuiPlugins.themes()) ThemeRegistry.registerTheme(theme);
 * }</pre>
 *
 * <ul>
 *   <li>Loaded with this class's loader, never the context one: on 1.7.10 LaunchWrapper's finds nothing, or a second
 *       copy of everything.</li>
 *   <li>Any thread; {@link #load} is idempotent and the lists are fixed once it returns.</li>
 * </ul>
 */
public final class CrystalGuiPlugins {

    // Threads: guarded by the class's monitor, written once by load.
    private static final List<ApplicationKind> APPLICATIONS = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<Supplier<? extends NodeKinds>> ELEMENTS = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<Supplier<? extends LanguageKinds>> LANGUAGES = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<String> THEMES = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<String> SCHEMES = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<Supplier<? extends SurfaceExtension>> SURFACE_EXTENSIONS = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<Supplier<? extends WorkbenchExtension>> WORKBENCH_EXTENSIONS = new ArrayList<>();
    // Threads: guarded by the class's monitor, written once by load.
    private static final List<String> PLUGINS = new ArrayList<>();

    @Nullable
    private static ApplicationKind primary;
    private static boolean loaded;

    private CrystalGuiPlugins() {
    }

    /** Runs every plug-in once. Common pre-init calls it; so does any registry read before. */
    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        Providers.forEach(CrystalGuiPlugin.class, CrystalGuiPlugins.class.getClassLoader(), plugin -> {
            Listed listed = new Listed();
            try {
                plugin.register(listed);
            } catch (RuntimeException | LinkageError failed) {
                CrystalGuiCore.LOGGER.error("[cgui] the plug-in {} failed to list what it adds; it is absent: {}",
                        plugin.getClass().getName(), failed.getMessage(), failed);
                return;
            }
            // KEPT ONLY WHOLE: a plug-in that threw half way adds nothing.
            APPLICATIONS.addAll(listed.applications);
            ELEMENTS.addAll(listed.elements);
            LANGUAGES.addAll(listed.languages);
            THEMES.addAll(listed.themes);
            SCHEMES.addAll(listed.schemes);
            SURFACE_EXTENSIONS.addAll(listed.surfaceExtensions);
            WORKBENCH_EXTENSIONS.addAll(listed.workbenchExtensions);
            if (listed.primary != null) {
                if (primary == null) primary = listed.primary;
                else CrystalGuiCore.LOGGER.warn("[cgui] '{}' asked to be the primary application, which '{}' already is",
                        listed.primary.id(), primary.id());
            }
            PLUGINS.add(plugin.getClass().getName());
        }, broken -> CrystalGuiCore.LOGGER.error("[cgui] a CrystalGuiPlugin could not be loaded; what it adds is absent",
                broken));
    }

    /**
     * Lists {@code kind} as a plug-in's application, for one a run adds itself (a test's example): before any runtime has
     * read the list, so every runtime installs it.
     */
    public static synchronized void add(ApplicationKind kind) {
        load();
        APPLICATIONS.add(kind);
    }

    /**
     * Runs every listed application's server half ({@link ApplicationKind#serve}), once each. Common init calls it; a host
     * that stands in for common init calls it too.
     */
    public static void serveApplications() {
        for (ApplicationKind kind : applications()) kind.serve();
    }

    /** Every application listed, in listing order. */
    public static synchronized List<ApplicationKind> applications() {
        load();
        return List.copyOf(APPLICATIONS);
    }

    /** The primary application, or null when no plug-in named one. */
    @Nullable
    public static synchronized ApplicationKind primary() {
        load();
        return primary;
    }

    /** Every element group listed. */
    public static synchronized List<Supplier<? extends NodeKinds>> elements() {
        load();
        return List.copyOf(ELEMENTS);
    }

    /** Every language group listed. */
    public static synchronized List<Supplier<? extends LanguageKinds>> languages() {
        load();
        return List.copyOf(LANGUAGES);
    }

    /** Every theme listed, as the {@code namespace:path} of its file under {@code ui/themes/}, in listing order. */
    public static synchronized List<String> themes() {
        load();
        return List.copyOf(THEMES);
    }

    /** Every editor colour scheme listed, as the {@code namespace:path} of its file under {@code ui/schemes/}. */
    public static synchronized List<String> schemes() {
        load();
        return List.copyOf(SCHEMES);
    }

    /** Every surface extension listed. */
    public static synchronized List<Supplier<? extends SurfaceExtension>> surfaceExtensions() {
        load();
        return List.copyOf(SURFACE_EXTENSIONS);
    }

    /** Every workbench extension listed. */
    public static synchronized List<Supplier<? extends WorkbenchExtension>> workbenchExtensions() {
        load();
        return List.copyOf(WORKBENCH_EXTENSIONS);
    }

    /** The plug-ins that ran, by class name, in discovery order. */
    public static synchronized List<String> plugins() {
        load();
        return List.copyOf(PLUGINS);
    }

    /** One plug-in's list, kept only if its {@code register} returns. */
    private static final class Listed implements CrystalGuiPlugin.Registrar {
        final List<ApplicationKind> applications = new ArrayList<>();
        final List<Supplier<? extends NodeKinds>> elements = new ArrayList<>();
        final List<Supplier<? extends LanguageKinds>> languages = new ArrayList<>();
        final List<String> themes = new ArrayList<>();
        final List<String> schemes = new ArrayList<>();
        final List<Supplier<? extends SurfaceExtension>> surfaceExtensions = new ArrayList<>();
        final List<Supplier<? extends WorkbenchExtension>> workbenchExtensions = new ArrayList<>();
        @Nullable
        ApplicationKind primary;

        @Override
        public CrystalGuiPlugin.Registrar application(ApplicationKind kind) {
            applications.add(kind);
            return this;
        }

        @Override
        public CrystalGuiPlugin.Registrar primaryApplication(ApplicationKind kind) {
            if (primary == null) primary = kind;
            return application(kind);
        }

        @Override
        public CrystalGuiPlugin.Registrar elements(Supplier<? extends NodeKinds> group) {
            elements.add(group);
            return this;
        }

        @Override
        public CrystalGuiPlugin.Registrar theme(String namespacedPath) {
            themes.add(Objects.requireNonNull(namespacedPath, "namespacedPath"));
            return this;
        }

        @Override
        public CrystalGuiPlugin.Registrar scheme(String namespacedPath) {
            schemes.add(Objects.requireNonNull(namespacedPath, "namespacedPath"));
            return this;
        }

        @Override
        public CrystalGuiPlugin.Registrar languages(Supplier<? extends LanguageKinds> group) {
            languages.add(group);
            return this;
        }

        @Override
        public CrystalGuiPlugin.Registrar surfaceExtension(Supplier<? extends SurfaceExtension> extension) {
            surfaceExtensions.add(extension);
            return this;
        }

        @Override
        public CrystalGuiPlugin.Registrar workbenchExtension(Supplier<? extends WorkbenchExtension> extension) {
            workbenchExtensions.add(extension);
            return this;
        }
    }
}
