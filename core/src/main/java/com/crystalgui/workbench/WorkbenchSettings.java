package com.crystalgui.workbench;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.settings.SettingsScope;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.workbench.preview.PreviewLayout;
import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.core.settings.SettingsCategory;
import com.crystalgui.core.settings.SettingsLayer;
import com.crystalgui.core.settings.SettingsRegistry;
import com.crystalgui.fs.CgPath;
import com.crystalgui.style.theme.ThemeRegistry;
import com.crystalgui.style.theme.UiTheme;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.texteditor.TextEditor;

import com.crystalgui.workbench.explorer.WorkspaceTreeSource;
import com.crystalgui.core.signal.Connection;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The workbench's own declarations, and the one place they are applied.
 *
 * <h3>Ids are VS Code's wherever VS Code has one</h3>
 *
 * <p>Not deference — reuse of an argument already had. {@code explorer.confirmDelete} exists because
 * deleting is destructive and people asked for the confirmation back; {@code explorer.autoReveal} exists
 * because revealing the active file is right until the tree yanks itself around while you are reading it.
 * Inventing a new name for the same tradeoff loses the ability to look up what the tradeoff was.</p>
 *
 * <h3>Everything declared here reaches a real call</h3>
 *
 * <p>A setting that changes nothing is worse than a missing one: it appears in the settings window,
 * invites being set, and does nothing — with no way to tell that from a bug. {@link #install} is the whole
 * of the wiring, and it is deliberately in the same file as the declarations so the two cannot drift.</p>
 *
 * <h3>Values are read through the scope chain, not from a store somebody has to hand around</h3>
 *
 * <p>{@code UIElement} is a {@code SettingsScope}, so {@code workbench.resolve(SORT_ORDER)} already walks
 * outward to whichever ancestor holds the value. Nothing here needs a {@code Settings} reference, and a
 * panel that wants to override a setting for itself alone can, by holding its own.</p>
 */
public final class WorkbenchSettings {

    private WorkbenchSettings() {
    }

    // ── Explorer ────────────────────────────────────────────────────────────────────────────────

    /**
     * <b>Off by default</b>, which is IntelliJ's posture rather than VS Code's.
     *
     * <p>VS Code ships {@code explorer.autoReveal} on and IntelliJ ships "Always Select Opened File" off,
     * so the default is a choice rather than a copy. Off, because on it <b>couples the tree to the tab
     * strip</b>: every switch between editors moves the tree's selection and scrolls it, so a tree you
     * were reading loses your place for a reason you did not ask for.</p>
     *
     * <p>It also had a second-order cost that reads as a different bug entirely. Revealing refreshes the
     * tree, and a {@code ListView} refresh reattaches focus to its focused row — so closing a tab, which
     * detaches the focused editor and leaves the focus owner null, ended with the PROJECT TREE focused. It
     * was reported as "Ctrl+W focuses the explorer", and nothing about closing a tab is what did it.</p>
     */
    public static final Setting<Boolean> AUTO_REVEAL =
            Setting.bool("explorer.autoReveal", "Reveal the active file", false)
                    .description("Select the file being edited in the tree as you move between tabs.");

    public static final Setting<Boolean> CONFIRM_DELETE =
            Setting.bool("explorer.confirmDelete", "Confirm before deleting", true)
                    .description("Ask before deleting a file. There is no version control underneath, so "
                            + "a delete is final.");

    public static final Setting<Boolean> COMPACT_FOLDERS =
            Setting.bool("explorer.compactFolders", "Compact middle packages", false)
                    .description("Show folders that hold only one folder as one row, such as com.example.mod.");

    /**
     * Spelled with the enum's own constant names, so the two cannot disagree.
     *
     * <p>{@code Setting.select} takes strings rather than a Java enum on purpose — an option list that
     * has to be a compile-time enum cannot come from a registry — so the bridge back is
     * {@link #sortOrder()}, which is the only place the name is turned into the constant.</p>
     */
    /** Which window a project opens in. @see ProjectWindows.OpenIn */
    public static final Setting<String> OPEN_PROJECTS_IN =
            Setting.select("projects.openIn", "Open a project in",
                            List.of("ASK", "THIS_WINDOW", "NEW_WINDOW"), "ASK")
                    .description("Ask, or always use this window or a new one, when a project is opened from a window "
                            + "that shows another.");

    public static final Setting<Boolean> REOPEN_PROJECTS =
            Setting.bool("projects.reopen", "Reopen projects on startup", true)
                    .description("Open the projects that were open when the editor was last closed.");

    public static final Setting<String> SORT_ORDER =
            Setting.select("explorer.sortOrder", "Sort order", names(), "DEFAULT")
                    .description("How entries are ordered inside a folder.");

    private static List<String> names() {
        List<String> options = new java.util.ArrayList<>();
        for (WorkspaceTreeSource.SortOrder order : WorkspaceTreeSource.SortOrder.values()) {
            options.add(order.name());
        }
        return options;
    }

    // ── Editor ──────────────────────────────────────────────────────────────────────────────────

    public static final Setting<Boolean> FOLDING =
            Setting.bool("editor.folding", "Code folding", true)
                    .description("Show fold arrows in the gutter and allow regions to be collapsed.");

    public static final Setting<Boolean> SCROLL_BEYOND_LAST_LINE =
            Setting.bool("editor.scrollBeyondLastLine", "Scroll beyond the last line", true)
                    .description("Allow scrolling past the end of the file, so the last line need not sit "
                            + "pinned to the bottom of the viewport.");

    public static final Setting<Integer> TAB_SIZE =
            Setting.integer("editor.tabSize", "Tab size", 4)
                    .description("How many columns a tab character occupies.");

    public static final Setting<Double> CARET_BLINK =
            Setting.number("editor.caretBlinkSeconds", "Caret blink interval", 0.5)
                    .description("Seconds between caret blinks. Zero holds the caret steady.");

    // ── Editor tabs ─────────────────────────────────────────────────────────────────────────────

    /** Editor ▸ Editor Tabs in the settings window. */
    public static final String EDITOR_TABS_PAGE = "editor.tabs";

    public static final String TABS_SCROLL = "Scroll the tabs panel";
    public static final String TABS_SQUEEZE = "Squeeze tabs";
    public static final String TABS_WRAP = "Multiple rows";

    /**
     * IntelliJ's "Show tabs in", and its words: one row that scrolls, one row whose tabs squeeze, or as many rows as it
     * takes. Stored as the shown option; {@link #tabOverflow} is the bridge to the constant.
     */
    public static final Setting<String> TAB_OVERFLOW =
            Setting.select(EDITOR_TABS_PAGE + ".overflow", "When tabs don't fit",
                            List.of(TABS_SCROLL, TABS_SQUEEZE, TABS_WRAP), TABS_SCROLL)
                    .description("Scroll the row of tabs, squeeze every tab narrower, or wrap them onto more rows.");

    /** What a file with a preview opens as. The buttons on its tab change it for the next one, as IntelliJ's do. */
    public static final Setting<String> PREVIEW_LAYOUT =
            Setting.select("editor.previewLayout", "Open files with a preview as",
                            List.of(PreviewLayout.TEXT.label(), PreviewLayout.BOTH.label(), PreviewLayout.PREVIEW.label()),
                            PreviewLayout.BOTH.label())
                    .description("An SVG has one: its drawing, as you write it.");

    public static PreviewLayout previewLayout(Workbench workbench) {
        return PreviewLayout.labelled(workbench.resolve(PREVIEW_LAYOUT));
    }

    public static void keepPreviewLayout(Workbench workbench, PreviewLayout layout) {
        keep(workbench, PREVIEW_LAYOUT, layout.label());
    }

    /** Which way a file and its preview are put. Its toolbar's Split Layout changes it for the next one. */
    public static final Setting<Boolean> PREVIEW_BELOW =
            Setting.bool("editor.previewBelow", "Put the preview under the text", false)
                    .description("Beside it otherwise.");

    public static boolean previewBelow(Workbench workbench) {
        return workbench.resolve(PREVIEW_BELOW);
    }

    public static void keepPreviewBelow(Workbench workbench, boolean below) {
        keep(workbench, PREVIEW_BELOW, below);
    }

    /** How big the text of a Markdown file's preview is. Zooming one changes it for them all, and not the text editor's. */
    public static final Setting<Integer> PREVIEW_FONT_SIZE =
            Setting.integer("editor.previewFontSize", "Font size of a Markdown preview", 20)
                    .description("In pixels. Ctrl and the wheel over a preview change it.");

    public static final Setting<Boolean> PREVIEW_LINK_CARDS =
            Setting.bool("editor.previewLinkCards", "Show links in a Markdown preview as cards", false)
                    .description("A web address on a line of its own gets a card under it, loaded from that site.");

    public static boolean compactFolders(Workbench workbench) {
        return workbench.resolve(COMPACT_FOLDERS);
    }

    public static void keepCompactFolders(Workbench workbench, boolean compact) {
        keep(workbench, COMPACT_FOLDERS, compact);
    }

    private static <T> void keep(Workbench workbench, Setting<T> setting, T value) {
        host(workbench, workbench).set(EDITED_AT, setting, value);
    }

    /** Where a setting is written and heard from: the application's, or {@code scope}'s own with none. */
    public static Settings host(UIElement in, SettingsScope scope) {
        Settings host = DataContext.from(in).get(UiDataKeys.SETTINGS_HOST);
        return host == null ? scope.settings() : host;
    }

    /** The stored choice as the strip's mode. */
    public static TabView.TabOverflow tabOverflow(Workbench workbench) {
        return switch (workbench.resolve(TAB_OVERFLOW)) {
            case TABS_SQUEEZE -> TabView.TabOverflow.SQUEEZE;
            case TABS_WRAP -> TabView.TabOverflow.WRAP;
            default -> TabView.TabOverflow.SCROLL;
        };
    }

    // ── Appearance ──────────────────────────────────────────────────────────────────────────────

    static {
        ThemeRegistry.registerBuiltins();
        ThemeRegistry.registerListed();
    }

    /**
     * The UI theme, which restyles everything but an editor's text. Beside {@link #EDITOR_SCHEME}, as IntelliJ has the
     * two: any theme goes with any scheme. Each is kept as its id and shown by its name, and every registered one is
     * offered. The whole desktop's, so {@link UiThemeManager#followUserSettings} puts it in force, not a workbench.
     */
    public static final Setting<String> UI_THEME = Setting.select(UserSettings.THEME, "Theme",
                    () -> choices(ThemeRegistry.themes()), UiThemeManager.DEFAULT_THEME)
            .description("The UI theme — panels, buttons, trees, every surface but the editor's text.");

    /** The editor colour scheme. @see #UI_THEME */
    public static final Setting<String> EDITOR_SCHEME = Setting.select(UserSettings.SCHEME, "Editor color scheme",
                    () -> choices(ThemeRegistry.schemes()), UiThemeManager.DEFAULT_SCHEME)
            .description("Colors inside the editor: syntax, selection, gutter, guides. "
                    + "Independent of the UI theme.");

    /** The desktop's scale, as the operating system's display setting is written. */
    public static final Setting<String> DESKTOP_SCALE = Setting.select(UserSettings.DESKTOP_SCALE, "Scale",
                    List.of("75%", "100%", "125%", "150%", "175%", "200%", "250%", "300%"), "100%")
            .description("The size of everything on the desktop, on top of the display's own scaling. "
                    + "An application's zoom (Ctrl + and Ctrl −, Ctrl 0 to reset) multiplies it.");

    /** Each by its name, and by its id too where another has the same name. */
    private static List<Setting.Choice> choices(List<UiTheme> registered) {
        Map<String, Integer> named = new HashMap<>();
        for (UiTheme theme : registered) named.merge(theme.displayName(), 1, Integer::sum);
        List<Setting.Choice> choices = new ArrayList<>(registered.size());
        for (UiTheme theme : registered) {
            String name = theme.displayName();
            choices.add(new Setting.Choice(theme.id(), named.get(name) == 1 ? name : name + " (" + theme.id() + ")"));
        }
        return choices;
    }

    // ── Workbench ───────────────────────────────────────────────────────────────────────────────

    public static final Setting<Boolean> RESTORE_SESSION =
            Setting.bool("workbench.restoreSession", "Reopen the last session", true)
                    .description("Restore the pane arrangement and the files that were open when a "
                            + "project is reopened.");

    public static final Setting<Boolean> RESTORE_VIEW_STATE =
            Setting.bool("workbench.restoreViewState", "Restore cursor and folds", true)
                    .description("Put the caret, scroll position and collapsed regions back where they "
                            + "were when a file is reopened.");

    /**
     * Declares the set. Idempotent — {@link SettingsRegistry} replaces a same-id declaration, and these
     * are the same instances every time, so re-registering is a no-op rather than a log line.
     */
    public static void declare() {
        // The NAVIGATION, declared rather than derived from the ids: adding a setting must never grow a
        // node in somebody menu by accident. @see SettingsCategory
        SettingsCategory.page("explorer", "Explorer");
        SettingsCategory.page("editor", "Editor");
        SettingsCategory.page(EDITOR_TABS_PAGE, "Editor Tabs");
        SettingsCategory.page("workbench", "Workbench");
        SettingsCategory.page("appearance", "Appearance & Behavior");

        declareDemo();

        SettingsRegistry registry = SettingsRegistry.get();
        registry.register(AUTO_REVEAL);
        registry.register(CONFIRM_DELETE);
        registry.register(SORT_ORDER);
        registry.register(COMPACT_FOLDERS);
        registry.register(OPEN_PROJECTS_IN);
        registry.register(REOPEN_PROJECTS);
        registry.register(FOLDING);
        registry.register(SCROLL_BEYOND_LAST_LINE);
        registry.register(TAB_SIZE);
        registry.register(CARET_BLINK);
        registry.register(TAB_OVERFLOW);
        registry.register(PREVIEW_LAYOUT);
        registry.register(PREVIEW_BELOW);
        registry.register(PREVIEW_FONT_SIZE);
        registry.register(PREVIEW_LINK_CARDS);
        registry.register(RESTORE_SESSION);
        registry.register(RESTORE_VIEW_STATE);
        registry.register(UI_THEME);
        registry.register(EDITOR_SCHEME);
        registry.register(DESKTOP_SCALE);
    }

    /**
     * SCAFFOLDING — a spread of categories, sub-pages, sections and control kinds, so the window can be
     * exercised at a size it will actually see.
     *
     * <p>Every one of these is real: declared, rendered and written to the {@code USER} layer like any
     * other. None is wired to anything, which is exactly the thing this file otherwise forbids — so this
     * is temporary, and the point of keeping it in one method is that deleting it is one call.</p>
     */
    private static void declareDemo() {
        SettingsCategory.page("editor.general", "General");
        SettingsCategory.page("editor.appearance", "Appearance");
        SettingsCategory.section("editor.appearance.a11y", "Accessibility");
        SettingsCategory.page("editor.codeStyle", "Code Style");
        SettingsCategory.page("editor.codeStyle.java", "Java");
        SettingsCategory.page("editor.codeStyle.glsl", "GLSL");
        SettingsCategory.page("appearance.notifications", "Notifications");
        SettingsCategory.page("build", "Build & Deployment");
        SettingsCategory.page("build.shaders", "Shaders");
        SettingsCategory.page("tools", "Tools");

        SettingsRegistry registry = SettingsRegistry.get();
        for (Setting<?> setting : new Setting<?>[]{
                Setting.bool("editor.general.smartHome", "Smart Home key", true)
                        .description("Home moves to the first non-whitespace character first."),
                Setting.bool("editor.general.stripTrailing", "Strip trailing whitespace", false),
                Setting.integer("editor.general.undoLimit", "Undo history size", 100),
                Setting.select("editor.general.lineEndings", "Line endings",
                        java.util.List.of("LF", "CRLF", "System"), "LF"),
                Setting.bool("editor.appearance.showIndentGuides", "Show indent guides", true),
                Setting.bool("editor.appearance.showWhitespace", "Show whitespace", false),
                Setting.number("editor.appearance.lineHeight", "Line height", 1.2),
                Setting.integer("editor.appearance.a11y.zoom", "Zoom", 100)
                        .description("Percentage. Alt+Shift+= and Alt+Shift+- change it."),
                Setting.bool("editor.appearance.a11y.highContrastCaret", "High contrast caret", false),
                Setting.integer("editor.codeStyle.java.indent", "Indent", 4),
                Setting.integer("editor.codeStyle.java.continuationIndent", "Continuation indent", 8),
                Setting.bool("editor.codeStyle.java.braceOnNewLine", "Brace on new line", false),
                Setting.integer("editor.codeStyle.glsl.indent", "Indent", 4),
                Setting.select("editor.codeStyle.glsl.precision", "Default precision",
                        java.util.List.of("lowp", "mediump", "highp"), "highp"),
                Setting.bool("appearance.notifications.onBuildFinished", "Build finished", true),
                Setting.bool("appearance.notifications.onError", "Error", true),
                Setting.integer("appearance.notifications.dismissAfter", "Dismiss after (seconds)", 8),
                Setting.bool("build.shaders.compileOnSave", "Compile on save", true),
                Setting.bool("build.shaders.warningsAsErrors", "Warnings as errors", false),
                Setting.select("build.shaders.target", "Target profile",
                        java.util.List.of("GL 3.3", "GL 4.3", "GL 4.6"), "GL 3.3"),
                Setting.string("build.outputDirectory", "Output directory", "build/shaders"),
                Setting.bool("tools.autoSave", "Auto-save", true),
                Setting.integer("tools.autoSaveDelay", "Auto-save delay (seconds)", 15),
                Setting.bool("workbench.confirmExit", "Confirm before closing", false)}) {
            registry.register(setting);
        }
    }

    /** The declared sort order as the constant it names, falling back when a record names a dead one. */
    public static WorkspaceTreeSource.SortOrder sortOrder(Workbench workbench) {
        try {
            return WorkspaceTreeSource.SortOrder.valueOf(workbench.resolve(SORT_ORDER));
        } catch (IllegalArgumentException removedConstant) {
            return WorkspaceTreeSource.SortOrder.DEFAULT;
        }
    }

    /**
     * Applies every declaration to {@code workbench}, now and whenever one changes.
     *
     * <p>Listens on the scope that <em>holds</em> the values rather than on the workbench's own store:
     * settings resolve outward, so a change made at the window (which is where the settings window
     * writes) would never be heard by a listener attached to the workbench itself.</p>
     */
    public static void install(Workbench workbench, Settings settings) {
        declare();
        apply(workbench);
        settings.onChanged.connect(change -> apply(workbench));
        // A desktop-wide setting changed in another application reaches this workbench the same way. Weakly held:
        // the broadcast outlives every workbench.
        WeakReference<Workbench> weak = new WeakReference<>(workbench);
        Connection[] held = new Connection[1];
        held[0] = UserSettings.PUBLISHED.changes().subscribe(() -> {
            Workbench live = weak.get();
            if (live == null) held[0].disconnect();
            else apply(live);
        });
    }

    /** Pushes the values in force into the widgets that read them. Safe to call as often as you like. */
    public static void apply(Workbench workbench) {
        // The whole desktop's. Here for a host with no desktop to follow them; a no-op where one does.
        UiThemeManager themes = UiThemeManager.getInstance();
        UIDocument window = workbench.document();
        if (window != null) themes.installInto(window.styles());
        themes.followUserSettings();

        // AUTO-REVEAL IS NOT PUSHED ANY MORE. It was written onto the engine through a setter, so the
        // engine held a field for a panel it may not have; the explorer resolves the setting at the
        // moment it reveals, where it cannot go stale. @see ProjectExtension
        // THE ORDER IS THE MODEL'S and setting it invalidates, which ANNOUNCES -- so the panel
        // showing the listing redraws itself and this no longer names a widget.
        workbench.projectListing().setSortOrder(sortOrder(workbench));
        workbench.projectListing().setCompactFolders(workbench.resolve(COMPACT_FOLDERS));
        workbench.dock().setTabOverflow(tabOverflow(workbench));

        for (CgPath path : workbench.openPaths()) {
            TextEditor editor = workbench.editorFor(path);
            if (editor != null) applyTo(workbench, editor);
        }
    }

    /** The editor half, also called for a document that opens after the settings were installed. */
    public static void applyTo(Workbench workbench, TextEditor editor) {
        editor.setFoldingEnabled(workbench.resolve(FOLDING));
        editor.setScrollBeyondLastLine(workbench.resolve(SCROLL_BEYOND_LAST_LINE));
        editor.setTabSize(workbench.resolve(TAB_SIZE));
        editor.setCaretBlinkSeconds(workbench.resolve(CARET_BLINK).floatValue());
    }

    /** Where the settings window writes. Not the document layer, which is undoable and per-graph. */
    public static final SettingsLayer EDITED_AT = SettingsLayer.USER;
}
