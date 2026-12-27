package com.crystalgui.workbench.chrome.preferences;

import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.core.settings.SettingsCategory;
import com.crystalgui.core.settings.SettingsLayer;
import com.crystalgui.core.settings.SettingsRegistry;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.desktop.app.FloatSpace;
import com.crystalgui.desktop.app.WindowSpec;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.config.ConfigForm;
import com.crystalgui.widget.config.ConfiguratorPanel;
import com.crystalgui.widget.config.PanelForm;
import com.crystalgui.widget.config.SettingsConfigurator;
import com.crystalgui.core.collection.tree.PathTreeSource;
import com.crystalgui.core.search.SearchMatcher;
import com.crystalgui.core.search.SearchQuery;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * The preferences window — a category tree on the left, that category's settings on the right.
 *
 * <h3>It owns almost nothing</h3>
 *
 * <p>{@link NavigatorView} is the shell, {@link PathTreeSource} builds the tree from setting ids,
 * {@link SettingsConfigurator} turns a declaration into a bound row and {@link ConfiguratorPanel} does the
 * groups. What is left here is the four questions only settings can answer: which ids to show, what a
 * query means, what a page contains, and how a section is titled.</p>
 *
 * <h3>A window the editor owns</h3>
 *
 * <pre>{@code
 * Preferences preferences = new Preferences(settings);
 * preferences.show(floats, "editor.tabs");   // or null for the first page
 * }</pre>
 *
 * <p>It moves on its own, stays above the editor and closes with it. Its place and size are remembered under
 * {@link #WINDOW_KEY}. Escape closes it while focus is inside.</p>
 *
 * <h3>Only what is writable at {@link SettingsLayer#USER}</h3>
 *
 * <p>{@code ShaderGraphSettings} declares its render queue {@code writableAt(DOCUMENT, MEMORY)} precisely
 * so it cannot become a global preference, and a window listing every registered declaration would put it
 * there — the exact failure {@code Setting.writableAt}'s own documentation describes.</p>
 *
 * <p><b>Nothing else enforces this.</b> {@code Settings.setRaw} takes a key rather than a declaration and
 * so cannot check, which means {@code writableAt} is a rule this window keeps and the store does not.</p>
 *
 * <h3>Changes apply immediately</h3>
 *
 * <p>VS Code's model rather than IntelliJ's OK/Apply/Cancel, and the second reason is the real one: a
 * buffered dialog needs a second copy of every value plus a revert path, and settings here are already
 * observable, so a checkbox re-sorts the tree as you watch. No {@code UndoStack} is passed, which is not
 * an omission — {@link SettingsLayer#USER} is not an undoable layer, and Ctrl+Z changing your font size
 * instead of undoing your work is the failure that boundary exists to prevent.</p>
 */
public final class Preferences {

    public static final String TITLE = "Preferences";

    /** The name its place and size are remembered under. */
    public static final String WINDOW_KEY = "crystalgui:preferences";

    /** On its window's frame. */
    public static final String WINDOW_CLASS = "preferences-window";

    /** How big it opens the first time. */
    public static final float WIDTH = 900f, HEIGHT = 680f;

    /** On each page, so the sheet can size it without reaching through the navigator. */
    public static final String PANEL_CLASS = "preferences-panel";

    /** On the page of a category with no settings of its own: a link to each category inside it. */
    public static final String LINKS_CLASS = "preferences-links";

    /** On each of those links. */
    public static final String LINK_CLASS = "preferences-link";

    /** The categories that come first, as in IntelliJ. The others follow in the order they were declared. */
    private static final List<String> FIRST = List.of("appearance", "editor");

    @Nullable
    private AppWindow window;
    private final NavigatorView<String> navigator = new NavigatorView<>();
    private final Settings settings;
    private final List<Setting<?>> shown = new ArrayList<>();
    private final PathTreeSource paths;

    public Preferences(Settings settings) {
        this.settings = settings;
        navigator.onKeyDown.connect(event -> {
            if (window == null || event.getKeyCode() != CgKeyCodes.KEY_ESCAPE) return;
            window.close();
            event.stopPropagation();
        });

        paths = new PathTreeSource(editableIds(), SettingsCategory::isPage, SettingsCategory::titleOf);

        navigator.setSource(paths);
        navigator.setTitleFunction(paths::title);
        navigator.setTrailFunction(this::trailFor);
        navigator.setMatcher(this::matches);
        navigator.setPageFactory(this::buildPage);

        List<String> roots = paths.roots();
        if (!roots.isEmpty()) navigator.navigateTo(roots.get(0));
    }

    /**
     * Shows it on {@code page}, a category id such as {@code "editor.tabs"}, or where it was for null or a page nothing
     * declares. Already open, it comes forward.
     */
    public void show(FloatSpace floats, @Nullable String page) {
        navigator.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        if (page != null && SettingsCategory.isPage(page)) navigator.navigateTo(page);
        if (window != null) {
            window.activate();
        } else {
            window = floats.openOwned(WindowSpec.titled(TITLE).icon(iconOf(floats.main())).key(WINDOW_KEY).toolWindow().unmaximizable()
                    .styled(WINDOW_CLASS).size(WIDTH, HEIGHT).centredOnOwner().content(navigator));
            window.onClosed(() -> window = null);
        }
        navigator.giveFocus();
    }

    /** The editor's own icon, as every window of an application shows it. */
    @Nullable
    private static String iconOf(@Nullable AppWindow over) {
        return over == null || over.frame().application() == null ? null : over.frame().application().icon();
    }

    // ── The four settings-shaped questions ──────────────────────────────────────────────────────

    /** Which ids the tree is built from. @see Preferences the note on {@code writableAt} */
    private static List<String> editableIds() {
        List<String> ids = new ArrayList<>();
        for (Setting<?> setting : SettingsRegistry.get().all()) {
            if (setting.isWritableAt(SettingsLayer.USER)) ids.add(setting.getId());
        }
        ids.sort(Comparator.comparingInt(id -> {
            int at = FIRST.indexOf(id.split("[.]")[0]);
            return at < 0 ? FIRST.size() : at;
        }));
        return ids;
    }

    /** Titles from the root down to {@code path} — what the breadcrumb draws. */
    private List<String> trailFor(String path) {
        List<String> trail = new ArrayList<>();
        StringBuilder walked = new StringBuilder();
        for (String segment : path.split("[.]")) {
            if (walked.length() > 0) walked.append('.');
            walked.append(segment);
            trail.add(paths.title(walked.toString()));
        }
        return trail;
    }

    /**
     * Whether anything at or under {@code path} matches the query.
     *
     * <p>Matching the tree's own titles alone would make the search decorative — typing a setting's name
     * would find nothing, which is the one thing somebody opening a search box is trying to do. So labels
     * and descriptions are searched too, and the node <em>containing</em> a hit is what survives; keeping
     * the path to a deep match reachable is {@code FilteredTreeSource}'s job.</p>
     */
    private boolean matches(String path) {
        // THE NAVIGATOR'S OWN QUERY, options and all. Rebuilding one from `query()` -- which is what this
        // did -- drops Match Case, Words and Regex, so the toggles were live in the bar and inert here.
        SearchQuery query = navigator.parsedQuery();
        if (query == null || query.isEmpty()) return true;
        if (SearchMatcher.match(query, paths.title(path), 0) != null) return true;
        // DIRECTLY UNDER, not `idsUnder`. The comment above already says keeping the path to a deep match
        // reachable is FilteredTreeSource's job -- and it is, via its own descendant walk. Doing it here as
        // well does not merely duplicate the work, it changes the ANSWER: the source has two branches, and
        // a node whose own predicate is true "keeps its whole subtree, unfiltered" (its words). So a
        // recursive matcher told it `Editor` had matched, and `ge` listed Appearance and Code Style beside
        // General because they are Editor's children.
        //
        // Answering only for this node restores the distinction the source is built around: matched
        // yourself, and you bring your subtree; kept only because something beneath you matched, and you
        // bring only the branches that did. VS Code's tree filter draws the same line (Recurse vs Visible).
        for (String id : paths.idsDirectlyUnder(path)) {
            Setting<?> setting = SettingsRegistry.get().get(id);
            if (setting == null) continue;
            if (SearchMatcher.match(query, setting.getLabel(), 0) != null) return true;
            // DESCRIPTIONS ARE NOT SEARCHED. A label is the setting's NAME -- the thing somebody types.
            // A description is prose about it, and a short query hits prose constantly: `ge` matched
            // "arrangement", "Percentage" and "change it", so Appearance, Shaders and Workbench all
            // appeared under a two-letter query with nothing on screen explaining why.
            //
            // The cost of a filtered TREE, and the reason this differs from VS Code: its settings search is
            // a RANKED LIST, so a description-only hit sinks to the bottom where it costs nothing. A tree
            // shows every survivor as an equal, so an unexplainable row is indistinguishable from a bug --
            // and it was reported as one twice. IntelliJ indexes descriptions and tells you it did; until
            // there is somewhere to say so, matching what is written on the row is the honest answer.
        }
        return false;
    }

    /** Every id on this page or on a page beneath it. */
    private List<String> idsUnder(String path) {
        List<String> ids = new ArrayList<>(paths.idsDirectlyUnder(path));
        for (String child : paths.children(path)) ids.addAll(idsUnder(child));
        return ids;
    }

    /**
     * One page: the settings declared directly on this node, under a heading per section.
     *
     * <p>A category with no settings of its own gets a link to each category inside it.</p>
     */
    @Nullable
    private UIElement buildPage(String path) {
        List<String> ids = paths.idsDirectlyUnder(path);
        if (ids.isEmpty()) return buildLinks(path);

        ConfiguratorPanel panel = new ConfiguratorPanel();
        panel.addClass(PANEL_CLASS);
        PanelForm page = panel.form();
        Map<String, ConfigForm> formsBySection = new LinkedHashMap<>();
        for (String id : ids) {
            Setting<?> setting = SettingsRegistry.get().get(id);
            if (setting == null) continue;
            ConfigForm section = formsBySection.computeIfAbsent(paths.sectionOf(id),
                    name -> name.isEmpty() ? page : page.group(sectionTitle(path, name)));
            SettingsConfigurator.addRow(section, settings, SettingsLayer.USER, setting, null);
            shown.add(setting);
        }
        return panel;
    }

    private UIElement buildLinks(String path) {
        UIElement links = new UIElement().addClass(LINKS_CLASS);
        for (String child : paths.children(path)) {
            Button link = new Button(paths.title(child));
            link.addClass(LINK_CLASS);
            link.attachListener(() -> {
                navigator.tree().setExpanded(path, true);
                navigator.navigateTo(child);
            });
            links.append(link);
        }
        return links;
    }

    /** A declared title if the section has one, else the segment made legible. */
    private static String sectionTitle(String path, String section) {
        String declared = SettingsCategory.titleOf(path + "." + section);
        return declared != null ? declared
                : PathTreeSource.prettify(PathTreeSource.lastSegment(section));
    }

    // ── Parts ───────────────────────────────────────────────────────────────────────────────────

    /** Its window while it is open, or null. */
    @Nullable
    public AppWindow window() {
        return window;
    }

    public Settings settings() {
        return settings;
    }

    public NavigatorView<String> navigator() {
        return navigator;
    }

    public PathTreeSource paths() {
        return paths;
    }

    /** The page on screen, or null when the category holds nothing of its own. */
    @Nullable
    public UIElement page() {
        return navigator.pages().built(navigator.pages().current());
    }

    /**
     * Every declaration a page has actually put a row in for.
     *
     * <p>Pages are built lazily, so this grows as categories are visited. Recording a setting the filter
     * merely <em>passed</em> would make it a restatement of the filter rather than evidence of what was
     * built — which is how an entirely empty window once passed its own test.</p>
     */
    public List<Setting<?>> shownSettings() {
        return new ArrayList<>(shown);
    }
}
