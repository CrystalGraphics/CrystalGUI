package com.crystalgui.workbench.dock;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.desktop.app.FloatSpace;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.document.DraggedResources;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.DragPreview;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.widget.layout.MinimumSize;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;

import com.crystalgui.workbench.dock.drag.DockDragPayload;
import com.crystalgui.workbench.dock.drag.DockDropZone;
import com.crystalgui.workbench.dock.drag.DockDropZones;
import com.crystalgui.workbench.dock.drag.DockForeignDrop;
import com.crystalgui.workbench.dock.layout.DockBranch;
import com.crystalgui.workbench.dock.layout.DockLayout;
import com.crystalgui.workbench.dock.layout.DockLeaf;
import com.crystalgui.workbench.dock.layout.DockNode;
import com.crystalgui.workbench.dock.layout.DockOrientation;
import com.crystalgui.workbench.dock.layout.DockPanelRef;
import com.crystalgui.workbench.dock.panel.DockInput;
import com.crystalgui.workbench.dock.panel.DockPanelRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Predicate;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.Nullable;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.signal.Signal;
import java.util.Objects;

/**
 * A {@link DockLayout}, drawn — and the one place a drag becomes a structural change.
 *
 * <p>Branches become {@link SplitView}s and leaves become {@link DockGroup}s. Nothing here decides what a
 * drop <em>means</em>: {@link DockDropZones} answers where the pointer is and {@link DockLayout} performs
 * the operation, both headlessly and both tested without a window. This class is the part that cannot be
 * tested that way — hit testing, element reuse, and when it is safe to rebuild.</p>
 *
 * <h3>Rebuilds are deferred by a frame, always</h3>
 *
 * <p>A drop arrives while the drag controller still holds references into the tree it is about to
 * restructure, so rebuilding inside the handler detaches the element the drag is anchored on. The table
 * header froze exactly this way — sort once and no header could be clicked or resized again — and the
 * rule it produced is that a widget must never rebuild the elements it is being clicked or dragged on.
 * Every structural change here therefore sets a flag and the ticker does the work on the next frame.</p>
 */
public class DockArea extends UIElement implements MinimumSize {
    /** The dock's layout, drawn. `workbench/dock.css` names the tag. */
    public static final Name NAME = Name.of("dockarea");


    /**
     * A dock brings its own verbs — split, close, cycle tabs — with nothing installing them.
     *
     * <p>Their chords are declared on the commands rather than bound here, because they are genuinely
     * application-wide: a dock wraps everything, so "is there a dock above me" is true almost everywhere.
     * See {@code DockCommands}.</p>
     */
    @Override
    protected void registerCommands(Commands registry) {
        DockCommands.register();
    }

    /** On the area while a dock drag is in flight, so a theme can dim or outline the whole thing. */
    public static final String DRAGGING_STATE = "dragging";

    /**
     * The one child this area owns, holding whatever the layout currently builds to.
     *
     * <p><b>Marked internal exactly once, while empty, and never again.</b> {@code markAsInternal()}
     * recurses into the whole subtree, so calling {@code addInternalChild} on a built tree stamps every
     * descendant internal — including every {@code Tab}. {@code removeChild} refuses internal children
     * outright, so from the next rebuild on {@code TabView.clearTabs()} emptied its list and left the tab
     * ELEMENTS in the rail: strips that grew by one dead, unclickable tab per rebuild while every
     * assertion against {@code getTabs()} stayed green.</p>
     *
     * <p>Going through a wrapper means the built tree is added with an ordinary public
     * {@code addChild}, which marks nothing.</p>
     */
    private final UIElement content = new UIElement();

    private final DockPanelRegistry<UIElement> registry;
    private DockLayout layout;

    /**
     * Leaf → its group. Identity-keyed, because two leaves holding the same panels are still two
     * different panes and must not share a group.
     */
    private final Map<DockLeaf, DockGroup> groups = new IdentityHashMap<>();

    /**
     * Each live {@link SplitView} and the branch it was built for.
     *
     * <p>Paired at build time and never re-derived. The first version resolved the branch by walking the
     * layout and matching positional index, which is correct only while the tree has not changed shape —
     * i.e. never, at the moment it matters. A drop mutates the layout and <em>then</em> asks for the
     * weights, so the old split views were mapped onto the new branches and their weights written to the
     * wrong ones: split a pane and an unrelated column three panes away changed width.</p>
     */
    private final Map<SplitView, DockBranch> splitBranches = new IdentityHashMap<>();

    private boolean rebuildPending = true;

    /** Set across buildNode, so a group's own announce waits for the tree to be re-attached. */
    private boolean rebuilding;
    @Nullable
    private DockGroup activeGroup;

    /** The dock this one was torn out of, or null for a home. @see #home() */
    @Nullable
    private final DockArea home;

    /** On a home: every window torn out of it and not destroyed, in the order they opened. */
    private final List<DockWindow> windows = new ArrayList<>();

    /** On a home: the area whose group was last made active. @see #activeArea() */
    private DockArea activeArea = this;

    /** On a home: what every group's tab strip does when its tabs do not fit. @see #setTabOverflow */
    private TabView.TabOverflow tabOverflow = TabView.TabOverflow.SCROLL;
    @Nullable
    private DockGroup previewGroup;
    @Nullable
    private DockDropZone previewZone;
    private boolean previewIsOuterEdge;
    /** Where in the target strip a MERGE would land, or negative to append. */
    private int previewTabIndex = -1;

    public DockArea(DockPanelRegistry<UIElement> registry, DockLayout layout) {
        this(registry, layout, null);
    }

    /** A dock torn out of {@code from}, belonging to its home. @see DockWindow */
    DockArea(DockArea from, DockLayout layout) {
        this(from.home().registry, layout, from.home());
    }

    private DockArea(DockPanelRegistry<UIElement> registry, DockLayout layout, @Nullable DockArea home) {
        super(NAME);
        this.registry = registry;
        this.layout = layout;
        this.home = home;
        setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        StyleGroup.defaultPipeline(content.getStyle().getLayoutGroup(), l -> l.flexGrow(1f).flexBasis(0));
        append(content);
        registerDropHandling();
    }

    /**
     * One line of the empty editor's watermark: what to say, and the command whose chord says it.
     *
     * <p>A command id rather than a chord, because a binding is a live thing — the group resolves it
     * against the keymap where it sits, and a line whose command has no binding is simply words.</p>
     */
    public record WatermarkLine(String text, @Nullable String commandId) {
    }

    /**
     * What an editor area with nothing open says.
     *
     * <p><b>Set by whoever composes the dock, never authored here.</b> The copy names an application's own
     * ways in — its file finder, its palette, its project tree — and a dock is a widget that other products
     * build with: one hardcoding this workbench's commands would be telling the shader graph's editor to
     * offer a Project View it does not have. A dock nobody sets one on shows none, which is the right
     * default for a dock that is not an editor area.</p>
     *
     * @see DockGroup#refreshWatermark
     */
    public DockArea setWatermark(String heading, WatermarkLine... lines) {
        this.watermarkHeading = heading;
        this.watermarkLines = List.of(lines);
        return this;
    }

    /** @see #setWatermark */
    public String watermarkHeading() {
        return watermarkHeading;
    }

    /** @see #setWatermark */
    public List<WatermarkLine> watermarkLines() {
        return watermarkLines;
    }

    private String watermarkHeading = "";
    private List<WatermarkLine> watermarkLines = List.of();

    /** The tree is built from the layout; content comes from the registry. */

    public DockPanelRegistry<UIElement> registry() {
        return registry;
    }

    public DockLayout layout() {
        return layout;
    }

    /** Replaces the whole arrangement — a restore, or a reset to the default. */
    public DockArea setLayout(DockLayout layout) {
        this.layout = layout;
        this.activeGroup = null;
        requestRebuild();
        return this;
    }

    /**
     * What the layout currently builds to — a {@link SplitView} for a branch, a {@link DockGroup} for a
     * single leaf, or {@code null} before the first rebuild.
     */
    @Nullable
    public UIElement builtRoot() {
        return content.children().isEmpty() ? null : content.children().get(0);
    }

    public DockGroup groupFor(DockLeaf leaf) {
        return groups.get(leaf);
    }

    /**
     * The group {@code element} is inside, or null when it is not in this dock at all.
     *
     * <h3>The "next to me" primitive</h3>
     *
     * <p>Without it, a widget that wants to open something beside itself has to find its own panel ref
     * and ask the layout — {@code CrystalEditor.showCompiled} did precisely that, which is why "show the
     * generated shader next to its graph" was application code instead of a dock capability.</p>
     *
     * <p>Walks {@code getParent()}, which returns the real parent <b>regardless of how a child was
     * added</b>. That matters: a panel's content is often an internal child of a composite, so a walk
     * that skipped internal parents would answer null for exactly the widgets that are built properly —
     * the same rule {@code DataContext} follows and for the same reason.</p>
     */
    @Nullable
    public DockGroup groupOf(@Nullable UIElement element) {
        for (UIElement scope = element; scope != null; scope = scope.parentElement()) {
            if (scope instanceof DockGroup group && group.dockArea() == this) return group;
        }
        return null;
    }

    /** The leaf holding {@code input}, or null when nothing does. */
    @Nullable
    public DockLeaf leafOf(DockInput input) {
        return input == null ? null : layout.leafContaining(input.ref());
    }

    /**
     * Tells the dock that a panel's presentation has changed, so its tab can catch up.
     *
     * <h3>Why an owner asks rather than reaching in</h3>
     *
     * <p>A tab's label is not always a function of the panel ref: a document gains a dirty marker by being
     * typed into, and nothing in the ref moves when that happens. Something outside therefore has to say
     * so — and before this existed, "something outside" did it by walking
     * {@code layout().leaves()} to {@code groupFor} to {@code panels()} to {@code tabFor} and calling
     * {@code setText} on a widget it did not own. That works until the dock changes how it builds a tab,
     * at which point every caller that learned the walk is wrong, silently, because the walk still
     * compiles.</p>
     *
     * <p>This is the same seam VS Code spells {@code onDidChangeLabel} and IntelliJ spells
     * {@code EditorTabTitleProvider}: the owner of the fact announces it, and the owner of the widget
     * decides what that means. Callers no longer need to know that a tab is a {@code Tab}, or that there
     * is a strip, or that groups exist.</p>
     *
     * <p><b>Refreshes in place</b>, never by rebuilding the strip — see
     * {@link DockGroup#refreshPresentation}. Unknown panels are ignored rather than reported: a panel
     * that has just been closed is the ordinary case, not a caller error.</p>
     */
    public void refreshPanelPresentation(DockPanelRef panel) {
        for (DockArea area : home().allAreas()) {
            for (DockLeaf leaf : area.layout.leaves()) {
                DockGroup group = area.groups.get(leaf);
                if (group != null) group.refreshPresentation(panel);
            }
        }
    }

    /**
     * The group commands and "what is active" resolve against.
     *
     * <h3>Falls back to the central work area rather than reporting nothing</h3>
     *
     * <p>{@code activeGroup} is set by a press or by focus, so <b>immediately after a restore it is
     * null</b> — the layout is on screen, a document is the front tab, and nothing has been clicked yet.
     * Reporting null there makes every question downstream answer wrongly: {@code activeFilePath()} says
     * no file is open, so {@code Ctrl+S} silently does nothing, and a panel that follows the active
     * document comes up blank. Both look like separate bugs and are one.</p>
     *
     * <p>The central leaf is the right default because it is the work area — the one leaf that always
     * exists and cannot be closed — and because it is where a restored session's document is. This is
     * what both editors do implicitly: VS Code restores an active editor <em>group</em>, and IntelliJ's
     * {@code FileEditorManager} has a selected editor the moment its state is loaded, neither waiting for
     * a click to decide.</p>
     *
     * <p>Read-side rather than assigned during the rebuild, so it cannot race the order in which groups
     * are built and needs no invalidation when the layout changes.</p>
     */
    @Nullable
    public DockGroup activeGroup() {
        if (activeGroup != null) return activeGroup;
        DockLeaf central = layout.centralLeaf();
        return central == null ? null : groups.get(central);
    }

    // ── One set of editors, however many windows ───────────────────────────────────────────────

    /**
     * The dock this one was torn out of, or this one if it was not — the HOME its windows belong to.
     *
     * <p>A tab torn into a window of its own is still one of the same workbench's editors, as a VS Code
     * auxiliary window's are, so what a workbench asks is answered across the home and all of its windows:
     * {@link #activePanel()}, {@link #shownPanels()}, {@link #allPanels()}, {@link #activatePanel} and both
     * announcements. A torn-out area answers by asking its home. {@link #activeGroup()} stays this area's
     * own: it is what a command dispatched inside this window acts on.</p>
     */
    public DockArea home() {
        return home == null ? this : home;
    }

    /** Every window torn out of this dock's home and not destroyed, minimised ones included. */
    public List<DockWindow> windows() {
        return Collections.unmodifiableList(home().windows);
    }

    /**
     * Where the user is working: the area whose group was last made active — by a press, by focus, or by
     * {@link #activatePanel} — while it is on screen, and the home otherwise. The next file opens here, and
     * {@link #activePanel()} is its front panel.
     *
     * <p>Not the desktop's active window: clicking bare desktop, or into a tool window, activates no editor
     * group, and the editor you were in is still the one you were in.</p>
     */
    public DockArea activeArea() {
        return home().activeArea;
    }

    /** The area whose layout holds {@code panel}, among the home and all its windows, or null. */
    @Nullable
    public DockArea areaHolding(DockPanelRef panel) {
        // THE FOCUSED WINDOW FIRST, for a panel shown in several: acting on "the" copy means the one being looked at.
        DockArea focused = home().activeArea;
        if (focused != null && focused.layout.leafContaining(panel) != null) return focused;
        for (DockArea area : home().allAreas()) {
            if (area.layout.leafContaining(panel) != null) return area;
        }
        return null;
    }

    /**
     * Takes {@code panel} out of whichever window holds it, with no guard and no close announcement — for a tab
     * whose subject has already gone: its document closed, its file deleted, its server window refused. A
     * window left empty closes itself. Closing a tab the user asked to close is {@link #closePanel}.
     *
     * @return whether any window held it
     */
    public boolean removePanel(DockPanelRef panel) {
        // EVERY COPY: a subject that has gone is gone from every group showing it.
        boolean any = false;
        for (DockArea area : home().allAreas()) {
            while (area.layout.closePanel(panel)) {
                any = true;
                area.requestRebuild();
            }
        }
        return any;
    }

    /**
     * Puts {@code to} where {@code from} is, in whichever window holds it, keeping its place in the strip and its
     * selection — a renamed file's tab.
     *
     * @return whether any window held {@code from}
     */
    public boolean replacePanel(DockPanelRef from, DockPanelRef to) {
        // EVERY COPY: a renamed file is renamed in every group showing it.
        boolean any = false;
        for (DockArea area : home().allAreas()) {
            for (DockLeaf leaf : area.layout.leaves()) {
                if (!leaf.replace(from, to)) continue;
                any = true;
                area.requestRebuild();
            }
        }
        return any;
    }

    /** The area among the home and its windows whose layout holds {@code leaf}, or null. */
    @Nullable
    private DockArea areaOwning(DockLeaf leaf) {
        for (DockArea area : home().allAreas()) {
            if (area.layout.leaves().contains(leaf)) return area;
        }
        return null;
    }

    /** The leaf here showing {@code panel}: the focused group's when it holds a copy, else the first that does. */
    @Nullable
    private DockLeaf leafShowing(DockPanelRef panel) {
        DockGroup focused = activeGroup();
        if (focused != null && focused.leaf().indexOf(panel) >= 0) return focused.leaf();
        return layout.leafContaining(panel);
    }

    /**
     * What every group's tab strip does when its tabs do not fit — IntelliJ's "Show tabs in" — in the home and every
     * window, and in any group built later.
     *
     * <pre>{@code
     * workbench.dock().setTabOverflow(TabView.TabOverflow.WRAP);
     * }</pre>
     */
    public DockArea setTabOverflow(TabView.TabOverflow overflow) {
        DockArea home = home();
        if (home.tabOverflow == overflow) return this;
        home.tabOverflow = overflow;
        for (DockArea area : home.allAreas()) {
            for (DockGroup group : area.groups.values()) group.tabView().setTabOverflow(overflow);
        }
        return this;
    }

    public TabView.TabOverflow tabOverflow() {
        return home().tabOverflow;
    }

    /** The home, then each window's area, minimised or not. */
    private List<DockArea> allAreas() {
        List<DockArea> out = new ArrayList<>();
        out.add(this);
        for (DockWindow window : windows) out.add(window.area());
        return out;
    }

    /** On a home: how its torn-out windows open. @see #useFloats */
    @Nullable
    private FloatSpace floats;

    /**
     * Sets how this home's torn-out windows open: as windows of the desktop, owned by the application's window.
     * Without it they open on the desktop of this dock's document, with their content in that document.
     */
    public void useFloats(FloatSpace space) {
        home().floats = space;
    }

    /** How a window torn out of this home opens. */
    FloatSpace floats() {
        DockArea home = home();
        if (home.floats == null) {
            UIDocument document = home.document();
            if (document == null) throw new IllegalStateException("a dock outside any document cannot open a window");
            home.floats = FloatSpace.onDesktop(Desktop.of(document), home.tornWindowApplication, null);
        }
        return home.floats;
    }

    /** A window torn out of this home. @see DockWindow */
    void adopt(DockWindow window) {
        windows.add(window);
    }

    /** A window of this home was destroyed. */
    void release(DockWindow window) {
        if (!windows.remove(window)) return;
        if (activeArea == window.area()) activeArea = this;
        announcePanels();
    }

    /**
     * The panel in front of the {@linkplain #activeArea() active area}'s active group, or null when nothing is.
     *
     * <p>Derived, never stored — the same read-side reasoning {@link #activeGroup()} gives. What <em>is</em>
     * stored is the last value {@link #onDidChangeActivePanel} announced, which is a different thing:
     * one is the answer, the other is what listeners have been told.</p>
     */
    @Nullable
    public DockPanelRef activePanel() {
        DockGroup group = activeArea().activeGroup();
        return group == null ? null : group.leaf().activePanel();
    }

    /**
     * The panel in front of every group on screen — the home's, then each window's that is not minimised — of
     * which {@link #activePanel()} is the one with focus. Derived, like it.
     */
    public List<DockPanelRef> shownPanels() {
        List<DockPanelRef> shown = new ArrayList<>();
        for (DockArea area : home().allAreas()) {
            // A MINIMISED WINDOW IS DETACHED, and what it holds is not on screen.
            if (area != home() && area.document() == null) continue;
            for (DockLeaf leaf : area.layout.leaves()) {
                DockPanelRef panel = leaf.activePanel();
                if (panel != null) shown.add(panel);
            }
        }
        return shown;
    }

    /**
     * Brings {@code panel} to the front and focuses its group.
     *
     * <p>The three-step sequence — activate in the leaf, sync, make its group active — appeared inline at
     * four call sites in {@code Workbench}, and dropping any one of them fails quietly in a different way:
     * without {@code syncGroups} the tab strip still shows the old selection, and without
     * {@code setActiveGroup} the panel is in front of a group that is not the active one, so every command
     * resolving through {@link #activePanel()} still answers with the previous file.</p>
     *
     * <p>In whichever window holds it, which is brought forward — restored, if it was minimised.</p>
     *
     * @return whether the panel was found
     */
    public boolean activatePanel(DockPanelRef panel) {
        DockArea holding = areaHolding(panel);
        if (holding == null) return false;
        holding.activateHere(panel);
        holding.raiseWindow();
        return true;
    }

    /** {@link #activatePanel}, in this area only. */
    private boolean activateHere(DockPanelRef panel) {
        DockLeaf leaf = leafShowing(panel);
        if (leaf == null) return false;
        leaf.activate(panel);
        // syncGroups, not requestRebuild: only the selection changed, and a rebuild would detach and
        // recreate the very element a click may still be dispatching through.
        syncGroups();
        setActiveGroup(groupFor(leaf));
        return true;
    }

    /** Activates the window this area is torn out into, unless it is one already in front. */
    private void raiseWindow() {
        if (home == null) return;
        UIDocument surface = home.document();
        if (surface == null) return;
        for (DockWindow window : home.windows) {
            if (window.area() == this && !window.window().isActive()) window.window().activate();
        }
    }

    /**
     * Every panel in the dock, leaf by leaf.
     *
     * <p>{@link DockLayout} has no such list on purpose — a panel belongs to a leaf, and a flat view would
     * invite treating the dock as a bag of tabs. This is for the callers that legitimately want one: the
     * Window menu's list of open editors, and anything auditing what is open.</p>
     */
    public List<DockPanelRef> allPanels() {
        List<DockPanelRef> out = new ArrayList<>();
        for (DockArea area : home().allAreas()) {
            for (DockLeaf leaf : area.layout.leaves()) out.addAll(leaf.panels());
        }
        return out;
    }

    /**
     * The front panel changed — the single most-used signal in the dock.
     *
     * <h3>What it replaced</h3>
     *
     * <p>Three separate per-frame polls, each deriving the same answer from the dock and comparing it
     * with a remembered copy: {@code Workbench.revealActiveFile}, {@code Workbench}'s
     * {@code problems.bindTo} rebind, and {@code CrystalEditor.followActiveGraph}. That is not three
     * problems, it is one missing announcement used three times.</p>
     *
     * <p><b>Emits null</b> when nothing is active, which is a real state rather than an absence: focusing
     * chrome legitimately means no panel is in front. A listener that must keep showing the last real one
     * latches it itself — {@code CrystalEditor.followed} is exactly that, and IntelliJ answers the same
     * requirement the same way, by firing {@code selectionChanged} on <em>editor</em> selection so
     * clicking a tool window never clears what a tool window is looking at.</p>
     */
    public final Signal.Value<DockPanelRef> onDidChangeActivePanel = new Signal.Value<>();

    /** The last value announced, so a repeated announce is silent. Never read as "what is active". */
    @Nullable
    private DockPanelRef announcedPanel;

    /** The group {@link #announcedPanel} was in front of. @see #announcePanels */
    @Nullable
    private DockGroup announcedGroup;

    /**
     * What is on screen changed: a group's front panel moved, a group came or went. {@link #shownPanels()} as
     * announced — the view a panel following several editors at once needs, where {@link #onDidChangeActivePanel}
     * is only the one with focus.
     */
    public final Signal.Value<List<DockPanelRef>> onDidChangeShownPanels = new Signal.Value<>();

    /** @see #announcedPanel */
    private List<DockPanelRef> announcedShown = List.of();

    /**
     * Announces the active panel and the shown panels, each if it moved. <b>Idempotent — call it freely.</b>
     *
     * <h3>Why a compare here rather than an emit at each mutation site</h3>
     *
     * <p>The front panel changes through several unrelated paths: a press, focus arriving, a tab
     * selection, a close, a rebuild that had to pick a new group. Emitting from each one means each one
     * has to know whether it really changed anything, and the paths overlap — a tab click both activates
     * a panel and activates its group, which would be two emissions for one change.</p>
     *
     * <p>Comparing against the last announced value makes the callers dumb and the signal exact, which is
     * the contract the tests pin: exactly once per change, and nothing at all on a settled frame.</p>
     *
     * <p>{@code Signal.Value} does <b>not</b> suppress equal values, so this guard is load-bearing rather
     * than belt-and-braces.</p>
     */
    void announcePanels() {
        // NOT WHILE THE TREE IS DETACHED. rebuild() empties `content` before buildNode, and buildNode
        // syncs every group -- so a sync's own announce reaches a listener whose panel is in no document:
        // anything resolved by walking outward, a status bar most of all, is simply not there. Dropping
        // the announce rather than the edge is what matters: rebuild() announces again after appending,
        // and consuming the edge here made that second call a no-op. @see #rebuild
        if (rebuilding) return;
        // THE HOME ANNOUNCES FOR EVERY WINDOW, so a listener subscribes once. @see #home()
        if (home != null) {
            home.announcePanels();
            return;
        }
        List<DockPanelRef> shown = shownPanels();
        if (!shown.equals(announcedShown)) {
            announcedShown = shown;
            onDidChangeShownPanels.emit(shown);
        }
        DockPanelRef now = activePanel();
        // AND THE GROUP, since one panel can be in front of two: focus moving between the panes of a split changes
        // which copy is being worked in and not the panel, and everything following the active editor has to hear it.
        DockGroup group = activeArea().activeGroup();
        if (Objects.equals(now, announcedPanel) && group == announcedGroup) return;
        announcedPanel = now;
        announcedGroup = group;
        onDidChangeActivePanel.emit(now);
    }

    /**
     * The group commands resolve against.
     *
     * <p>Tracked explicitly and never inferred from focus: clicking inside a graph canvas focuses the
     * <em>canvas</em>, so a command asking "which group is active" by walking up from the focused element
     * would get the right answer only for groups whose content happens not to be focusable.</p>
     */
    public DockArea setActiveGroup(@Nullable DockGroup group) {
        // A GROUP MADE ACTIVE IS WHERE THE USER IS WORKING, in whichever window it is. @see #activeArea()
        boolean claimed = group != null && home().activeArea != this;
        if (claimed) home().activeArea = this;
        if (!swapActiveGroup(group) && !claimed) return this;
        announcePanels();
        return this;
    }

    /** Makes {@code group} this area's active one without claiming the home's attention: a fallback, not a choice. */
    private boolean swapActiveGroup(@Nullable DockGroup group) {
        if (activeGroup == group) return false;
        if (activeGroup != null) activeGroup.setActive(false);
        activeGroup = group;
        if (group != null) group.setActive(true);
        return true;
    }

    /**
     * Registers the per-frame hook when this area joins a document.
     *
     * <p><b>An attach hook where the old engine rode on the first layout.</b> There was no attach
     * hook on the old element, so registration went in {@code onLayoutChanged} with an idempotence
     * guard behind it — and the hook it registered was one-way, so a hidden area went on ticking
     * until the hook itself returned false. Both problems are gone: {@code connected()} fires at the
     * one right moment, and {@link com.crystalgui.ui.service.FrameScheduler#every} is OWNED, so the hook
     * stops when the node leaves the tree rather than by remembering to stop itself.</p>
     */
    @Override
    protected void connected() {
        super.connected();
        // A WINDOW COMING BACK puts its panels on screen again.
        if (home != null) home.announcePanels();
        UIDocument window = document();
        if (window == null) return;
        window.scheduler().every(this, this::tickFrame);
    }

    /** A torn-out window minimised or closing: its panels leave the screen, and the home is where the user works. */
    @Override
    protected void disconnected() {
        super.disconnected();
        if (home == null) return;
        if (home.activeArea == this) home.activeArea = home;
        home.announcePanels();
    }

    // ── Rebuild ─────────────────────────────────────────────────────────────────────────────────

    /** Marks the tree for rebuilding on the next frame. Never rebuilds inline — see the class javadoc. */
    public void requestRebuild() {
        rebuildPending = true;
    }

    /** What is on screen for {@code panel} in any window, or null when no group has built one. */
    @Nullable
    public UIElement builtContentFor(DockPanelRef panel) {
        for (DockArea area : home().allAreas()) {
            for (DockGroup group : area.groups.values()) {
                UIElement built = group.builtContentFor(panel);
                if (built != null) return built;
            }
        }
        return null;
    }

    /**
     * <b>This panel's content is stale — build it again</b>, in whichever window shows it.
     *
     * <p>{@link DockGroup} memoises what it built, deliberately: the map survives every rebuild of the
     * tree above, which is what stops a split or a drag rebuilding a live editor underneath the user.
     * The cost is that an element built from something that was <em>not ready yet</em> is what that
     * panel shows for ever, and the only thing that knows it has become ready is whatever was waiting.</p>
     *
     * <p>The case it exists for is a session restore. A restored layout names files nothing has read,
     * so the dock builds first and the factory starts the read; when it lands a frame or two later the
     * tab has an editor and the panel is still showing the empty element that stood in for it. Nothing
     * rebuilt it, because a rebuild re-reads the memo rather than the factory.</p>
     *
     * <p>Does nothing for a ref no group holds, which is the ordinary case for a file that is open in
     * the document store and not on screen.</p>
     */
    public void rebuildPanel(DockPanelRef panel) {
        for (DockArea area : home().allAreas()) area.rebuildPanelHere(panel);
    }

    private void rebuildPanelHere(DockPanelRef panel) {
        for (DockGroup group : groups.values()) {
            UIElement built = group.builtContentFor(panel);
            if (built == null) continue;
            // THE KEYBOARD FOLLOWS THE REPLACEMENT, because a rebuild detaches the element holding it.
            // The caller that makes this load-bearing is a placeholder becoming the editor it stood for:
            // a restored tab is focused while its document is still crossing the wire, so without this
            // the file arrives on screen and takes no keystroke.
            // ...and if it settled on the GROUP because this panel had nothing to offer, ask again: the
            // replacement is usually a placeholder becoming the real view, which does.
            UIDocument surface = document();
            boolean onTheGroup = surface != null && surface.focus().focused() == group;
            if (holdsFocus(built) || onTheGroup) requestPanelFocus(panel, null);
            group.forgetContent(panel);
            // A RESYNC, NOT A REBUILD: only this group's content changed. A rebuild detaches every group for the
            // frame, and with it whatever held focus outside the content -- the tab just clicked, whose document
            // this is, lost the keyboard the moment its read landed.
            requestSync();
        }
    }

    /** Whether the focus owner is inside {@code subtree} — the walk {@code Focus} itself uses. */
    private boolean holdsFocus(UIElement subtree) {
        UIDocument window = document();
        if (window == null) return false;
        for (UIElement at = window.focus().focused(); at != null; at = at.composedParent()) {
            if (at == subtree) return true;
        }
        return false;
    }

    /**
     * Asks for a strip resync on the next frame — {@link #syncGroups()} with the deferral of a rebuild.
     *
     * <h3>Both halves are needed, and each has a reason the other does not cover</h3>
     *
     * <p><b>Cheap</b>, because {@link #rebuild()} opens with {@code content.removeAll()}: the whole
     * built tree is detached and constructed again, which re-registers every element under it. Measured
     * on closing one of two tabs, a change that removes a single button from a single strip:
     * {@code UIDocument.registerElement x181} and a 21ms frame.</p>
     *
     * <p><b>Deferred</b>, because a close arrives from a click on the very tab it removes, and this
     * widget's standing rule is that it must never rebuild the elements it is being clicked on — the rule
     * the whole rebuild deferral exists for. Calling {@code syncGroups()} inline is the cheap half
     * without the safe one; it was measured, and it moved the cost into the gesture rather than removing
     * it.</p>
     *
     * <p>A pending rebuild wins: it does everything this does and more.</p>
     */
    public void requestSync() {
        syncPending = true;
    }

    private boolean syncPending;

    /**
     * Brings every strip into line with its leaf, <b>without</b> rebuilding the tree.
     *
     * <p>For the case where only the <em>selection</em> changed — activating a panel that is already open.
     * {@link #requestRebuild()} would work, but it discards and recreates every {@link SplitView} and
     * re-parents every group to do it, which is a structural change made for a state change.</p>
     *
     * <p>It also breaks a rule this engine states plainly: <b>a widget must never rebuild the elements it
     * is being clicked on.</b> Activating an open file is normally a click — on a tab, or on a row in a
     * file tree — and tearing the tree down underneath that click is the shape of bug the table header
     * already cost a session to.</p>
     */
    public void syncGroups() {
        pruneMovedContent();
        for (DockGroup group : groups.values()) group.sync();
    }

    /**
     * Every group in every window lets go of content for panels that left it, <b>before any group builds</b> — so a
     * panel that moved finds its view free and is mounted again rather than rebuilt. @see DockGroup#pruneContent
     */
    private void pruneMovedContent() {
        for (DockArea area : home().allAreas()) {
            for (DockGroup group : area.groups.values()) group.pruneContent();
        }
    }

    /** The per-frame hook, registered from {@link #connected()}. */
    public void tickFrame(float deltaSeconds) {
        if (rebuildPending) {
            rebuildPending = false;
            // A rebuild subsumes a sync — it builds every strip from its leaf on the way past.
            syncPending = false;
            rebuild();
        } else if (syncPending) {
            syncPending = false;
            long timed = CgTrace.stamp(UiTrace.FLOW);
            syncGroups();
            CgTrace.spanDone(UiTrace.FLOW, "dock.syncGroups (deferred)", timed);
        }
        applyCloseFocus();
        applyPendingFocus();
    }

    /**
     * A close left the keyboard nowhere, and the panel that took its place should have it.
     *
     * <p>Set by {@link #closePanelDiscardingImpl} and spent here, after this frame's rebuild — which is
     * what makes it answerable at all: the surviving leaf's front panel is only decided by that rebuild,
     * and a leaf that emptied has no group to ask until the tree above it has been rebuilt.</p>
     *
     * <p><b>Only into a vacancy.</b> The request is made against no holder, so it stands while the
     * keyboard is unclaimed and stands down the moment anything else has it: closing a background tab
     * from a menu, or closing one while the caret is somewhere else entirely, leaves focus where the
     * user put it. Filling, never taking.</p>
     */
    private boolean fillFocusAfterClose;

    private void applyCloseFocus() {
        if (!fillFocusAfterClose) return;
        fillFocusAfterClose = false;
        UIDocument window = document();
        // SOMEBODY ELSE HAS IT, so there is no vacancy to fill.
        if (window == null || window.focus().focused() != null) return;
        DockGroup group = activeGroup();
        DockPanelRef next = group == null ? null : group.leaf().activePanel();
        if (next != null) requestPanelFocus(next, null);
        // Nothing left to open: the empty group takes the keyboard, so Ctrl+V and Go to File still arrive
        else if (group != null) window.focus().requestFocus(group);
    }

    /**
     * A panel to bring to the front and put focus in, once the tree it landed in has been built.
     *
     * <p>Set by a drop and applied a frame later, because a drop ends in {@link #requestRebuild()} and a
     * rebuild is deliberately never inline. At the moment the drop handler runs, a panel that landed in
     * a NEW leaf has no group, no tab and no content to focus — {@code groupFor} would answer null and
     * the whole thing would silently do nothing for precisely the drops that create a pane.</p>
     */
    @Nullable
    private DockPanelRef pendingFocus;

    /**
     * Who held the keyboard when {@link #pendingFocus} was asked for.
     *
     * <p>What lets a request that has to WAIT tell "still nobody else's" from "the user has since
     * clicked somewhere". @see #applyPendingFocus</p>
     */
    @Nullable
    private UIElement focusAtRequest;

    /** Whether {@link #pendingFocus} has been brought to the front — once per request, not per retry. */
    private boolean pendingFocusFronted;

    /**
     * WHICH pane, when the panel is in more than one — a split shows it twice, and the search by panel finds
     * the pane it came from rather than the one just made. Null lets the search decide.
     */
    @Nullable
    private DockLeaf pendingFocusLeaf;

    private void requestPanelFocus(@Nullable DockPanelRef panel, @Nullable UIElement heldBy) {
        requestPanelFocus(panel, heldBy, null);
    }

    private void requestPanelFocus(@Nullable DockPanelRef panel, @Nullable UIElement heldBy, @Nullable DockLeaf in) {
        pendingFocus = panel;
        focusAtRequest = heldBy;
        pendingFocusFronted = false;
        pendingFocusLeaf = in;
    }

    /**
     * Puts the keyboard in {@code panel}, once the tree it is in has been built.
     *
     * <p>A frame later, deliberately — the deferral a drop needs, for the same reason. At the moment an
     * open returns, a tab that was just added has no built content to focus, a panel dropped into a NEW
     * pane has no group at all, and a restored tab is showing the placeholder its document has not yet
     * replaced. {@link #tickFrame} drains this on EVERY frame rather than only after a rebuild, so a
     * caller never has to know whether one was queued.</p>
     */
    /**
     * Whether a panel is waiting for the keyboard.
     *
     * <p>True across every frame a request spends waiting for a view, which is what an application's
     * own opening focus has to stand back for. @see #focusPanel</p>
     */
    public boolean hasPendingFocus() {
        return pendingFocus != null;
    }

    public void focusPanel(@Nullable DockPanelRef panel) {
        focusPanel(panel, null);
    }

    /**
     * As {@link #focusPanel(DockPanelRef)}, in a named pane — for a panel shown in two.
     *
     * <pre>{@code
     * DockLeaf copy = new DockLeaf(panel);
     * layout.drop(leaf, DockDropZone.SPLIT_RIGHT, copy);
     * area.focusPanel(panel, copy);   // the new pane, not the one it was split from
     * }</pre>
     */
    public void focusPanel(@Nullable DockPanelRef panel, @Nullable DockLeaf in) {
        UIDocument window = document();
        requestPanelFocus(panel, window == null ? null : window.focus().focused(), in);
    }

    /**
     * Brings the dropped panel to the front and puts the keyboard in it.
     *
     * <h3>Two separate things were wrong, and they look like one</h3>
     *
     * <p>A drop moved the panel and told nobody. The receiving dock's {@code activeGroup} was never set,
     * so {@link #activePanel()} — and through it {@code activeFilePath()}, the Problems panel, the
     * breadcrumbs and {@code Ctrl+S} — kept answering about whatever was there before; dragging an editor
     * back into the main window left the Problems panel reading <em>"No file is open"</em> with the file
     * plainly on screen. And nothing focused it, so the tab arrived selected but cold: the editor drew
     * its unfocused decoration tint and would not take a keystroke.</p>
     *
     * <p>The cross-window case is the one that makes it unmissable rather than merely untidy, because
     * there focus does not merely stay put — the window the tab came from destroys itself once it is
     * empty, and destroying a window takes the focus owner out of the tree with it.</p>
     *
     * <p>Pointer focus, so it does not ring: a drop is a mouse gesture, and {@code :focus-visible} exists
     * to keep rings off those.</p>
     */
    private void applyPendingFocus() {
        DockPanelRef panel = pendingFocus;
        if (panel == null) return;
        UIDocument window = document();
        if (window == null) return;
        DockLeaf named = pendingFocusLeaf != null && layout.leaves().contains(pendingFocusLeaf)
                && pendingFocusLeaf.indexOf(panel) >= 0 ? pendingFocusLeaf : null;
        if (!pendingFocusFronted) {
            if (named != null) {
                named.activate(panel);
                syncGroups();
                setActiveGroup(groupFor(named));
            } else if (!activateHere(panel)) {
                pendingFocus = null;
                return;
            }
            pendingFocusFronted = true;
        }
        DockLeaf leaf = named != null ? named : layout.leafContaining(panel);
        DockGroup group = leaf == null ? null : groupFor(leaf);
        Tab tab = group == null ? null : group.tabFor(panel);
        UIElement inside = tab == null ? null : window.focus().firstFocusableIn(tab.content());
        // NOTHING IN IT CAN HOLD FOCUS, so land on the GROUP -- which is what a click on the same empty
        // area already does, and why the group is CLICK_NOT_TABBABLE. A binary file's view is two
        // labels; so is any viewer with nothing to operate. Making each such view focusable in turn
        // would be one fix per kind for a rule that belongs to panels, and the next viewer would arrive
        // without it.
        if (inside == null && tab != null && group != null && window.focus().focusable(group)) {
            inside = group;
        }
        if (inside != null) {
            pendingFocus = null;
            window.focus().requestPointerFocus(inside);
            return;
        }
        // NOTHING TO FOCUS YET, and that is a state a restore spends whole seconds in: the panel is
        // showing the placeholder the document has not replaced, and the view is precisely what this
        // request is waiting for. So it survives to the next frame -- and dies the moment the keyboard
        // lands anywhere else, which is what keeps a click during a slow read from being yanked back.
        // Leaving the layout is the other end: no leaf, nothing left to wait for.
        if (leaf == null || window.focus().focused() != focusAtRequest) pendingFocus = null;
    }

    /**
     * <b>Where a first rebuild's time goes</b> — {@code -Dcrystalgui.startup.trace=true}, once.
     *
     * <p>Measured at 1,144 ms in a real client, which is the single largest item in a four-second first
     * editor open — three times the shader compile and six times every font and icon together. A rebuild
     * is where the workbench is actually constructed: {@code CrystalEditor}'s constructor produces a
     * layout and this produces the widgets, a frame later.</p>
     */
    private static final boolean TRACE = Boolean.getBoolean("crystalgui.startup.trace");

    /** Claimed by the first rebuild in the process, which is the one traced. */
    private static final AtomicBoolean TRACE_CLAIMED = new AtomicBoolean();

    /** Whether this rebuild is the traced one. */
    private boolean tracing;

    private long phaseNanos;

    private void phase(String what) {
        if (!tracing) return;
        long now = System.nanoTime();
        if (phaseNanos != 0) {
            CrystalGuiCore.LOGGER.info("[startup]       {} — {} ms", what, (now - phaseNanos) / 1_000_000);
        }
        phaseNanos = now;
    }

    /** What the groups need: a region divider stops before squeezing the editor area below it. @see MinimumSize */
    @Override
    public float minimumSize(boolean vertical) {
        float floor = 0f;
        for (UIElement built : content.children()) floor = Math.max(floor, SplitView.minimumOf(built, vertical));
        return floor;
    }

    @Override
    public boolean hasLayoutFloor() {
        return true;
    }

    @Override
    public float layoutFloor(boolean vertical) {
        return minimumSize(vertical);
    }

    private void rebuild() {
        tracing = TRACE && TRACE_CLAIMED.compareAndSet(false, true);
        phase("begin");
        // Weights are pulled BEFORE each mutation (see captureDividerPositions), not here: by now the
        // layout has already changed shape and a branch's child count may no longer match its split's
        // pane count. What is left here is the no-structural-change case -- a plain requestRebuild after
        // a resize -- where the pairing is still exact.
        pullWeightsIntoLayout();

        content.removeAll();
        pruneStaleGroups();
        pruneMovedContent();
        splitBranches.clear();

        phase("clear + prune");
        rebuilding = true;
        UIElement built;
        try {
            built = buildNode(layout.root(), 0);
        } finally {
            rebuilding = false;
        }
        phase("buildNode (the whole tree)");
        if (built != null) {
            // flex-grow plus a zero basis, and deliberately NOT an explicit width/height: this area is a
            // flex container, so the child fills the main axis by growing and the cross axis by stretch.
            // A literal size here would have to be a real number, and there is no "auto" to write.
            StyleGroup.defaultPipeline(built.getStyle().getLayoutGroup(),
                    l -> l.flexGrow(1f).flexBasis(0));
            content.append(built);
        }
        if (activeGroup == null || activeGroup.leaf().parent() == null) {
            List<DockLeaf> leaves = layout.leaves();
            swapActiveGroup(leaves.isEmpty() ? null : groups.get(leaves.get(0)));
        }
        // AFTER the tree is built and the fallback has run. A rebuild is how a close, a drop and a
        // restore all reach the front panel, and none of them announces on its own -- setActiveGroup
        // only fires when the GROUP moved, which a close within one group does not.
        announcePanels();
        announceLayoutChange();
        phase("announce");
        tracing = false;
    }

    /**
     * The arrangement changed <b>structurally</b> — a panel opened, closed or moved.
     *
     * <h3>Structural, not "a rebuild happened"</h3>
     *
     * <p>The dock rebuilds for reasons that are not layout changes: a resize, a presentation refresh. A
     * signal fired from the rebuild itself would therefore be a per-frame callback wearing an event's
     * name — the exact loop this replaces.</p>
     *
     * <p>So it compares the set of panels the last build produced against this one's. That is computed
     * once per rebuild, and rebuilds are already deferred and rare.</p>
     *
     * <p>Its consumer is the activity bar, whose buttons' {@code :checked} state <b>is</b> whether their
     * panel is open — derived from the layout, so it moves exactly when this does.</p>
     */
    public final Signal.Action onDidChangeLayout = new Signal.Action();

    /** The panels the last build put on screen, for the comparison above. Never a source of truth. */
    private List<DockPanelRef> builtPanels = new ArrayList<>();

    private void announceLayoutChange() {
        List<DockPanelRef> now = new ArrayList<>();
        for (DockLeaf leaf : layout.leaves()) now.addAll(leaf.panels());
        if (now.equals(builtPanels)) return;
        builtPanels = now;
        onDidChangeLayout.emit();
    }


    /** Groups whose leaf left the tree are dropped, or the map grows for the life of the window. */
    private void pruneStaleGroups() {
        List<DockLeaf> live = layout.leaves();
        groups.entrySet().removeIf(entry -> {
            if (live.contains(entry.getKey())) return false;
            // A departing group takes its panes with it. Closing the LAST panel of a leaf removes the
            // leaf, so this group never syncs again -- meaning the one case that most needs a release is
            // the one a per-sync prune cannot reach.
            entry.getValue().releaseAllPanes();
            // AND ITS CONTENT, detached so a panel that moved out of it is mounted again where it went.
            entry.getValue().releaseAllContent();
            return true;
        });
    }

    @Nullable
    private UIElement buildNode(DockNode node, int depth) {
        if (node.isLeaf()) {
            DockLeaf leaf = (DockLeaf) node;
            long started = tracing ? System.nanoTime() : 0L;
            DockGroup group = groups.computeIfAbsent(leaf, l -> new DockGroup(this, l));
            group.sync();
            if (started != 0L) {
                long cost = (System.nanoTime() - started) / 1_000_000;
                // A leaf is a tab group, so this names the PANELS in it -- which is what a reader needs
                // to know which tool window is expensive, rather than that "a leaf" was.
                if (cost >= 5) {
                    CrystalGuiCore.LOGGER.info("[startup]         leaf {} — {} ms",
                            leaf.panels(), cost);
                }
            }
            return group;
        }

        DockBranch branch = (DockBranch) node;
        if (branch.childCount() == 0) return null;
        if (branch.childCount() == 1) return buildNode(branch.child(0), depth + 1);

        SplitView split = new SplitView();
        splitBranches.put(split, branch);
        split.setOrientation(branch.orientation(layout.rootOrientation()) == DockOrientation.HORIZONTAL
                ? SplitView.Orientation.HORIZONTAL
                : SplitView.Orientation.VERTICAL);
        // A dock divider must be able to reach the very edge; the 5..95 default is a two-pane nicety that
        // would stop a sidebar being collapsed to a sliver.
        split.setLimits(0f, 100f);

        while (split.paneCount() < branch.childCount()) split.addPane();

        float[] weights = new float[branch.childCount()];
        for (int i = 0; i < branch.childCount(); i++) {
            weights[i] = Math.max(0.0001f, branch.child(i).size());
            UIElement child = buildNode(branch.child(i), depth + 1);
            if (child != null) {
                StyleGroup.defaultPipeline(child.getStyle().getLayoutGroup(),
                        l -> l.flexGrow(1f).flexBasis(0));
                split.pane(i).append(child);
            }
        }
        split.setWeights(weights);
        return split;
    }

    /**
     * Copies every live divider position back into the layout tree it came from.
     *
     * <p>Skips a split whose pane count no longer matches its branch — that pairing is stale, and writing
     * through it is how one pane's split silently resized a different column.</p>
     */
    public void pullWeightsIntoLayout() {
        for (Map.Entry<SplitView, DockBranch> entry : splitBranches.entrySet()) {
            SplitView split = entry.getKey();
            DockBranch branch = entry.getValue();
            float[] weights = split.getWeights();
            if (weights.length != branch.childCount()) continue;
            for (int i = 0; i < weights.length; i++) {
                branch.child(i).size(Math.max(0.0001f, weights[i]));
            }
        }
    }

    /**
     * Records where the user has dragged the dividers, before the layout is changed underneath them.
     *
     * <p>Every mutator calls this first. A drop reshapes the tree and only then asks for a rebuild, so
     * reading the weights afterwards means reading them against a tree the split views no longer
     * describe.</p>
     */
    private void captureDividerPositions() {
        pullWeightsIntoLayout();
    }

    // ── Operations ──────────────────────────────────────────────────────────────────────────────

    /** Performs a drop and schedules the rebuild. Returns the leaf the content landed in. */
    @Nullable
    public DockLeaf performDrop(DockDragPayload payload, @Nullable DockLeaf target,
                                DockDropZone zone, boolean outerEdge) {
        return performDrop(payload, target, zone, outerEdge, -1);
    }

    /** As above, with a position in the target strip for a merge. Negative appends. */
    @Nullable
    public DockLeaf performDrop(DockDragPayload payload, @Nullable DockLeaf target,
                                DockDropZone zone, boolean outerEdge, int tabIndex) {
        captureDividerPositions();
        // WHAT YOU DROPPED IS WHAT YOU ARE NOW WORKING ON -- applied a frame later. @see #pendingFocus
        //
        // HERE rather than in the Drop listener that usually calls this, because a drop is a drop
        // whatever drove it: a drag, a "move tab to the next group" command, a menu. Putting it on the
        // listener leaves every other route dropping a panel nobody is working on -- and leaves the only
        // testable seam unable to see it, since a fixture cannot easily stage a cross-window drag.
        focusPanel(payload.panel());
        // A reorder inside one strip is a MOVE, not a detach-and-reinsert. Going through detach would
        // remove the panel, find the leaf empty, and collapse the pane the user is dragging within --
        // which for a single-tab group deletes the thing being reordered.
        if (!outerEdge && zone == DockDropZone.MERGE && target != null
                && target == payload.sourceLeaf() && !payload.isWholeGroup()) {
            int from = target.indexOf(payload.panel());
            if (from >= 0 && tabIndex >= 0) {
                // An insertion index counts boundaries, a target index counts slots: removing the panel
                // first shifts everything after it down by one.
                target.move(from, tabIndex > from ? tabIndex - 1 : tabIndex);
                requestRebuild();
                return target;
            }
            return target;
        }

        DockNode moved = detach(payload);
        if (moved == null) {
            // A refused drop must not move the active panel either.
            requestPanelFocus(null, null);
            return null;
        }

        DockLeaf landed;
        if (outerEdge) {
            landed = layout.dropOnOuterEdge(zone, moved);
        } else {
            if (target == null || target.parent() == null) {
                // The target left the tree while the drag was in flight — because detaching the source
                // collapsed the branch it was in. Putting the content back on the outer edge is the only
                // answer that cannot lose it.
                landed = layout.dropOnOuterEdge(DockDropZone.SPLIT_RIGHT, moved);
            } else {
                landed = layout.drop(target, zone, moved, tabIndex);
            }
        }
        requestRebuild();
        return landed;
    }

    /**
     * Takes what is being dragged out of its tree, as a detached node.
     *
     * <p>A single panel becomes a fresh one-panel leaf; a whole group is torn out as it stands. Both go
     * through {@link DockLayout#tearOut}, which is the same call as a close — the difference is only what
     * happens to the node next.</p>
     */
    @Nullable
    private DockNode detach(DockDragPayload payload) {
        DockArea source = payload.sourceArea();
        DockLeaf sourceLeaf = payload.sourceLeaf();

        if (payload.isWholeGroup()) {
            DockNode torn = source.layout.tearOut(sourceLeaf);
            if (torn != null) source.requestRebuild();
            return torn;
        }

        if (payload.isForeign()) return adopt(payload.panels());

        DockPanelRef panel = payload.panel();
        if (panel == null || sourceLeaf.indexOf(panel) < 0) return null;
        sourceLeaf.remove(panel);
        // THE CENTRAL GUARD IS DockLayout.remove's NOW, and it hands the role on rather than keeping an
        // emptied leaf on screen as a blank band. It still refuses when this is the last work area.
        if (sourceLeaf.isEmpty()) source.layout.remove(sourceLeaf);
        source.requestRebuild();
        return new DockLeaf(panel);
    }

    /** Panels from outside a dock drag, as one leaf: each lifted from whichever window already shows it. */
    private DockLeaf adopt(List<DockPanelRef> panels) {
        for (DockPanelRef panel : panels) {
            DockArea holding = areaHolding(panel);
            if (holding == null) continue;
            DockLeaf leaf = holding.layout.leafContaining(panel);
            leaf.remove(panel);
            if (leaf.isEmpty()) holding.layout.remove(leaf);
            holding.requestRebuild();
        }
        return new DockLeaf(panels.toArray(new DockPanelRef[0]));
    }

    /**
     * Turns a drag this dock did not start into panels it can drop — set on the home, asked by every window.
     *
     * <pre>{@code
     * dock.setForeignDrop(opener.fileDrops());
     * }</pre>
     */
    public DockArea setForeignDrop(@Nullable DockForeignDrop drop) {
        home().foreignDrop = drop;
        return this;
    }

    @Nullable
    private DockForeignDrop foreignDrop;

    /** The drag this dock asked about last, and what it made of it — so a drag's every move asks once. */
    @Nullable
    private Object resolvedDrag;

    @Nullable
    private DockDragPayload resolvedPayload;
    @Nullable
    private Runnable resolvedRefusal;

    /** A tab's drag: the tab for this dock, and the file it shows for any other application it is dropped on. */
    private static Object carrying(DockDragPayload tab, DockPanelRef panel) {
        String path = panel.state(DockPanelRef.PATH, "");
        if (path.isEmpty()) return tab;
        return TransferData.carrying(tab, new DraggedResources(List.of(Resource.parse(path))));
    }

    /**
     * What a drag means to the dock: its own payload as it stands, anything else as the foreign drop reads it, or
     * null to refuse. A single panel already open is its TAB, so dropping a file that is open is a tab drag.
     */
    @Nullable
    private DockDragPayload payloadOf(@Nullable Object dragged) {
        DockDragPayload own = TransferData.find(dragged, DockDragPayload.class);
        if (own != null) return own;
        if (dragged == null) return null;
        if (dragged == resolvedDrag) return resolvedPayload;
        DockForeignDrop drop = home().foreignDrop;
        List<DockPanelRef> panels = drop == null ? List.of() : drop.panelsFor(dragged);
        DockDragPayload payload = null;
        if (panels.size() == 1 && areaHolding(panels.get(0)) != null) {
            DockPanelRef panel = panels.get(0);
            DockArea holding = areaHolding(panel);
            payload = DockDragPayload.ofPanel(holding, holding.layout.leafContaining(panel), panel);
        } else if (!panels.isEmpty()) {
            payload = DockDragPayload.ofPanels(panels);
        }
        resolvedDrag = dragged;
        resolvedPayload = payload;
        resolvedRefusal = drop == null ? null : drop.refusal(dragged);
        return payload;
    }

    /**
     * Asked before a panel closes; returning false stops it.
     *
     * <p>The dock cannot know that a panel has anything worth keeping — it holds refs and layout, not
     * content — so the veto belongs to whoever owns the documents. {@code Workbench} installs one that
     * asks before discarding an edited file.</p>
     *
     * <p>A guard that wants to close <em>after</em> asking the user calls {@link #closePanelDiscarding}
     * from its own callback: the prompt is asynchronous, so the honest answer at the moment of the veto is
     * "not now", not "yes eventually".</p>
     */
    private Predicate<DockPanelRef> closeGuard = panel -> true;

    /**
     * The icon a window torn out of this dock wears. Null leaves it to the frame's own fallback.
     *
     * <p>A tab dragged into a window of its own is still the product it came from, and nothing else
     * can say which product that is -- the dock knows panels, not applications. So the application
     * hands it down at launch. Without it the frame monogrammed the first letter of its own title,
     * and a torn-out {@code Main.java} opened under a red S.</p>
     */
    @Nullable
    private String tornWindowIcon;

    /**
     * The application a window torn out of this dock belongs to.
     *
     * <p>Which is what puts its taskbar entry beside the rest of that product's windows rather than
     * in the group of windows belonging to nobody -- and that group is FIRST, so a tab torn out of
     * the editor landed to the LEFT of the editor that spawned it. @see WindowRegistry#taskbarOrder</p>
     */
    @Nullable
    private ApplicationKind tornWindowApplication;

    /** @see #tornWindowApplication */
    public DockArea setTornWindowApplication(@Nullable ApplicationKind kind) {
        this.tornWindowApplication = kind;
        return this;
    }

    /** @see #tornWindowApplication */
    @Nullable
    public ApplicationKind tornWindowApplication() {
        return tornWindowApplication;
    }

    /** @see #tornWindowIcon */
    public DockArea setTornWindowIcon(@Nullable String icon) {
        this.tornWindowIcon = icon;
        return this;
    }

    /** @see #tornWindowIcon */
    @Nullable
    public String tornWindowIcon() {
        return tornWindowIcon;
    }

    /** Whether a panel may be shown in a second group at once. @see #canShowTwice */
    private Predicate<DockPanelRef> showsTwice = panel -> true;

    /**
     * Says which panels may be shown in two groups at once — a split. One that may not is MOVED by a split instead,
     * as VS Code moves a singleton editor. The home's answer serves every window.
     */
    public DockArea setCanShowTwice(@Nullable Predicate<DockPanelRef> rule) {
        this.showsTwice = rule == null ? panel -> true : rule;
        return this;
    }

    /** @see #setCanShowTwice */
    public boolean canShowTwice(DockPanelRef panel) {
        return home().showsTwice.test(panel);
    }

    /** @see #closeGuard */
    public DockArea setCloseGuard(@Nullable Predicate<DockPanelRef> guard) {
        this.closeGuard = guard == null ? panel -> true : guard;
        return this;
    }

    /**
     * Closes a panel, unless the guard refuses.
     *
     * <p>Every route a user can take goes through here — the Ctrl+W command and anything else that asks
     * the area to close something — which is what makes one guard enough.</p>
     */
    public void closePanel(DockPanelRef panel) {
        closePanel(null, panel);
    }

    /**
     * Closes {@code leaf}'s copy of a panel shown in several groups — a tab's own close — unless the guard refuses.
     * A null leaf closes the focused group's copy, else the first.
     */
    public void closePanel(@Nullable DockLeaf leaf, DockPanelRef panel) {
        if (!home().closeGuard.test(panel)) return;
        closePanelDiscarding(leaf, panel);
    }

    /**
     * Closes a panel <b>without</b> asking the guard — for the guard's own "yes, close it" callback.
     *
     * <p>Named for what it does rather than for who calls it: anything reaching for this is discarding
     * whatever the guard was protecting, and that should be uncomfortable to type by accident.</p>
     */
    public void closePanelDiscarding(DockPanelRef panel) {
        closePanelDiscarding(null, panel);
    }

    /** {@link #closePanelDiscarding(DockPanelRef)}, of {@code leaf}'s copy. @see #closePanel(DockLeaf, DockPanelRef) */
    public void closePanelDiscarding(@Nullable DockLeaf leaf, DockPanelRef panel) {
        // IN WHICHEVER WINDOW HOLDS IT: a guard's "Don't save" arrives at the home. @see #home()
        DockArea holding = leaf != null ? areaOwning(leaf) : areaHolding(panel);
        if (holding == null) return;
        DockLeaf from = leaf != null ? leaf : holding.leafShowing(panel);
        long profiled = CgTrace.spanBegin(UiTrace.FLOW, "closePanel " + panel.state(DockPanelRef.PATH, "?"));
        try {
            holding.closePanelDiscardingImpl(from, panel);
        } finally {
            CgTrace.spanEnd(profiled);
        }
    }

    private void closePanelDiscardingImpl(@Nullable DockLeaf held, DockPanelRef panel) {
        long timed = CgTrace.stamp(UiTrace.FLOW);
        captureDividerPositions();
        CgTrace.spanDone(UiTrace.FLOW, "close.captureDividers", timed);
        timed = CgTrace.stamp(UiTrace.FLOW);
        // WHICH LEAF, CAPTURED BEFORE THE CLOSE, so we can tell afterwards whether the TREE changed or
        // only one strip did. `closePanel` answers true either way -- it removes the leaf only when that
        // leaf empties and is not the central one -- and that difference is the whole cost of a close.
        DockGroup closingGroup = held == null ? null : groups.get(held);
        UIElement closingContent = closingGroup == null ? null : closingGroup.builtContentFor(panel);
        boolean removed = layout.closePanel(held, panel);
        boolean shapeChanged = held == null || !layout.leaves().contains(held);
        CgTrace.spanDone(UiTrace.FLOW, "close.layout.closePanel"
                + (shapeChanged ? " (the leaf went too)" : " (the leaf stands)"), timed);
        if (!removed) return;
        // AND SOMEBODY HAS TO ANSWER "NOW WHO HAS THE KEYBOARD?". Closing detaches the element that had
        // it and the focus service is right to forget a detached one, so without this Ctrl+W ends with
        // the caret in no editor at all. Resolved on a later frame rather than here: the panel that takes
        // this one's place is chosen by a rebuild that has not run yet, and when the whole LEAF goes the
        // group that inherits does not exist yet either. @see #applyCloseFocus
        fillFocusAfterClose = true;
        // AND THE BUILT WIDGET GOES WITH IT.
        //
        // `DockGroup.contentFor` memoises per DockPanelRef, and a ref is a VALUE -- reopening the same
        // file produces an equal one. So a closed tab left its element in that map and the reopen was
        // handed back the widget built for the document that had just been disposed: a live-looking
        // editor over a closed tokenizer, which threw `IllegalStateException: Parser is closed` out of a
        // frame tick the moment folding asked it to parse.
        //
        // Here rather than on `onDidClosePanel`, because a listener is something a caller can be without
        // -- and this is not optional bookkeeping, it is part of what closing MEANS. Deliberately not in
        // the drag path either: a move removes and re-adds the same panel, and forgetting there would
        // rebuild the widget being dragged mid-gesture.
        // AND EVERY GROUP FORGETS ITS CACHED ELEMENT. contentFor memoises by DockPanelRef, which is a
        // VALUE -- so reopening the same file produced an equal ref and got back the editor built for the
        // document that had just been disposed: a live-looking editor over a closed tokenizer, which
        // threw `IllegalStateException: Parser is closed` out of a frame tick the moment folding asked it
        // to parse. @see DockGroup#forgetContent
        //
        // Here rather than on `onDidClosePanel`, because a listener is something a caller can be without
        // -- and this is not optional bookkeeping, it is part of what closing MEANS. Deliberately not in
        // the drag path either: a move removes and re-adds the same panel, and forgetting there would
        // rebuild the widget being dragged mid-gesture.
        //
        // RESTORED after being lost once already: merge 36c56d21 resolved DockGroup's hunk against
        // forgetContent, the call site here then failed to compile, and d121d460 deleted these lines
        // instead of restoring the method -- so the fix from 407f7193 was silently unwound while its own
        // test (reopeningAClosedFileShowsTheLiveEditor) sat red. If this ever conflicts again, the method
        // is the half to keep. The restore then left the loop written TWICE, one above the rebuild and
        // one below, each with its own half of this comment; they are the same loop and one is enough.
        timed = CgTrace.stamp(UiTrace.FLOW);
        // BEFORE THE DETACH BELOW, and that is the whole reason this is a second signal. forgetContent
        // takes the widget out of the tree, and a detached element has no boxes -- so anything that
        // needs to MEASURE what is closing (an editor saving where its floating panels sat) has to be
        // told here. onDidClosePanel is too late by construction.
        ClosedPanel closing = new ClosedPanel(panel, closingContent);
        home().onWillClosePanel.emit(closing);
        // EVERY GROUP NO LONGER HOLDING IT, which is the closing one and any keeping a stale build -- and NOT a group
        // still showing its own copy of a panel shown in several, whose view is open and stays so.
        for (DockGroup group : groups.values()) {
            if (group.leaf().indexOf(panel) < 0) group.forgetContent(panel);
        }
        CgTrace.spanDone(UiTrace.FLOW, "close.forgetContent x" + groups.size(), timed);
        // A STRIP RESYNC WHEN ONLY A STRIP CHANGED, and the full rebuild only when the tree did.
        //
        // The distinction is already the rule here -- the split path says "requestRebuild, not
        // syncGroups: the TREE changed, not just a selection" -- and closing was on the wrong side of it.
        // Closing a tab out of a leaf that still has tabs, or out of the central leaf, leaves every branch,
        // every leaf and every group exactly where it was: one strip has one fewer button.
        //
        // Rebuilding anyway tears down the whole built tree and constructs it again, and the cost is not
        // the construction. Measured on a close with two tabs open: `UIDocument.registerElement:890 x181`,
        // 176 elements re-matched at 5,977us, `style:drainDirtyMatch 7,925us`, `tick:DockArea 4,340us`,
        // `layout 2,566us` -- a 21ms frame to remove one button. And it lands on the SURVIVORS: the other
        // pane's editor is rebuilt from its ref, so it re-realises its rows and re-runs folding over the
        // whole document (`ed:refreshFolding (2020 view lines)`, twice, on the two frames after). That is
        // what makes closing scale with a file that is not even the one being closed.
        //
        // `DockGroup.sync` already rebuilds its strip when the panel LIST changes rather than only on a
        // selection, so it is exactly the operation this case wants.
        if (shapeChanged) {
            requestRebuild();
        } else {
            requestSync();
        }
        // ANNOUNCED, because until now closing a tab told nobody. Its document stayed open, its editor
        // stayed reachable, and anything it owned -- a preview pool, a renderer -- lived until the
        // process did. `Disposer` could not help, because the thing that knew the panel was gone had no
        // way to say so. This is that way.
        timed = CgTrace.stamp(UiTrace.FLOW);
        home().onDidClosePanel.emit(closing);
        CgTrace.spanDone(UiTrace.FLOW, "close.onDidClosePanel (releases the document)", timed);
    }

    /** A panel that is about to close, while its widget is still in the tree. @see #onDidClosePanel */
    public final Signal.Value<ClosedPanel> onWillClosePanel = new Signal.Value<>();

    /**
     * A panel closing out of one group, and what that group had built for it — which says whose view this was when
     * one panel is shown in several groups.
     *
     * @param content null when the group never built it: a restored tab that was never selected
     */
    public record ClosedPanel(DockPanelRef panel, @Nullable UIElement content) {
    }

    /**
     * A panel left the layout — by a close, not by a drag — in the home or any of its windows, announced by the
     * home.
     *
     * <p>The seam that lets a document be released when its last tab goes. It is deliberately about the
     * <b>panel</b> rather than the document: the dock does not know what a document is, and the workbench
     * that does can decide whether this was the last tab showing it.</p>
     *
     * <p>Not fired by a drag between groups, which removes and re-adds the same panel: that is a move,
     * and disposing there would destroy the thing being dragged mid-gesture.</p>
     */
    public final Signal.Value<ClosedPanel> onDidClosePanel = new Signal.Value<>();

    /** Maximizes a group, or restores when it is already the maximized one. */
    public void toggleMaximize(DockLeaf leaf) {
        captureDividerPositions();
        layout.maximize(layout.maximizedLeaf() == leaf ? null : leaf);
        requestRebuild();
    }

    // ── Drag and drop ───────────────────────────────────────────────────────────────────────────

    /**
     * Makes one tab draggable.
     *
     * <p>Called for every tab on every strip rebuild. The panel is passed in rather than looked up,
     * because a listener may only be attached once and the tab it is attached to outlives any particular
     * position in the strip — capturing an index here is the pooled-gutter-arrow bug in a new costume.</p>
     */
    void installTabDrag(DockGroup group, DockPanelRef panel, Tab tab) {
        tab.events.getGroup(MouseEvent.Down.class).attachListener((el, event) -> {
            // LEFT ONLY. `Drag.start` is told the button so it knows which release ENDS the drag, and
            // nothing asked which one began it — so a right-click selected the tab, lit the dragging
            // class and started a drag that no right-release could finish. The same gap `Button`
            // already paid for: it activated on any button until a taskbar entry got a context menu.
            // Present on the old engine too, and only visible once a tab had something else on its
            // right button.
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
            UIDocument window = document();
            if (window == null) return;
            setActiveGroup(group);
            // A PRESS DOES NOT SELECT THE TAB: a click does, through TabView, and a drop selects what it dropped
            // (performDrop's focusPanel). Selecting on the press swapped a background tab's content in the
            // moment it was touched, so dragging it past the active one showed the wrong editor all the way.
            // The two lit tabs that once justified it cannot happen: a dragged tab leaves its strip.
            setState(DRAGGING_STATE, true);
            dragMoved = false;
            // THE SAME GHOST A RAIL BUTTON GETS, for the same reason: a drag with pointer capture pins
            // :hover to its source, so without one the only thing under the cursor is the tab strip the
            // tab has notionally left.
            // The PAYLOAD overload, which is the seven-argument one -- there is no
            // (source, x, y, payload, listener) form, because a drag that carries something also has
            // a button and a threshold worth stating rather than inheriting silently.
            Drag.start(tab,
                    event.getPosition().x(), event.getPosition().y(),
                    CgMouseCodes.LEFT_BUTTON,
                    carrying(DockDragPayload.ofPanel(this, group.leaf(), panel), panel),
                    Drag.DEFAULT_THRESHOLD_PX,
                    new Drag.Listener() {
                        @Override
                        public void onDragUpdate(float mx, float my, float sx, float sy,
                                                 float dx, float dy) {
                            // THE ONE THING THIS CAN TELL: that the gesture became a drag at all. A
                            // payload drag fires nothing until the pointer passes the activation
                            // threshold, so this running even once is what separates a drag from a
                            // click -- and onDragEnd cannot tell them apart on its own.
                            dragMoved = true;
                            // AND THE SAME TICK IS WHERE THE TAB LEAVES THE STRIP. Idempotent, so the
                            // per-frame call costs one reference comparison. Here rather than on the
                            // press for the reason InsertionMarker.withdraw gives: hiding on the press
                            // makes a tab vanish the instant you touch it and come back if you let go.
                            group.beginTabDrag(tab);
                            // Nothing else per-frame: the preview is driven by DragEvent.Over on the
                            // AREA, which is dispatched against what is geometrically under the
                            // pointer. This listener is anchored on the tab, which pointer capture
                            // pins to the source for the whole gesture -- it can never tell where the
                            // drop would go.
                        }

                        @Override
                        public void onDragEnd(float mx, float my) {
                            Drag live = window.input().mode(Drag.class);
                            boolean accepted = live != null && live.isDropAccepted();
                            group.endTabDrag();
                            endDragVisuals();
                            // ── THE TEAR-OUT (W9) ───────────────────────────────────────────────
                            // A release no dock accepted opens a window of its own around what was
                            // being dragged. Here on the drag SOURCE rather than as a drop, for the
                            // reason W8's tool-window tear-out is: a release over the desktop is
                            // dispatched to Desktop, which is engine-side and knows nothing about
                            // docks, so a drop-based version would only work over a dock.
                            //
                            // Gated on the gesture having BEEN a drag. onDragEnd fires on every
                            // release, including one that never passed the activation threshold, so
                            // without this an ordinary CLICK on a tab would tear it out -- which is
                            // exactly what shipped in W8 before the same gate was added there.
                            //
                            // AND ONLY WHEN THE POINTER IS OUTSIDE EVERY DOCK. "Not accepted" is not
                            // the same question: a dock declines a drop it would make no change with
                            // -- dropping a lone panel back on its own group, a reorder that moves
                            // nothing -- and treating that as a tear-out sent the panel into a window
                            // for a gesture whose whole meaning is "put it back". Two DockAreaTest
                            // cases named exactly that and caught it.
                            if (accepted || !dragMoved) return;
                            // ASKED GEOMETRICALLY, of the pointer, at the moment of release. "Was the
                            // drop accepted" is a different question and answers it wrongly: a dock
                            // DECLINES a drop that would change nothing -- a lone panel dropped back on
                            // its own group, a reorder that moves nothing -- so gating on acceptance
                            // alone read "put it back" as "tear it out", which two DockAreaTest cases
                            // are named after.
                            //
                            // And tracking it through this area's own Over/Leave pair, which was the
                            // first repair, does not work either: the drag machinery starts tracking a
                            // drop target only once the drag ACTIVATES, so a pointer that has already
                            // left by then produces neither event here and the flag keeps whatever it
                            // was seeded with. A box test has no such ordering to get wrong.
                            var pointer = window.input().pointer();
                            if (containsSurfacePoint(pointer.x(), pointer.y())) return;
                            tearOutToWindow(payloadOf(group, panel), mx, my);
                        }

                        @Override
                        public void onDragCancel() {
                            group.endTabDrag();
                            endDragVisuals();
                        }
                    }).preview(DragPreview.of(registry.iconOf(panel), registry.titleOf(panel))
                            .styled(TAB_GHOST_CLASS).grabbing());
        }, false, false);
    }

    private void endDragVisuals() {
        setState(DRAGGING_STATE, false);
        clearPreview();
    }

    /** Whether the live tab drag ever passed the activation threshold. @see #installTabDrag */
    private boolean dragMoved;

    /** The payload a tab drag carries, so the tear-out can rebuild it after the drag has ended. */
    private DockDragPayload payloadOf(DockGroup group, DockPanelRef panel) {
        return DockDragPayload.ofPanel(this, group.leaf(), panel);
    }

    /**
     * Opens a window around the panel that was dragged out — W9.
     *
     * <p>The panel is <b>detached from this area first</b>, through the same {@link #detach} a drop
     * uses, so the source collapses exactly as it would have if the panel had landed in another dock.
     * Anything else leaves the tab in two places at once.</p>
     *
     * <p>Positioned at the pointer, in the DESKTOP's local space, and taken from the RAW pointer rather
     * than from the drag callback. A callback's coordinates have already been converted out of surface
     * pixels — against the drag source, which is a tab — so they are in the source's local space, and
     * that is not the space a window's insets are written in. The raw position is converted once, here,
     * against the root.</p>
     */
    private void tearOutToWindow(DockDragPayload payload, float mx, float my) {
        UIDocument window = document();
        if (window == null) return;
        var pointer = window.input().pointer();
        var local = window.toLocal(pointer.x(), pointer.y());
        openWindow(payload, local.x(), local.y());
    }

    /**
     * Opens {@code panel} in a window of its own — IntelliJ's Open Tab in New Window — a little below and right of the
     * group it leaves, in whichever window of this home holds it.
     */
    public void openInNewWindow(DockPanelRef panel) {
        DockArea holding = areaHolding(panel);
        DockLeaf leaf = holding == null ? null : holding.layout.leafContaining(panel);
        DockGroup group = leaf == null ? null : holding.groupFor(leaf);
        Box box = group == null ? null : group.box();
        if (box == null) return;
        holding.openWindow(DockDragPayload.ofPanel(holding, leaf, panel), box.worldX() + 64f, box.worldY() + 64f);
    }

    /** The window a drag out of this dock opens, at {@code (left, top)} in the desktop's space. */
    private void openWindow(DockDragPayload payload, float left, float top) {
        UIDocument window = document();
        if (window == null) return;
        DockNode moved = detach(payload);
        if (moved == null) return;

        DockLayout torn = moved instanceof DockLeaf
                ? DockLayout.of((DockLeaf) moved)
                : DockLayout.of((DockBranch) moved, DockOrientation.HORIZONTAL);
        String title = payload.panel() != null ? registry.windowTitleOf(payload.panel()) : "";
        new DockWindow(this, torn, title, DockWindow.DEFAULT_WIDTH, DockWindow.DEFAULT_HEIGHT, left, top);
        requestRebuild();
    }

    /**
     * On the ghost while it is standing in for a TAB, rather than for a rail button.
     *
     * <p>{@code DragGhost}'s default shape is a 20px chip with its label in a box beside it, which is
     * right for what it was written for: a rail button is a 20px icon and its name is not otherwise on
     * screen. A tab is a pill with the icon and the label inline, and the same ghost over a tab strip
     * reads as a different kind of object being dragged. One class, and the sheet says the rest.</p>
     */
    public static final String TAB_GHOST_CLASS = "tab-ghost";

    private void registerDropHandling() {
        // Over and Drop bubble, so listening on the area alone covers every group inside it. Doing it per
        // group would mean re-attaching a listener on every strip rebuild for no gain.
        events.getGroup(DragEvent.Over.class).connect(event -> {
            DockDragPayload payload = payloadOf(event.getPayload());
            if (payload == null) {
                // Taken only so that the drop can say why nothing opens
                if (resolvedRefusal != null && !event.isDefaultPrevented()) event.preventDefault();
                return;
            }
            // Taken by what is under the pointer, as an editor takes a file with Shift held
            if (event.isDefaultPrevented()) {
                clearPreview();
                return;
            }
            if (!updatePreview(payload, event.getPosition().x(), event.getPosition().y())) {
                clearPreview();
                return;
            }
            // Rejection is the default and is re-read every frame: accepting is calling preventDefault on
            // THIS event, never a latched flag. A latched accept keeps accepting after the pointer has
            // moved somewhere that should refuse.
            event.preventDefault();
            if (previewGroup != null) previewGroup.dropHint(shiftHint(event));
        });

        events.getGroup(DragEvent.Leave.class).attachListener((el, event) -> clearPreview(), false, false);

        events.getGroup(DragEvent.Drop.class).connect(event -> {
            DockDragPayload payload = payloadOf(event.getPayload());
            Runnable refusal = resolvedRefusal;
            resolvedDrag = null;
            resolvedPayload = null;
            resolvedRefusal = null;
            if (refusal != null && !event.isDefaultPrevented()) refusal.run();
            if (payload == null || event.isDefaultPrevented()) {
                clearPreview();
                return;
            }
            if (previewZone == null) {
                clearPreview();
                return;
            }
            DockLeaf target = previewGroup != null ? previewGroup.leaf() : null;
            DockLeaf landed = performDrop(payload, target, previewZone, previewIsOuterEdge, previewTabIndex);
            clearPreview();
            // WHAT AN OPEN DOES BESIDES PLACING A TAB, for anything that did not start as one of ours.
            DockForeignDrop drop = home().foreignDrop;
            if (landed != null && drop != null && TransferData.find(event.getPayload(), DockDragPayload.class) == null) {
                drop.opened(payload.panels());
            }
        });
    }

    /** Over the middle of an editor that can write what is dragged instead of opening it. */
    private String shiftHint(DragEvent.Over event) {
        if (previewZone != DockDropZone.MERGE || previewIsOuterEdge || previewTabIndex >= 0
                || TransferData.find(event.getPayload(), DraggedResources.class) == null
                && TransferData.find(event.getPayload(), TransferFiles.class) == null) return "";
        for (UIElement at = (UIElement) event.getTarget(); at != null; at = at.composedParent()) {
            if (at instanceof TextEditor editor) return editor.isReadOnly() ? "" : "Hold Shift to drop into editor";
        }
        return "";
    }

    /**
     * Works out what a drop here would do, and shows it.
     *
     * @return whether a drop is possible at all
     */
    private boolean updatePreview(DockDragPayload payload, float pointerX, float pointerY) {
        Box areaBox = box();
        if (areaBox == null) return false;
        // Already relative to this area's own origin -- see the note in DockGroup.stripBandContains.
        var localArea = toLocal(pointerX, pointerY);
        float areaX = localArea.x();
        float areaY = localArea.y();

        DockGroup group = groupUnder(pointerX, pointerY);

        // A tab strip beats the outer edge, and the ordering is load-bearing rather than a preference.
        // The topmost group's strip sits INSIDE the area's top edge band, so an edge-first order makes
        // tab reordering impossible in exactly the group people reorder tabs in most. An explicit aim at
        // a strip is unambiguous; an edge band is ambient.
        if (group != null && !payload.isWholeGroup() && group.isOverStrip(pointerX, pointerY)) {
            // NO NO-OP GUARD ANY MORE, and its removal is the other half of the tab leaving the strip.
            //
            // It used to refuse a drop that would land the tab back where it started -- both boundaries
            // of its own cell -- on the grounds that "offering a caret for either is a promise the drop
            // cannot keep". True of a CARET, which says "it will move to here". It is false of a GAP: the
            // gap is where the tab already is, so what it promises is that the tab stays put, which is
            // exactly what the drop then does.
            //
            // Keeping it was actively wrong once the gap opened in the cell the tab left, because a
            // refusal clears the preview: the gap slammed shut the moment the pointer rested over the
            // tab's own home and reopened as soon as it moved a pixel. A no-op drop is now accepted and
            // performs `move(from, from)`, which DockLeaf.move already returns false for.
            setPreview(group, DockDropZone.MERGE, false, group.insertionIndexAt(pointerX, pointerY));
            return true;
        }

        // Otherwise the outer edge wins over the group under the pointer: it is the only way to say
        // "beside ALL of these", and a pointer in the band is always over some group as well, so a
        // group-first order would never reach it.
        DockDropZone outer = DockDropZones.forOuterEdge(areaX, areaY, areaBox.width(), areaBox.height());
        if (outer != null) {
            setPreview(null, outer, true, -1);
            return true;
        }

        if (group == null) return false;

        // Dropping a group into itself or its own descendants would detach the tree from its own root.
        // Asked here, before the overlay is drawn, rather than at drop time — an overlay offering a drop
        // that will be refused is worse than no overlay.
        DockNode dragged = payload.isWholeGroup() ? payload.sourceLeaf() : null;
        if (dragged != null && group.leaf().isUnder(dragged)) return false;
        if (!payload.isWholeGroup() && group.leaf() == payload.sourceLeaf()
                && group.leaf().panelCount() == 1) {
            // The only panel in a strip, dropped back on that strip: nothing to do, and a split would
            // produce an empty pane on one side.
            return false;
        }

        Box groupBox = group.box();
        if (groupBox == null) return false;
        var localGroup = group.toLocal(pointerX, pointerY);
        DockDropZone zone = DockDropZones.forPane(localGroup.x(), localGroup.y(), groupBox.width(), groupBox.height());
        setPreview(group, zone, false, -1);
        return true;
    }

    @Nullable
    private DockGroup groupUnder(float screenX, float screenY) {
        for (DockGroup group : groups.values()) {
            if (group.document() != null && group.containsSurfacePoint(screenX, screenY)) return group;
        }
        return null;
    }

    private void setPreview(@Nullable DockGroup group, DockDropZone zone, boolean outerEdge, int tabIndex) {
        if (previewGroup != null && previewGroup != group) hidePreviewOn(previewGroup);
        previewGroup = group;
        previewZone = zone;
        previewIsOuterEdge = outerEdge;
        previewTabIndex = tabIndex;
        if (group == null) return;
        if (tabIndex >= 0) {
            // A caret between tabs, not a half-pane wash: the two previews answer different questions and
            // showing both at once says the drop will do two things.
            group.hideDropPreview();
            group.showInsertionMarker(tabIndex);
        } else {
            group.hideInsertionMarker();
            group.showDropPreview(zone);
        }
    }

    private void clearPreview() {
        if (previewGroup != null) hidePreviewOn(previewGroup);
        previewGroup = null;
        previewZone = null;
        previewIsOuterEdge = false;
        previewTabIndex = -1;
    }

    private static void hidePreviewOn(DockGroup group) {
        group.hideDropPreview();
        group.hideInsertionMarker();
    }
}
