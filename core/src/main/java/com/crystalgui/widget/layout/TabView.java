package com.crystalgui.widget.layout;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.widget.scroll.Scroller;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A tabbed container: a strip of {@link Tab} headers plus a stack of content panes, one visible.
 *
 * <pre>
 * TabView
 * ├── strip : ScrollerView   .tab-strip     Tabs are DIRECT children — no viewport wrapper
 * │   ├── Tab
 * │   └── Tab
 * └── panes : UIElement      .tab-panes
 *     ├── pane               .tab-pane      display: none unless its tab is selected
 *     └── pane
 * </pre>
 *
 * <p>Content goes in through {@link Tab#content()}:</p>
 * <pre>
 * TabView tabs = new TabView();
 * tabs.addTab("Settings").content().append(mySettingsPanel);
 * </pre>
 *
 * <p>Down a side it is a navigation rail (WinUI's {@code NavigationView}, VS Code's sidebar): what sits above and
 * below the tabs stays put while the tabs scroll between them, so the rail never outgrows its window at any zoom.</p>
 * <pre>
 * tabs.setTabSide(TabView.TabSide.LEFT);
 * tabs.header().append(brand);                      // pinned above the tabs
 * tabs.addHeading("World");                         // a label between tabs, never selected
 * tabs.addTab("Entities").setPreIcon(icon);
 * tabs.footer().append(runButton);                  // pinned below
 * </pre>
 *
 * <ul>
 *   <li>{@link #header()} and {@link #footer()} are empty, and take no room, until filled. On a top or bottom strip
 *       they sit above and below the tabs.</li>
 *   <li>A heading scrolls with the tabs; arrow keys pass over it.</li>
 * </ul>
 *
 * <h3>Why it is this flat</h3>
 * <p>LDLib2's equivalent is eight wrapper elements deep before a single tab exists, because its strip
 * is a ScrollerView with a nested viewport and an anonymous throwaway wrapper inside it. Ours is two,
 * because {@link ScrollerView} here puts user content as <em>direct</em> children — scrolling is an
 * element capability, not a box you nest things in. The strip is still a real ScrollerView, so a
 * strip too long for the widget pans on the wheel.</p>
 *
 * <h3>Serialization</h3>
 * <p>The root round-trips through {@code UIDescriptionCodec} — internals are excluded and rebuilt by
 * this constructor — but <b>its tabs and their content do not</b>. A TabView's tabs live in the rail
 * and its panes in the panes container, both of which are internal, so a decoded TabView comes back
 * empty. <b>Fixed in Phase 4 C3</b>: a tab is not scaffolding, it is content that happens to live in
 * an internal container, so {@link #describedChildren()} exposes the tabs and each {@code Tab} exposes
 * its own content. The selection travels as state, applied after the tabs exist.</p>
 */
public class TabView extends UIElement {

    public static final Name NAME = Name.of("tabview");

    public static final State<TabView, Integer> SELECTED =
            State.of("selected", StateTypes.INT, TabView::getSelectedIndex, TabView::selectIndex, -1)
                    .describedAs("The index of the open tab; -1 opens none.");

    /** Which tab is showing. */
    public static final Event<TabView, Integer> SELECTION = Event.<TabView, Integer>of("select", (view, sink) -> view.onTabSelected.connect(tab -> sink.accept(view.getSelectedIndex())));

    /** An index no legal gesture could have produced is pulled back to one that could. */
    int clampTabIndex(@Nullable Integer index) {
        int count = getTabs().size();
        if (index == null || count == 0) return -1;
        return index < 0 ? -1 : Math.min(index, count - 1);
    }

    public static final WidgetContract<TabView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(TabView.class, "tabview")
                    .state(SELECTED)
                    .event(SELECTION)
                    .primary(SELECTED)
                    .build());

    /** Which edge the header strip sits on. */
    public enum TabSide {
        TOP,
        BOTTOM,
        LEFT,
        RIGHT;

        /** True when the strip runs down a side, so tabs stack vertically and arrows are up/down. */
        public boolean isVertical() {
            return this == LEFT || this == RIGHT;
        }
    }

    public static final String STRIP_CLASS = "tab-strip";
    /**
     * On the strip while this view holds no tabs, so a sheet can take the row out of the layout.
     *
     * <p>The strip has a {@code min-height} of its own — one chrome row, so a panel's tabs line up with
     * every other panel's title — and it keeps that height with nothing in it. The result is a blank band
     * between the panel's header hairline and its content's, reading as a second separator with a gap
     * where a control should be. Invisible in dark, where the band is the same colour as everything
     * around it; obvious the moment panels went white.</p>
     *
     * <p>A CLASS from here rather than a rule, because CSS cannot ask "does this element have children" —
     * there is no {@code :empty} in this engine and a count is not something a selector can see.</p>
     */
    public static final String EMPTY_STATE = "empty";
    /** The scrolling rail inside the strip that actually holds the tabs. */
    public static final String RAIL_CLASS = "tab-rail";
    /** The strip's scrollbar — a normal flex item, not an overlay. */
    public static final String STRIP_BAR_CLASS = "tab-indicator";

    /**
     * The fade over each end of the rail, hidden until tabs are scrolled out past it — IntelliJ's tab row, where a
     * clipped tab fades out rather than being sliced. {@link #FADE_START_CLASS} or {@link #FADE_END_CLASS} says
     * which end; the sheet gives it its width and colour, and shows it under {@link #CLIPPED_START_STATE} /
     * {@link #CLIPPED_END_STATE} on the strip. Its opacity is ours: it thins over the last of its own width of scroll.
     */
    public static final String FADE_CLASS = "tab-strip-fade";
    public static final String FADE_START_CLASS = "fade-start";
    public static final String FADE_END_CLASS = "fade-end";
    /** How far a fade reaches over the rail: styles/widgets/tabs.css. */
    private static final float FADE_ROOM = 32f;

    /** On the strip while tabs are scrolled out before the rail's start, or past its end. */
    public static final String CLIPPED_START_STATE = "clipped-start";
    public static final String CLIPPED_END_STATE = "clipped-end";
    public static final String PANES_CLASS = "tab-panes";

    /** One of these is present on the root at all times, so CSS can write
     * {@code tabview:state(left) > .tab-strip}. */
    public static final String TOP_STATE = "top";
    public static final String BOTTOM_STATE = "bottom";
    public static final String LEFT_STATE = "left";
    public static final String RIGHT_STATE = "right";

    /**
     * What the strip does when its tabs do not fit — IntelliJ's "Show tabs in": one row that scrolls, one row whose
     * tabs squeeze, or as many rows as it takes.
     *
     * <pre>{@code
     * tabs.setTabOverflow(TabView.TabOverflow.WRAP);
     * }</pre>
     *
     * <p>A class on the view, {@link #SQUEEZE_STATE} or {@link #WRAP_STATE}, and the sheet does the layout; scrolling
     * is the default and has none.</p>
     */
    public enum TabOverflow {
        SCROLL, SQUEEZE, WRAP
    }

    /** On the view while its tabs squeeze into one row. @see TabOverflow */
    public static final String SQUEEZE_STATE = "squeeze";

    /** On the view while its tabs wrap onto more rows. @see TabOverflow */
    public static final String WRAP_STATE = "wrap";

    /** The actions at the end of the strip — an editor group's ⋮. Empty, and taking no room, until filled. */
    public static final String STRIP_ACTIONS_CLASS = "tab-strip-actions";

    /** What stays put before and after the tabs: a side rail's brand and footer. @see #header() */
    public static final String STRIP_HEADER_CLASS = "tab-strip-header";
    public static final String STRIP_FOOTER_CLASS = "tab-strip-footer";
    /** A label between tabs in the rail. @see #addHeading */
    public static final String HEADING_CLASS = "tab-heading";

    /** Fires whenever the selected tab changes. Carries {@code null} when the last tab is removed. */
    public final Signal.Value<Tab> onTabSelected = new Signal.Value<>();

    private final UIElement strip;
    private final ScrollerView rail;
    private final Scroller bar;
    private final UIElement stripActions = new UIElement();
    private final UIElement stripHeader = new UIElement(), stripFooter = new UIElement();
    private final UIElement fadeStart = stripFade(FADE_START_CLASS);
    private final UIElement fadeEnd = stripFade(FADE_END_CLASS);
    private final UIElement panes;
    private TabOverflow tabOverflow = TabOverflow.SCROLL;
    private final List<Tab> tabs = new ArrayList<>();
    /**
     * A tab that has been selected and not yet scrolled to — see {@link #revealPendingTab}.
     *
     * <p>Held rather than acted on, because selection routinely happens to a tab that has no geometry
     * yet.</p>
     */
    @Nullable
    private Tab pendingReveal;
    /** The rail's length and the tab's, added up, at the last reveal. */
    private float revealedIn;

    /** Guards the two-way sync between {@link #bar} and {@link #rail} from feeding back on itself. */
    private boolean syncingBar = false;

    private Tab selectedTab;
    private TabSide tabSide = TabSide.TOP;

    public TabView() {
        super(NAME);
        refusePublicChildren();
        // The strip is a plain box, NOT the scroll view. It stacks the tab rail and a real scrollbar
        // as ordinary flex items, because ScrollerView's own bars are absolutely positioned and would
        // float on top of the tabs — on a strip barely taller than one tab that eats their bottom
        // edge, and reserving padding to dodge it pushes every tab off the pane and kills the
        // selected tab's seam. A laid-out bar simply takes its own few pixels.
        this.strip = new UIElement();
        this.strip.addClass(STRIP_CLASS);
        // Starts empty, and a TabView built and never filled must not reserve the row either.
        this.strip.setState(EMPTY_STATE, true);
        appendStructural(this.strip);

        // Scrolls, but shows nothing: the visible bar is the sibling below.
        // A PLAIN ScrollerView, and a POST-LAYOUT HOOK rather than the two overrides this replaced.
        //
        // The old engine overrode `setScroll` (to refresh the bar when the rail scrolled) and
        // `onLayoutChanged` (to refresh it when the tabs stopped fitting, which the TabView's own
        // callback never saw, because overflow inside the rail changes nothing about the TabView's
        // geometry). Both are the same question -- "recompute once the geometry has settled" -- and one
        // afterLayout hook answers it for both: it runs every frame, after layout, so a scroll and an
        // overflow change are indistinguishable to it, which is exactly right here.
        this.rail = new ScrollerView();
        this.rail.addClass(RAIL_CLASS);
        this.rail.setScrollbarsVisible(false);
        StyleGroup.defaultPipeline(rail.getStyle().getLayoutGroup(), l -> l.flexGrow(1));
        stripHeader.addClass(STRIP_HEADER_CLASS);
        stripFooter.addClass(STRIP_FOOTER_CLASS);
        this.strip.append(stripHeader);
        this.strip.append(this.rail);
        this.strip.append(stripFooter);

        this.bar = new Scroller();
        this.bar.addClass(STRIP_BAR_CLASS);
        this.bar.attachListener(v -> {
            if (syncingBar) return;
            Box box = rail.box();
            if (box == null) return;
            float left = tabSide.isVertical() ? box.scrollLeft()
                    : box.minScrollLeft() + v * (box.maxScrollLeft() - box.minScrollLeft());
            float top = tabSide.isVertical() ? v * box.maxScrollTop() : box.scrollTop();
            // A DRAG LANDS INSTANTLY, as ScrollerView's own bars do: the rail eases, and the thumb would lag the cursor.
            if (bar.isDragging()) rail.setScrollOffsets(left, top);
            else rail.scrollTo(left, top);
        });
        this.bar.onScrollIntent.connect(f -> {
            // The node's own offsets, not a private "target": a smooth scroll is the node's business
            // now, so where it is heading is what scrollTop()/scrollLeft() already answer.
            Box box = rail.box();
            if (box == null) return;
            if (tabSide.isVertical()) {
                rail.scrollTo(rail.scrollLeft(), rail.scrollTop() + f * contentExtent(box, false));
            } else {
                rail.scrollTo(rail.scrollLeft() + f * contentExtent(box, true), rail.scrollTop());
            }
        });
        // AFTER THE RAIL AND BEFORE THE BAR, so they paint over the tabs and under the bar, which runs the strip's width;
        // they take no clicks, so a tab under one still does.
        this.strip.append(fadeStart);
        this.strip.append(fadeEnd);
        this.strip.append(this.bar);
        // LAST, over the fades: what a tab scrolls under is the fade, and what it never scrolls under is this.
        stripActions.addClass(STRIP_ACTIONS_CLASS);
        this.strip.append(stripActions);

        this.panes = new UIElement();
        this.panes.addClass(PANES_CLASS);
        // flex-grow is not optional here: this engine's FLEX_SHRINK defaults to 0 and MIN_WIDTH to
        // ZERO (both diverge from CSS), so without an explicit grow the panes container would sit at
        // its content size and leave the rest of the TabView empty. The matching zero basis — the other
        // half of the same problem, and the half that was missing — is set per-axis in setTabSide.
        StyleGroup.defaultPipeline(panes.getStyle().getLayoutGroup(), l -> l.flexGrow(1));
        StyleGroup.defaultPipeline(panes.getStyle().getGeneralGroup(), g -> g.overflow(Overflow.HIDDEN));
        appendStructural(this.panes);

        setTabSide(TabSide.TOP);

        // BUBBLE, not target-phase: the focused element is a Tab *child*, so a (false, false)
        // listener on this root would never fire. Shape otherwise copied from SplitView.
        this.events.getGroup(KeyboardEvent.Down.class).connect(event -> {
            if (!isEnabled() || tabs.isEmpty()) return;
            // ...AND ONLY WHILE THE KEYBOARD IS IN THE STRIP, which is the other half of bubbling here:
            // this root holds the PANES too, so a key pressed in a tab's content arrives exactly as one
            // pressed on a tab does. An arrow in the UI builder's design surface switched to the next
            // open file. SplitView is the same shape and has always had its half -- it returns unless a
            // divider is focused.
            if (!keyboardIsInStrip()) return;
            int step;
            switch (event.getKeyCode()) {
                case CgKeyCodes.KEY_LEFT, CgKeyCodes.KEY_RIGHT, CgKeyCodes.KEY_UP, CgKeyCodes.KEY_DOWN ->
                        step = stripStep(event.getKeyCode());
                case CgKeyCodes.KEY_HOME -> {
                    focusAndSelect(tabs.get(0));
                    event.stopPropagation();
                    return;
                }
                case CgKeyCodes.KEY_END -> {
                    focusAndSelect(tabs.get(tabs.size() - 1));
                    event.stopPropagation();
                    return;
                }
                default -> {
                    return;
                }
            }
            if (step == 0) return;   // the strip's cross axis — leave the key for someone else
            int from = selectedTab == null ? -1 : tabs.indexOf(selectedTab);
            int next = Math.max(0, Math.min(tabs.size() - 1, from + step));
            focusAndSelect(tabs.get(next));
            // Consume, so Tab-traversal/activation doesn't also act on a key we handled.
            event.stopPropagation();
        });
    }

    /** Which way an arrow moves along the strip: -1, 1, or 0 for the cross axis. */
    private int stripStep(int key) {
        boolean vertical = tabSide.isVertical();
        return switch (key) {
            case CgKeyCodes.KEY_LEFT -> vertical ? 0 : -1;
            case CgKeyCodes.KEY_RIGHT -> vertical ? 0 : 1;
            case CgKeyCodes.KEY_UP -> vertical ? -1 : 0;
            case CgKeyCodes.KEY_DOWN -> vertical ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    public boolean claimsKey(int key, char typed, int modifiers) {
        boolean ours = isEnabled() && !tabs.isEmpty() && keyboardIsInStrip()
                && (key == CgKeyCodes.KEY_HOME || key == CgKeyCodes.KEY_END || stripStep(key) != 0);
        return ours || super.claimsKey(key, typed, modifiers);
    }

    /**
     * Whether the focus owner is the strip or something inside it.
     *
     * <p>Asked of the focus service rather than of the event's target: the strip and its tabs are
     * structural, so a listener on this host sees a target retargeted to the host itself while slotted
     * content keeps its own identity — two answers that cannot be compared.</p>
     */
    private boolean keyboardIsInStrip() {
        UIDocument window = document();
        if (window == null) return false;
        for (UIElement at = window.focus().focused(); at != null; at = at.composedParent()) {
            if (at == strip) return true;
        }
        return false;
    }

    /** Structure is fixed; content goes into {@link Tab#content()}. */

    /**
     * <b>The four {@code described*} overrides are gone with the machinery behind them.</b>
     *
     * <p>They answered "a tabview's described children are its TABS, and adding one adopts it" — which
     * on this engine is what the light tree says anyway, because the tabs really are children of the
     * strip's rail. What is genuinely lost is the REFUSAL: {@code addDescribedChild} threw on anything
     * that was not a {@code Tab}, and there is nowhere to put that now. See {@link Tab#content()} for
     * the other half and for why this whole area is M6.8's rather than this batch's.</p>
     */

    // ── Tabs ────────────────────────────────────────────────────────────────

    /** Adds a tab at the end. The first tab added becomes the selected one. */
    public Tab addTab(String label) {
        return addTabAt(label, tabs.size());
    }

    public Tab addTabAt(String label, int index) {
        return adoptTabAt(new Tab(label), index);
    }

    /**
     * Takes an existing {@link Tab} and gives it a place — the half {@link #addTabAt} needed to share.
     *
     * <p>Exists for decoding: a described tab arrives already built, with its label and its whole content
     * subtree, so it cannot be created from a string. Everything below this line used to be inside
     * {@code addTabAt}.</p>
     */
    public Tab adoptTabAt(Tab tab, int index) {
        int at = Math.max(0, Math.min(tabs.size(), index));

        // Before the tab now at that index, or last: headings share the rail, so a tab's index is not its place in it
        int railAt = at < tabs.size() ? rail.children().indexOf(tabs.get(at)) : rail.children().size();
        tabs.add(at, tab);
        rail.insertAt(railAt, tab);
        panes.insertAt(at, tab.content());

        // Button already emits onPressed only when the release lands on the press target, and gets
        // Space/Enter for free from UIInputHandler — so this is the whole activation story.
        tab.attachListener(() -> selectTab(tab));

        if (selectedTab == null) selectTab(tab);
        else updateTabStops(); // a fresh Tab arrives tabbable (Button's default) — demote it
        syncStripEmptiness();
        return tab;
    }

    /**
     * Adds a label after the tabs so far: a group's name in a navigation rail. It scrolls with the tabs, is never
     * selected, and arrow keys pass over it.
     */
    public UIElement addHeading(String text) {
        UIElement heading = new UIText(text);
        heading.addClass(HEADING_CLASS);
        rail.append(heading);
        return heading;
    }

    /**
     * Removes a tab and its pane.
     *
     * <p>If it was the selected one, selection moves to the tab that took its place, else to the last
     * tab; removing the only tab leaves nothing selected and emits {@code null}.</p>
     *
     * @return whether the tab belonged to this view
     */
    public boolean removeTab(Tab tab) {
        int index = tabs.indexOf(tab);
        if (index < 0) return false;

        tabs.remove(index);
        rail.remove(tab);
        panes.remove(tab.content());
        // Hands it back as an ordinary tabbable control. It is no longer part of any composite, so
        // leaving it at tabindex="-1" would make a re-used tab silently unreachable by keyboard.
        tab.setTabStop(true);

        if (selectedTab == tab) {
            tab.setSelected(false);
            selectedTab = null;
            if (tabs.isEmpty()) {
                onTabSelected.emit(null);
            } else {
                selectTab(tabs.get(Math.min(index, tabs.size() - 1)));
            }
        } else {
            updateTabStops(); // it may have been holding the no-selection fallback stop
        }
        syncStripEmptiness();
        return true;
    }

    /** Keeps {@link #EMPTY_STATE} in step with the tab count. Called from both mutators, never inferred. */
    private void syncStripEmptiness() {
        strip.setState(EMPTY_STATE, tabs.isEmpty());
    }

    public void clearTabs() {
        for (Tab tab : new ArrayList<>(tabs)) removeTab(tab);
    }

    /**
     * The TABS, never the strip and the panes.
     *
     * <p>Both of those are scaffolding this widget builds in its own constructor, and they are light
     * children because a sheet reaches through them ({@code tabview .tab-strip .tab-rail} — a part
     * under a part, which {@code ::part()} cannot spell), so this widget may not have a shadow tree
     * to make them undescribed for free.</p>
     */
    @Override
    public List<UIElement> describedChildren() {
        return List.copyOf(tabs);
    }

    /**
     * A described tab is PLACED, not appended: its button goes in the rail and its content in the
     * panes, which is what {@link #adoptTabAt} is for and why that method exists at all.
     */
    @Override
    public void adoptDescribedChild(UIElement child) {
        if (!(child instanceof Tab tab)) {
            throw new IllegalArgumentException("a <tabview> holds <tab> children and nothing else; "
                    + "a described " + child.tagName() + " has no place in one");
        }
        adoptTabAt(tab, tabs.size());
    }

    /** The tabs in strip order. Unmodifiable — use {@link #addTab}/{@link #removeTab}. */
    public List<Tab> getTabs() {
        return Collections.unmodifiableList(tabs);
    }

    public Tab getTab(int index) {
        return tabs.get(index);
    }

    public int getTabCount() {
        return tabs.size();
    }

    // ── Selection ───────────────────────────────────────────────────────────

    public Tab getSelectedTab() {
        return selectedTab;
    }

    public int getSelectedIndex() {
        return selectedTab == null ? -1 : tabs.indexOf(selectedTab);
    }

    /** Selects {@code tab}. Ignored if it doesn't belong to this view. Signals only on a real change. */
    public TabView selectTab(Tab tab) {
        if (tab != null && !tabs.contains(tab)) return this;
        if (selectedTab == tab) return this;

        if (selectedTab != null) selectedTab.setSelected(false);
        selectedTab = tab;
        if (selectedTab != null) selectedTab.setSelected(true);
        updateTabStops();
        // SCROLLED TO, not just selected. A strip with more tabs than fit gains a rail, and opening a
        // file then selected a tab nobody could see -- the editor changed and the strip did not move, so
        // it read as the wrong file having opened.
        //
        // Recorded AND attempted: see revealPendingTab.
        //
        // Attempted now because `onLayoutChanged` is not enough on its own -- it fires when the layout
        // CHANGES, and selecting a tab changes colours rather than geometry, so a tab that was already on
        // screen would sit pending forever with no pass coming to spend it. The deferral is for the other
        // case, where the tab was added this instant and a layout pass is already on its way.
        pendingReveal = selectedTab;
        revealPendingTab();

        onTabSelected.emit(selectedTab);
        return this;
    }

    /**
     * Scrolls the selected tab into view, once it has a size to scroll to.
     *
     * <p><b>Deferred, and it has to be.</b> A tab is usually selected the instant it is added — that is
     * what opening a file does — and at that moment it has never been laid out: its width is zero, the
     * rail's content width does not include it, and {@code scrollIntoView} would compute a distance
     * against numbers that are about to change. So the request is recorded and spent on the first layout
     * pass that gives the tab a width.</p>
     *
     * <p>Waiting for a <b>non-zero width</b> rather than for one pass is the difference between working
     * and nearly working. A tab's label is a {@code UIText}, which settles its own size over two or three
     * passes; taking the first pass would scroll to where the tab was before its text was measured, which
     * is short by however much the filename is wide. Leaving the request pending until there is something
     * to measure is self-correcting and costs one field read per layout.</p>
     *
     * <p>Moves the minimum distance and does nothing to a tab already in view, so this is also correct
     * for the ordinary case of clicking a tab that is already on screen.</p>
     *
     * <p><b>Scoped to the RAIL, never {@code Box.scrollIntoView()}.</b> That walks every clipping
     * ancestor to the root, which is the DOM's behaviour and right for focus that lands off-screen —
     * and wrong here. A TabView inside a scrolling page would scroll the PAGE to bring a tab into view,
     * so clicking the last tab in a strip jumped the whole document. What the reveal wants is one
     * container: the rail the tabs are in.</p>
     */
    private void revealPendingTab() {
        Tab wanted = pendingReveal;
        if (wanted == null) return;
        if (wanted.parent() == null) {
            pendingReveal = null;
            return;
        }
        Box wantedBox = wanted.box();
        if (wantedBox == null || !(wantedBox.width() > 0f)) return;
        pendingReveal = null;

        Box railBox = rail.box();
        if (railBox == null) return;
        boolean vertical = tabSide.isVertical();
        // IN THE RAIL'S OWN SPACE, its scroll applied, where the tab's size and the rail's are in the same units -- a
        // world position carries the surface's uiScale, and adding a logical width to one scrolled a tab that was
        // already in full view.
        var origin = Box.originIn(wantedBox, railBox);
        float viewStart = vertical ? railBox.border().top : railBox.border().left;
        float viewLength = vertical ? Math.max(0f, railBox.clientHeight())
                : Math.max(0f, railBox.clientWidth());
        float start = vertical ? origin.y : origin.x;
        float length = vertical ? wantedBox.height() : wantedBox.width();

        // Clear of the fade over each end, except at the rail's own ends, where scrollTo stops and there is none
        float room = Math.max(0f, Math.min(FADE_ROOM, (viewLength - length) / 2f));
        viewStart += room;
        viewLength -= room * 2f;

        float shift = 0f;
        if (start + length > viewStart + viewLength) shift = start + length - viewStart - viewLength;
        // A tab longer than the rail aligns to the rail's START rather than its end, which is what
        // scrollIntoView does and what a reader expects: the beginning of the label is the useful half.
        if (start - shift < viewStart) shift = start - viewStart;
        if (shift == 0f) return;
        if (vertical) rail.scrollTo(rail.scrollLeft(), rail.scrollTop() + shift);
        else rail.scrollTo(rail.scrollLeft() + shift, rail.scrollTop());
    }

    /** Scrolls the selected tab back into view at the next layout, for a strip whose room changed around it. */
    public void revealSelected() {
        pendingReveal = selectedTab;
    }

    public TabView selectIndex(int index) {
        if (index < 0 || index >= tabs.size()) return this;
        return selectTab(tabs.get(index));
    }

    public TabView attachListener(Signal.Value.Listener<Tab> action) {
        onTabSelected.connect(action);
        return this;
    }

    /**
     * Keeps <b>exactly one</b> tab in the Tab sequence — the ARIA APG's roving tabindex, whose point is
     * that a ten-tab strip costs one Tab press to skip rather than ten. The arrow keys
     * ({@link #focusAndSelect}) move within it; Tab enters once and leaves once.
     *
     * <p>The stop follows selection, and falls back to the <b>first</b> tab when nothing is selected —
     * which {@link #selectTab(Tab) selectTab(null)} makes reachable. Without that fallback a deselected
     * strip would have zero tab stops and become entirely unreachable by keyboard, since every tab would
     * be {@code tabindex="-1"}. APG has the same rule for the same reason.</p>
     *
     * <p>Called from every path that changes selection or strip membership. Assigning all N each time is
     * deliberate over tracking the previous holder: {@code setFocusPolicy} already no-ops on an unchanged
     * value, tab counts are single digits, and a missed clear is the one failure mode that produces two
     * stops and silently defeats the whole pattern.</p>
     */
    private void updateTabStops() {
        Tab stop = selectedTab != null ? selectedTab : (tabs.isEmpty() ? null : tabs.get(0));
        for (Tab t : tabs) t.setTabStop(t == stop);
    }

    /** Arrow-key navigation moves focus with the selection, so the next arrow continues from there. */
    private void focusAndSelect(Tab tab) {
        selectTab(tab);
        var window = document();
        if (window != null) window.focus().requestFocus(tab);
    }

    // ── Layout ──────────────────────────────────────────────────────────────

    public TabSide getTabSide() {
        return tabSide;
    }

    /** @see TabOverflow */
    public TabView setTabOverflow(TabOverflow overflow) {
        this.tabOverflow = overflow == null ? TabOverflow.SCROLL : overflow;
        setState(SQUEEZE_STATE, tabOverflow == TabOverflow.SQUEEZE);
        setState(WRAP_STATE, tabOverflow == TabOverflow.WRAP);
        // THE TABS LAY OUT IN THE RAIL'S WIDTH to squeeze or wrap -- a scroller otherwise lets its row grow past it.
        rail.setFitsMainAxis(tabOverflow != TabOverflow.SCROLL);
        // A STRIP THAT DOES NOT SCROLL STARTS AT ITS START, or one scrolled before stays shifted.
        if (tabOverflow != TabOverflow.SCROLL) rail.scrollTo(0f, 0f);
        return this;
    }

    public TabOverflow tabOverflow() {
        return tabOverflow;
    }

    /**
     * Where controls at the end of the strip go — beside the tabs, never scrolled under them. The sheet places it;
     * a strip that fills it reserves its width (an editor group's does).
     */
    public UIElement stripActions() {
        return stripActions;
    }

    /** What stays put before the tabs, above them. Empty, taking no room, until filled. */
    public UIElement header() {
        return stripHeader;
    }

    /** What stays put after the tabs, below them. Empty, taking no room, until filled. */
    public UIElement footer() {
        return stripFooter;
    }

    /**
     * Moves the header strip to an edge.
     *
     * <p>Two style writes, exactly as {@code SplitView.setOrientation} does. DOM order stays
     * strip-then-panes; the {@code _REVERSE} directions are what put the strip visually last for
     * {@code BOTTOM}/{@code RIGHT}, so tab order and paint order never diverge from the tree.</p>
     */
    public TabView setTabSide(TabSide side) {
        this.tabSide = side == null ? TabSide.TOP : side;

        FlexDirection rootDirection = switch (this.tabSide) {
            case TOP -> FlexDirection.COLUMN;
            case BOTTOM -> FlexDirection.COLUMN_REVERSE;
            case LEFT -> FlexDirection.ROW;
            case RIGHT -> FlexDirection.ROW_REVERSE;
        };
        boolean vertical = this.tabSide.isVertical();
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(), l -> l.display(TaffyDisplay.FLEX).flexDirection(rootDirection));
        // The strip stacks rail-then-bar ACROSS the tabs' own axis: a row of tabs gets the bar
        // beneath it, a column of tabs gets it alongside. So the strip's direction is the opposite
        // of the rail's.
        // A SIDE RAIL'S STRIP IS A COLUMN of header, rail and footer, its bar laid over the rail's edge (the sheet's); a
        // top strip stacks rail-then-bar down, as before. The rail fills what the slots leave, and scrolls past it.
        StyleGroup.defaultPipeline(strip.getStyle().getLayoutGroup(), l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.COLUMN));
        StyleGroup.defaultPipeline(rail.getStyle().getLayoutGroup(), l -> {
            l.flexDirection(vertical ? FlexDirection.COLUMN : FlexDirection.ROW);
            if (vertical) l.height(0);
            else l.heightAuto();
        });
        // A ZERO flex basis on the panes' MAIN axis, and it is not cosmetic.
        //
        // flex-grow alone is not enough, because flex-shrink is 0 here: with an `auto` basis the panes
        // container's basis IS its content size, so it can grow but never shrink, and a TabView narrower
        // (or shorter) than its widest page silently overflows its own parent. The panes background
        // stretches with it, so the overhang is visible as a pane spilling past the frame around it —
        // and only at small window sizes, because at large ones there is room to spare.
        //
        // Zero basis plus grow is the flexbox idiom: take no space of your own, then fill exactly what is
        // left. Both axes are written every time rather than only the main one, because switching sides
        // has to CLEAR the basis the previous side set — a leftover `width: 0` on a TOP strip would
        // collapse the panes to nothing.
        StyleGroup.defaultPipeline(panes.getStyle().getLayoutGroup(), l -> {
            if (vertical) l.width(0).heightAuto();
            else l.widthAuto().height(0);
        });
        bar.setOrientation(vertical ? Scroller.Orientation.VERTICAL : Scroller.Orientation.HORIZONTAL);
        refreshStripBar();

        setState(TOP_STATE, tabSide == TabSide.TOP);
        setState(BOTTOM_STATE, tabSide == TabSide.BOTTOM);
        setState(LEFT_STATE, tabSide == TabSide.LEFT);
        setState(RIGHT_STATE, tabSide == TabSide.RIGHT);
        return this;
    }

    /** The header strip — the box holding {@link #rail()} and {@link #bar()}. */
    public UIElement strip() {
        return strip;
    }

    /** The scrolling rail that actually holds the tabs. */
    public ScrollerView rail() {
        return rail;
    }

    /** The strip's scrollbar. Laid out as a normal flex item, and hidden when nothing overflows. */
    public Scroller bar() {
        return bar;
    }

    /**
     * The bar is derived from measured sizes, so it is recomputed after every layout.
     *
     * <p>A standing post-layout hook rather than an {@code onLayoutChanged} override, which this
     * engine has no counterpart for: layout is one pass with no feedback into it, and anything that
     * READS a measured box goes after it. Owned by this node, so it is dropped when the view leaves
     * the tree.</p>
     */
    @Override
    protected void connected() {
        document().scheduler().afterLayout(this, delta -> {
            refreshStripBar();
            // Another width, as when a panel beside it opens, or a longer name: the open tab stays in view
            Box strip = rail.box();
            Box open = selectedTab == null ? null : selectedTab.box();
            float room = strip == null || open == null ? 0f : tabSide.isVertical()
                    ? strip.clientHeight() + open.height() : strip.clientWidth() + open.width();
            if (room != revealedIn) {
                revealedIn = room;
                revealSelected();
            }
            revealPendingTab();
        });
    }

    /**
     * How far the rail's content extends on one axis.
     *
     * <p>{@code getScrollWidth()}/{@code getScrollHeight()} were the old engine's spelling and have no
     * counterpart: {@link UIElement#scrollExtent} looks like one and is not — it answers {@code -1} unless
     * a VIRTUALISED view overrides it, which a tab rail is not. The client box plus what is left to
     * scroll is the same number by definition, and it needs no new API.</p>
     */
    private static float contentExtent(@Nullable Box box, boolean horizontal) {
        if (box == null) return 0f;
        return horizontal
                ? box.clientWidth() + box.maxScrollLeft() - box.minScrollLeft()
                : box.clientHeight() + box.maxScrollTop();
    }

    /**
     * Points the bar at the rail's current scroll state, and hides it when there is nothing to
     * scroll — {@code overflow: auto} semantics, done by hand because the bar is ours rather than
     * ScrollerView's.
     */
    private void refreshStripBar() {
        if (syncingBar) return;
        syncingBar = true;
        try {
            // NO BOX MEANS NOTHING TO SAY, which is not the same as a zero box. A rail has one only
            // while it is connected, unfrozen and displayed -- and a TabView built by the registry's
            // factory has never been laid out at all, which is how this was found: constructing one
            // reached here through the constructor and dereferenced null.
            Box railBox = rail.box();
            if (railBox == null) return;
            boolean vertical = tabSide.isVertical();
            if (vertical) placeOverRail(railBox);
            float max = vertical ? railBox.maxScrollTop() : railBox.maxScrollLeft() - railBox.minScrollLeft();
            float content = contentExtent(railBox, !vertical);
            float client = vertical ? railBox.clientHeight() : railBox.clientWidth();

            // ONLY A SCROLLING STRIP HAS A BAR. Squeezed tabs at their minimum still overflow a little, and a bar that came
            // and went with it flickered as the group was resized.
            boolean scrolls = max > 0f && tabOverflow == TabOverflow.SCROLL;
            StyleGroup.inlinePipeline(bar.getStyle().getLayoutGroup(),
                    l -> l.display(scrolls ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
            float scrolled = vertical ? rail.scrollTop() : rail.scrollLeft() - railBox.minScrollLeft();
            // HALF A PIXEL OF SLACK, or a rail scrolled to its end by a fractional amount keeps its fade.
            strip.setState(CLIPPED_START_STATE, max > 0f && scrolled > 0.5f);
            strip.setState(CLIPPED_END_STATE, max > 0f && scrolled < max - 0.5f);
            if (max <= 0f) return;
            fadeByDistance(fadeStart, scrolled, vertical);
            fadeByDistance(fadeEnd, max - scrolled, vertical);

            bar.setVisibleRatio(content <= 0f ? 1f : client / content);
            bar.setStepFraction(content <= 0f ? 0f : LINE_PX / content);
            bar.setValue((vertical ? rail.scrollTop() : rail.scrollLeft()) / max);
        } finally {
            syncingBar = false;
        }
    }

    /** A side rail's bar and fades span the rail alone, not the header and footer pinned around it. */
    private void placeOverRail(Box railBox) {
        Box header = stripHeader.box(), footer = stripFooter.box();
        float top = header == null ? 0f : header.height();
        float bottom = footer == null ? 0f : footer.height();
        if (top == placedTop && bottom == placedBottom) return;
        placedTop = top;
        placedBottom = bottom;
        StyleGroup.inlinePipeline(bar.getStyle().getLayoutGroup(), l -> l.top(top).bottom(bottom));
        StyleGroup.inlinePipeline(fadeStart.getStyle().getLayoutGroup(), l -> l.top(top));
        StyleGroup.inlinePipeline(fadeEnd.getStyle().getLayoutGroup(), l -> l.bottom(bottom));
    }

    private float placedTop = -1f, placedBottom = -1f;

    private static UIElement stripFade(String end) {
        UIElement fade = new UIElement();
        fade.addClass(FADE_CLASS);
        fade.addClass(end);
        fade.setHitTest(false);
        return fade;
    }

    /**
     * Android's fading edge: full strength while at least the fade's own length is left to scroll past its end, thinning
     * to nothing over the last of it, so the fade leaves with the tab it covers instead of vanishing when the rail stops.
     */
    private static void fadeByDistance(UIElement fade, float remaining, boolean vertical) {
        Box box = fade.box();
        float length = box == null ? 0f : vertical ? box.height() : box.width();
        float strength = length <= 0f ? 1f : Math.min(1f, remaining / length);
        StyleGroup.inlinePipeline(fade.getStyle().getGeneralGroup(), g -> g.opacity(strength));
    }

    /** Adds or removes {@code name} only when that changes something, since this runs every frame. */
    /** One "line" of travel for a bar step — matches ScrollerView's own constant. */
    private static final float LINE_PX = 80f;

    /** The container holding every pane. Panes themselves come from {@link Tab#content()}. */
    public UIElement panes() {
        return panes;
    }

    /** A TabView's structure is fixed: {@link #addTab} and {@code Tab.content()} are the way in. */
    @Override
    public boolean acceptsPublicChildren() {
        return false;
    }

}
