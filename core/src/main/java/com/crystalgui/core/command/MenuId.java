package com.crystalgui.core.command;

import javax.annotation.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A place a menu is drawn — VS Code's {@code MenuId}, IntelliJ's action-group id.
 *
 * <h3>Why a menu needs a name</h3>
 *
 * <p>So that a widget can contribute to a menu it does not own. Today the explorer's context menu is a
 * list built by hand in {@code ExplorerCommands}, which means anything wanting an item in it has to
 * reach that method — the same coupling {@code showCompiled} had, one layer up. Naming the menu turns
 * "add an item" into a registration.</p>
 *
 * <h3>Interned, like {@code DataKey}</h3>
 *
 * <p>Same reasoning: a menu named in two places must be one menu, and identity comparison is what makes
 * a placement cheap enough to evaluate while a menu is opening.</p>
 */
public final class MenuId {

    private static final Map<String, MenuId> INTERNED = new ConcurrentHashMap<>();

    /** The command palette. Everything is here unless it opts out. */
    public static final MenuId PALETTE = of("palette");

    /** Right-click inside the file tree. */
    public static final MenuId EXPLORER_CONTEXT = of("explorer/context");

    /**
     * The explorer's {@code New ▸} submenu, nested in {@link #EXPLORER_CONTEXT}.
     *
     * <p>Its own id rather than an entry the explorer draws, so anything can contribute a "New" kind —
     * which is the whole point of naming a menu. Nested here, at declaration, because a submenu's
     * position belongs to its parent.</p>
     */
    public static final MenuId EXPLORER_NEW =
            of("explorer/context/new").nestedIn(EXPLORER_CONTEXT, "New", "1_new", 0);

    /** A tool window's ⋮ menu, below whatever its view puts above it. */
    public static final MenuId TOOL_WINDOW_OPTIONS = of("toolwindow/options");

    /** View Mode ▸ Dock Pinned, Float, Window — in every tool window's ⋮ menu. */
    public static final MenuId TOOL_WINDOW_VIEW_MODE =
            of("toolwindow/options/viewMode").nestedIn(TOOL_WINDOW_OPTIONS, "View Mode", "9_view", 0);

    /** The Project tool window's rows at the top of its ⋮ menu. */
    public static final MenuId PROJECT_OPTIONS = of("explorer/options");

    /** {@code Appearance}, in the Project tool window's ⋮ menu: how the tree draws. */
    public static final MenuId PROJECT_APPEARANCE =
            of("explorer/options/appearance").nestedIn(PROJECT_OPTIONS, "Appearance", "1_view", 0);

    /** Right-click on a node graph's canvas. */
    public static final MenuId GRAPH_CONTEXT = of("graph/context");

    /** Right-click on a node — the selection, which the press makes include that node. */
    public static final MenuId GRAPH_NODE_CONTEXT = of("graph/node");

    /** Right-click on a wire, which the press selects. */
    public static final MenuId GRAPH_WIRE_CONTEXT = of("graph/wire");

    /** Right-click a row in the shader graph's blackboard — a property. */
    public static final MenuId BLACKBOARD_CONTEXT = of("blackboard/context");

    /** Right-click on an editor tab. */
    public static final MenuId EDITOR_TAB_CONTEXT = of("editor/tab/context");

    /** An editor group's ⋮, at the end of its tab row: Configure Editor Tabs. Its tabs' own verbs are on their menu. */
    public static final MenuId EDITOR_GROUP_OPTIONS = of("editor/group/options");

    /**
     * Right-click inside a text editor, any of them: a file's, a read-only listing's. A row that only makes sense for some
     * says so with {@link Placement#shownWhen}, so the others don't carry it dimmed.
     *
     * <p>Its groups, in IntelliJ's order: {@code 1_actions}, {@code 2_clipboard}, {@code 3_navigate}, {@code 4_code},
     * {@code 5_run}, {@code 6_open}.</p>
     *
     * <pre>{@code
     * Command.of("mymod.format", "Format File")
     *         .menu(MenuId.EDITOR_CONTEXT.at("4_code", 30).shownWhen(context -> isMine(context)))
     *         .run(...);
     * }</pre>
     */
    public static final MenuId EDITOR_CONTEXT = of("editor/context");

    /** {@code Copy / Paste Special}, in the text editor's right-click menu. */
    public static final MenuId EDITOR_COPY_SPECIAL =
            of("editor/context/copy").nestedIn(EDITOR_CONTEXT, "Copy / Paste Special", "2_clipboard", 40);

    /** {@code Go To}, in the text editor's right-click menu. */
    public static final MenuId EDITOR_GO_TO = of("editor/context/goto").nestedIn(EDITOR_CONTEXT, "Go To", "3_navigate", 10);

    /** {@code Folding}, in the text editor's right-click menu. */
    public static final MenuId EDITOR_FOLDING = of("editor/context/folding").nestedIn(EDITOR_CONTEXT, "Folding", "4_code", 20);

    /** {@code Folding ▸ Fold to Level}. */
    public static final MenuId EDITOR_FOLDING_LEVEL =
            of("editor/context/folding/level").nestedIn(EDITOR_FOLDING, "Fold to Level", "3_level", 0);

    /** {@code Open In}, in the text editor's right-click menu: where else its file can be shown. */
    public static final MenuId EDITOR_OPEN_IN = of("editor/context/open").nestedIn(EDITOR_CONTEXT, "Open In", "6_open", 10);

    /** {@code Open In} in an editor tab's right-click menu. */
    public static final MenuId EDITOR_TAB_OPEN_IN =
            of("editor/tab/context/open").nestedIn(EDITOR_TAB_CONTEXT, "Open In", "4_window", 5);

    /** {@code Open In} in the project tree's right-click menu. */
    public static final MenuId EXPLORER_OPEN_IN =
            of("explorer/context/open").nestedIn(EXPLORER_CONTEXT, "Open In", "3_paths", 30);

    /** A picker's file row, such as a breadcrumb's list or Go to File. */
    public static final MenuId FILE_ROW_CONTEXT = of("file/row/context");

    /** {@code Open In} on a picker's file row. */
    public static final MenuId FILE_ROW_OPEN_IN = of("file/row/context/open").nestedIn(FILE_ROW_CONTEXT, "Open In", "2_open", 10);

    /**
     * A window's system menu — {@code Alt+Space}, a right-click on its title bar, a right-click on its
     * taskbar entry (W13a).
     *
     * <p><b>One id for all three</b>, which is the whole point of naming a menu: the three routes differ
     * only in where they anchor and in which window the {@code DataContext} resolves to. Three menus
     * would be three lists to keep in step, and the one that is edited least is the one a user reaches
     * for when the other two are unavailable.</p>
     */
    public static final MenuId WINDOW_SYSTEM = of("window/system");

    /**
     * The taskbar's own context menu — a right-click on the strip rather than on an entry (W13c).
     *
     * <p>The place for anything about the <b>set</b> of windows rather than one of them. Separate from
     * {@link #WINDOW_SYSTEM} because the two answer different questions: that menu names a window, this one
     * names the desktop. Show Desktop is the taskbar's right-edge button, not an entry here.</p>
     */
    public static final MenuId TASKBAR_CONTEXT = of("taskbar/context");

    /**
     * A taskbar entry's jump list: what a right-click on one window's entry offers.
     *
     * <p>Windows 11's: Close, and the window's own verbs (move, size, maximise...) stay in its title
     * bar's {@link #WINDOW_SYSTEM}. A command placed here resolves its window from the entry.</p>
     *
     * <pre>{@code
     * registry.register(Command.of("myapp.closeAll", "Close all windows")
     *         .menu(MenuId.TASKBAR_ENTRY, "2_close", 20)
     *         .run(context -> ...));
     * }</pre>
     */
    public static final MenuId TASKBAR_ENTRY = of("taskbar/entry");

    /**
     * An installed application's menu, wherever one is offered without a window: a taskbar pin that is not
     * running, a row of the launcher. A command placed here reads the application from
     * {@code ApplicationKind.DATA_KEY}.
     */
    public static final MenuId APPLICATION = of("application");

    /** The menu of a folder pinned in the launcher. */
    public static final MenuId LAUNCHER_GROUP = of("launcher/group");

    /** The menu of a folder of the launcher's All apps. */
    public static final MenuId LAUNCHER_FOLDER = of("launcher/folder");

    /** The menu of the launcher's Pinned, from anywhere in it that is neither an application nor a folder. */
    public static final MenuId LAUNCHER_PINNED = of("launcher/pinned");

    /** The menu of the launcher's All apps, from anywhere in it that is neither an application nor a folder. */
    public static final MenuId LAUNCHER_APPS = of("launcher/apps");

    /** The ways the launcher's All apps can be shown, one ticked. */
    public static final MenuId LAUNCHER_VIEW = of("launcher/view");

    /**
     * A right-click on <b>bare desktop</b> — the surface itself, not a window on it.
     *
     * <p>Every desktop has one, and it is the only affordance a desktop with nothing open still has:
     * the taskbar's own menu needs the strip, and a window's system menu needs a window. Without this,
     * a desktop whose windows are all minimised is a rectangle that does nothing when clicked, which
     * reads as the compositor having stopped rather than as there being nothing to click on.</p>
     */
    public static final MenuId DESKTOP_CONTEXT = of("desktop/context");

    // ── The main menu bar ───────────────────────────────────────────────────────────────────────
    //
    // SIX, not VS Code's twelve. Terminal, Debug, Go, Selection, Refactor and Build have no subject in
    // this application, and a menu that opens onto two items reads as something broken rather than as
    // something small -- so their few relevant entries are folded into the six that do have a subject.
    //
    // GRAPH is the one that is not in either reference, and it is the reason a menu bar is worth having
    // here at all: it is contributed entirely from com.crystalgui.graph, which the shell must not import.

    /** File — new, open, save, close. */
    public static final MenuId MAIN_FILE = of("main/file");

    /**
     * {@code File ▸ New}.
     *
     * <p>A second "New" submenu beside {@link #EXPLORER_NEW} rather than the same one, because the two
     * genuinely differ: the explorer's acts on the right-clicked folder and this one acts on the project
     * root. A command that suits both simply declares both placements.</p>
     */
    public static final MenuId MAIN_FILE_NEW =
            of("main/file/new").nestedIn(MAIN_FILE, "New", "1_new", 0);

    /** {@code File ▸ Open Recent} — populated by a {@link MenuContributor}, never by registration. */
    public static final MenuId MAIN_FILE_RECENT =
            of("main/file/recent").nestedIn(MAIN_FILE, "Open Recent", "2_open", 20);

    /** Edit — undo, clipboard, find. */
    public static final MenuId MAIN_EDIT = of("main/edit");

    /** View — appearance, tool windows, editor layout. Where most of the toggles live. */
    public static final MenuId MAIN_VIEW = of("main/view");

    /** {@code View ▸ Tool Windows} — one checkable row per registered tool window. */
    public static final MenuId MAIN_VIEW_TOOLWINDOWS =
            of("main/view/toolwindows").nestedIn(MAIN_VIEW, "Tool Windows", "2_toolwindows", 0);


    /** Run — the scripts, from whoever can run one. Left out of the bar while nobody contributes to it. */
    public static final MenuId MAIN_RUN = of("main/run");

    /** {@code Run ▸ Recent} — the scripts run since the workbench opened, newest first. */
    public static final MenuId MAIN_RUN_RECENT =
            of("main/run/recent").nestedIn(MAIN_RUN, "Recent", "1_run", 30);

    /** Window — panes, and the computed list of open editors. */
    public static final MenuId MAIN_WINDOW = of("main/window");

    /** Help — about, documentation. Thin, and honest about it. */
    public static final MenuId MAIN_HELP = of("main/help");

    private final String name;

    private MenuId(String name) {
        this.name = name;
    }

    public static MenuId of(String name) {
        Objects.requireNonNull(name, "name");
        return INTERNED.computeIfAbsent(name, MenuId::new);
    }

    public String name() {
        return name;
    }

    /**
     * Nests {@code child} inside this menu as a submenu titled {@code title}.
     *
     * <h3>A submenu is a menu, not an entry kind</h3>
     *
     * <p>VS Code's model, and the reason contribution works at all: if "New ▸" were a special entry the
     * owning menu had to spell out, only the owner could add anything to it. As its own {@link MenuId} it
     * is contributable by the same {@link Command#menu} call as everything else, so a feature can add
     * "New ▸ Shader Graph" without touching the explorer.</p>
     *
     * <p>Declared on the parent rather than the child so one menu can appear under two parents, and
     * ordered with the same {@code group}/{@code order} pair items use — a submenu interleaves with
     * commands rather than being pinned above or below them.</p>
     *
     * <p>Idempotent per (child, parent): re-declaring updates nothing and adds nothing, so a class whose
     * registration runs twice cannot produce two identical submenus.</p>
     */
    public MenuId submenu(MenuId child, String title, String group, int order) {
        Objects.requireNonNull(child, "child");
        for (Submenu existing : submenus) {
            if (existing.menu() == child) return this;
        }
        submenus.add(new Submenu(child, title, group, order));
        return this;
    }

    /** {@link #submenu} from the child's side, returning the child so a constant can declare its own
     * position: {@code of("explorer/context/new").nestedIn(EXPLORER_CONTEXT, "New", "1_new", 0)}. */
    public MenuId nestedIn(MenuId parent, String title, String group, int order) {
        parent.submenu(this, title, group, order);
        return this;
    }

    /** The submenus nested directly in this one, in declaration order. */
    public List<Submenu> submenus() {
        return Collections.unmodifiableList(submenus);
    }

    private final List<Submenu> submenus = new CopyOnWriteArrayList<>();

    /** A nested menu and where it sits in its parent — {@link Placement}'s shape, for a menu. */
    public record Submenu(MenuId menu, String title, String group, int order) {
    }

    @Override
    public String toString() {
        return "MenuId(" + name + ")";
    }

    /**
     * Where an action sits within a menu.
     *
     * <p>{@code group} then {@code order}, so unrelated contributors interleave predictably instead of
     * by whoever registered first — VS Code spells the pair {@code "navigation@1"}. Two actions in one
     * group from two different features still come out in a stable order, which is the property that
     * makes contribution safe.</p>
     *
     * <p>One menu can also word the row its own way, or leave it out where it means nothing:</p>
     *
     * <pre>{@code
     * .menu(MenuId.EDITOR_GO_TO.at("1_symbol", 10).titled("Declaration"))          // under "Go To", so not "Go To Declaration"
     * .menu(MenuId.EDITOR_CONTEXT.at("2_clipboard", 10).shownWhen(hasSelection))   // no Cut with nothing selected
     * }</pre>
     *
     * @param title the row's label in this menu, null for the command's own
     * @param shown whether this menu lists the row, null for always. {@link Command#shownWhen} is for every menu at once
     */
    public record Placement(MenuId menu, String group, int order, @Nullable Function<CommandContext, String> title,
                            @Nullable Predicate<CommandContext> shown) {

        public Placement(MenuId menu, String group, int order) {
            this(menu, group, order, null, null);
        }

        public Placement titled(String title) {
            return titled(context -> title);
        }

        /** A label asked for each time the menu opens. Null from {@code title} shows the command's own. */
        public Placement titled(Function<CommandContext, String> title) {
            return new Placement(menu, group, order, title, shown);
        }

        public Placement shownWhen(Predicate<CommandContext> shown) {
            return new Placement(menu, group, order, title, shown);
        }

        boolean isShown(CommandContext context) {
            return shown == null || shown.test(context);
        }

        @Nullable
        String titleFor(CommandContext context) {
            return title == null ? null : title.apply(context);
        }
    }

    /** A place in this menu, for {@link Command#menu(Placement)}. */
    public Placement at(String group, int order) {
        return new Placement(this, group, order);
    }
}
