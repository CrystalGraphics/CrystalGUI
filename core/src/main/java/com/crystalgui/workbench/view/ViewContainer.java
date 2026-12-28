package com.crystalgui.workbench.view;

import com.crystalgui.ui.box.Box;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import javax.annotation.Nullable;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.workbench.toolwindow.ToolWindowCommands;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.dock.panel.ContributedContent;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.display.EmptyState;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.TaffyDisplay;

import java.util.List;

/**
 * A group of views sharing a region — VS Code's {@code ViewContainer}, IntelliJ's {@code ToolWindow} with
 * its {@code ContentManager}.
 *
 * <h3>The distinction that was missing</h3>
 *
 * <p>A region shows a <b>container</b>; a container holds <b>views</b>. Problems is the reference case and
 * it is visible in IntelliJ as one panel with four tabs — {@code File}, {@code Project Errors},
 * {@code Qodana}, {@code Vulnerable Dependencies}. Ours was one flat panel, and the activity bar listed
 * <em>panel types</em>, which is why two tool windows could not share a region and a view could not be
 * moved between them.</p>
 *
 * <h3>No tab strip for a single view</h3>
 *
 * <p>IntelliJ draws none for Project, and a strip that appears when a second view is registered is correct
 * rather than inconsistent — the strip is what lets you choose, so with nothing to choose between it is
 * chrome for its own sake.</p>
 */
public class ViewContainer extends UIElement implements WindowChrome, DataProvider {
    /** A group of views sharing a region. Named by the sheets. */
    public static final Name NAME = Name.of("viewcontainer");

    /** The container a command was invoked in — what the ⋮ menu's View Mode acts on. */
    public static final DataKey<ViewContainer> KEY = DataKey.create("viewContainer", ViewContainer.class);

    /** The title row. WindowChrome can move it into a window's title bar, so rules start from this class. */
    public static final String HEADER_CLASS = "panel-header";
    public static final String TITLE_CLASS = "panel-header-title";
    public static final String HIDE_CLASS = "panel-header-hide";

    /** The right-aligned row holding the title actions, ⋮ and Hide. */
    public static final String TITLE_TRAILING_CLASS = "panel-header-trailing";

    /** The row a {@link TitleActionsContributor}'s buttons go in, before ⋮ and Hide. */
    public static final String TITLE_ACTIONS_CLASS = "panel-header-actions";

    /** The ⋮ button. */
    public static final String OPTIONS_CLASS = "panel-header-options";


    /** What the hide mark says on hover. The same verb {@code WindowFrame}'s minimise performs. */
    public static final String HIDE_TOOLTIP = "Hide";
    public static final String CONTENT_CLASS = "panel-body";

    private final String containerId;
    private final UIElement header = new UIElement();
    private final UIText title = new UIText("");
    private final UIElement content = new UIElement();
    private final TabView tabs = new TabView();
    private final Button hide;
    private final UIElement titleActions = new UIElement();

    /** The right-aligned row: the actions, ⋮ and Hide. @see #captionActions() */
    private final UIElement trailing = new UIElement();
    private final ActionButton options;

    /** The mounted view's rows for the top of the ⋮ menu. @see TitleActionsContributor#optionsMenu */
    @Nullable
    private MenuId viewOptions;

    /** The lone view, or null while there is none or several share the container. */
    @Nullable
    private UIElement mounted;

    /** Fires when the header's hide button is pressed — the region's occupant asking to go away. */
    public final Signal.Action onHideRequested = new Signal.Action();

    public ViewContainer(String containerId, String titleText) {
        super(NAME);
        this.containerId = containerId;
        header.addClass(HEADER_CLASS);
        title.addClass(TITLE_CLASS);
        title.setText(titleText);
        title.setHitTest(false);
        // IT CLAIMS ITS TEXT'S WIDTH, which a UIText does not do by default. It has no Taffy
        // MeasureFunc (see its class note for why), so in a flex ROW it contributes NOTHING to the
        // layout and settles at zero -- while still PAINTING its text, because nothing clips it. The
        // header then put the view's contributed controls at the title's left edge and the two drew on
        // top of each other: "Problems" with a File tab across the middle of it.
        //
        // Not a shrink, which is what it looks like and is what the sheet's `flex-shrink: 0` was added
        // to stop. A box that was never asked for cannot be protected by refusing to shrink it.
        header.append(title);

        // ONE RIGHT-ALIGNED ROW for the view's actions, ⋮ and Hide, so one spacing rule governs every icon on the
        // line and the auto margin that pushes them to the edge lives in one place.
        trailing.addClass(TITLE_TRAILING_CLASS);
        titleActions.addClass(TITLE_ACTIONS_CLASS);
        trailing.append(titleActions);

        // IntelliJ's gear, as ⋮: the view's own options, then View Mode, which every tool window has.
        ToolWindowCommands.register();
        options = ActionButton.menu("Options", this::optionsMenu).icon("crystalgui:actions/more");
        options.setDropdownMark(false);
        options.addClass(OPTIONS_CLASS);
        trailing.append(options);

        // NO GLYPH. The bundled Minecraft font has no U+2715 and it renders as tofu -- the same trap
        // UIText records for U+2026 and ConfiguratorGroup for its chevron. The mark is a real vector icon
        // set in the built-in stylesheet, so a theme can restyle it and no Java names a character.
        hide = new Button("");
        hide.addClass(HIDE_CLASS);
        hide.onPressed.connect(onHideRequested::emit);
        // NAMED, because the mark cannot name itself. It is a single rule -- the same glyph a window
        // caption's minimise draws -- and in a panel header, where there is no caption to place it in
        // the corner every window manager uses, that mark is genuinely ambiguous: collapse, minimise
        // and hide are three different verbs and it looks like all of them.
        // The same wait a window caption's controls take, because this is the SAME verb its minimise
        // performs -- a tool window shows one or the other depending on whether it is docked, and two
        // presentations of one control answering at different speeds reads as a bug in the second.
        Tooltip.attach(hide, HIDE_TOOLTIP).addClass(Tooltip.WAIT_CLASS);
        trailing.append(hide);
        header.append(trailing);
        append(header);

        content.addClass(CONTENT_CLASS);
        append(content);

        // A PRESS ON THE HEADER ACTIVATES THE TOOL WINDOW, as in IntelliJ: the keys go into the view, so its
        // selection shows focused. Title actions are on the header, so pressing one does it too. Bubbling,
        // so it runs after the press has focused whatever it landed on.
        header.events.getGroup(MouseEvent.Down.class).connect(event -> {
            if (event.getButtonId() == CgMouseCodes.LEFT_BUTTON) focusView();
        });

        // ── A TOOL WINDOW TAKES FOCUS WHEN YOU CLICK IT ──────────────────────────────────────────
        //
        // Both references do this, and it is why "the focused region's tab is tinted" works there for
        // every region rather than only the ones that happen to contain something focusable. An empty
        // Inspector was the case that exposed it here: clicking it focused NOTHING -- emitMouseDown
        // blurs before it dispatches, so a press landing on an unfocusable body clears focus outright
        // -- and the container's `:focus-within` was correctly false while the panel looked current.
        //
        // THE POLICY IS NOW THE WHOLE OF IT. There used to be a bubble-phase listener here as well,
        // because click-focus targeted the EXACT element hit and never walked up to a focusable
        // ancestor — so a press on this container's own body focused nothing at all. `emitMouseDown`
        // does that walk now, which is the DOM's own rule, so the press lands here by itself: a click
        // on a tree row focuses the ROW (nearer), and a click on bare panel focuses this.
        //
        // Deleted rather than left as a harmless duplicate, because it had stopped being harmless. It
        // fired on the BUBBLE, i.e. after the target's own handlers, and claimed focus whenever focus
        // was not inside it — which is indistinguishable from "a handler just moved focus somewhere
        // else on purpose". Double-clicking a problem opened the file, put the caret on its line, and
        // then had the focus dragged straight back into the panel: the caret was in the right place
        // and the keyboard was not, which reads as the navigation not having worked at all.
        setFocusPolicy(FocusPolicy.CLICK);
        onConnected(() -> document().scheduler().afterLayout(this, seconds -> fitActions()));
    }

    public String containerId() {
        return containerId;
    }

    public UIElement content() {
        return content;
    }

    public TabView tabs() {
        return tabs;
    }

    /**
     * Shows {@code views}, as tabs when there is more than one.
     *
     * <p>The single-view case puts the element straight into the content area with no strip — see the
     * class note.</p>
     */
    public void setViews(List<ViewContainerRegistry.ViewEntry> views) {
        content.setOnlyChild(null);
        tabs.clearTabs();
        clearContributedHeader();
        options.context(this);
        mounted = null;
        if (views.isEmpty()) return;

        if (views.size() == 1) {
            UIElement only = ContributedContent.hosted(views.get(0).build());
            content.setOnlyChild(only);
            placeEmptyState(content, only);
            mounted = only;
            // ITS CONTROLS GO ON THE TITLE LINE — IntelliJ's tool window title actions. @see
            // HeaderContributor. Only for a lone view: with two sharing a container the header names the
            // container, and one view's controls sitting beside it would look like they governed both.
            if (only instanceof HeaderContributor contributor) {
                contributed = contributor.headerContent();
                if (contributed != null) {
                    // It reads as part of the view it belongs to, so it starts from what the view does
                    if (contributed.cssDefaults() == CssDefaults.INHERITED) {
                        contributed.set(Attribute.CSS_DEFAULTS, only.cssDefaults());
                    }
                    header.insertAt(1, contributed);
                }
            }
            if (only instanceof TitleActionsContributor actions) {
                this.actions = List.copyOf(actions.titleActions());
                for (ActionButton button : this.actions) titleActions.append(button);
                viewOptions = actions.optionsMenu();
            }
            // THE VIEW IS WHAT ITS OPTIONS ARE ABOUT, and it sits inside this container, so View Mode still
            // finds it.
            options.context(only);
            return;
        }
        for (ViewContainerRegistry.ViewEntry view : views) {
            Tab tab = tabs.addTab(view.title());
            UIElement built = ContributedContent.hosted(view.build());
            tab.content().append(built);
            placeEmptyState(tab.content(), built);
        }
        content.setOnlyChild(tabs);
    }

    /** Places the note {@code view} declared, if any, beside it in {@code slot}. @see EmptyState#of */
    private static void placeEmptyState(UIElement slot, UIElement view) {
        EmptyState note = view.get(EmptyState.NOTE);
        if (note != null) note.placeIn(slot);
    }

    /** Takes the previous view's header controls off, so a container that swaps views does not keep them. */
    private void clearContributedHeader() {
        for (ActionButton action : overflow) action.setDisplayed(true);
        overflow = List.of();
        actions = List.of();
        titleActions.removeAll();
        viewOptions = null;
        if (contributed == null) return;
        contributed.removeSelf();
        contributed = null;
    }

    /** The view's actions. An open menu is among {@link #titleActions}'s children too, beside its button. */
    private List<ActionButton> actions = List.of();

    /** The actions the title line has no room for, in order: at the top of the ⋮ menu meanwhile. */
    private List<ActionButton> overflow = List.of();

    /** On the header's buttons while there is no room for even ⋮ beside the title. */
    public static final String CROWDED_STATE = "crowded";

    /** Whether Hide is in the ⋮ menu meanwhile, and whether this panel has it at all. */
    private boolean hideInMenu, hasHide = true;
    private boolean crowded;

    /** After layout: the title stays whole. The last actions go into ⋮ first, then Hide, and then ⋮ goes too. */
    private void fitActions() {
        Box line = header.box(), more = options.box();
        if (line == null || more == null || more.width() <= 0f) return;
        int fit = actions.size();
        boolean menuHide = false, none = false;
        // A window's title bar that holds them has its own room
        if (trailing.parentElement() == header) {
            float gap = header.computedStyle().get(LayoutProperties.COLUMN_GAP).resolveOrZero(line.width());
            float room = line.width() - line.padding().left - line.padding().right - titleWidth() - gap;
            Box beside = contributed == null ? null : contributed.box();
            if (beside != null) room -= beside.width() + gap;
            // They are all as wide as ⋮
            int places = Math.max(0, (int) (room / more.width()));
            int own = hasHide ? 2 : 1;
            none = places == 0;
            menuHide = hasHide && places < own;
            fit = Math.max(0, Math.min(fit, places - own));
        }
        if (actions.size() - fit == overflow.size() && menuHide == hideInMenu && none == crowded) return;
        List<ActionButton> now = List.copyOf(actions.subList(fit, actions.size()));
        boolean hides = menuHide, crowds = none;
        document().scheduler().nextFrame(this, () -> {
            overflow = now;
            hideInMenu = hides;
            crowded = crowds;
            for (ActionButton action : actions) action.setDisplayed(!now.contains(action));
            hide.setDisplayed(!hides);
            trailing.setState(CROWDED_STATE, crowds);
        });
    }

    /** The title whole, not as it is cut. */
    private float titleWidth() {
        return title.measure(new Measurable.Constraints(Float.NaN, Float.NaN, Float.NaN, Float.NaN,
                Measurable.Fit.MAX_CONTENT, Measurable.Fit.MAX_CONTENT)).width();
    }

    /** The ⋮ menu: the actions with no room, the view's options, then the tool window's own. */
    private ContextMenu optionsMenu() {
        ContextMenu menu = ContextMenu.builder();
        for (ActionButton action : overflow) menu.rows(action::addTo);
        if (hideInMenu) menu.rows(rows -> rows.addItem(HIDE_TOOLTIP).attachListener(onHideRequested::emit));
        if (!overflow.isEmpty() || hideInMenu) menu.separator();
        if (viewOptions != null) menu.contributions(viewOptions).separator();
        return menu.contributions(MenuId.TOOL_WINDOW_OPTIONS);
    }

    /**
     * Puts the keyboard in the view: where it already is when that is inside, else the view's
     * {@link FocusableView#focusTarget}, else the first focusable element in it.
     */
    public void focusView() {
        UIDocument window = document();
        if (window == null) return;
        UIElement focused = window.focus().focused();
        for (UIElement at = focused; at != null; at = at.parentElement()) {
            if (at == content) return;
        }
        UIElement target = mounted instanceof FocusableView declared ? declared.focusTarget() : null;
        if (target == null || !window.focus().focusable(target)) target = window.focus().firstFocusableIn(content);
        if (target != null) window.focus().requestPointerFocus(target);
    }

    /** The action buttons on the title line, in order. For a test and for a theme's diagnostics. */
    public List<UIElement> titleActions() {
        return titleActions.children();
    }

    @Override
    public Object getData(DataKey<?> key) {
        return key == KEY ? this : null;
    }

    /** The mounted view's header controls, if it offered any. @see HeaderContributor */
    @Nullable
    private UIElement contributed;

    /**
     * Its header, offered to a window's caption when this container is put in one.
     *
     * <h3>The two-headers problem, one level down from the editor's</h3>
     *
     * <p>A container in a {@code ToolWindowFloat} would otherwise draw its own header immediately below
     * the frame's caption: two title rows, one of them nearly empty, in a panel that is already small.
     * It is the same fault {@code CrystalEditor}'s menu bar had and the same seam fixes it — the header
     * is <b>moved</b> into the caption and moved back when the frame lets go, so there is only ever one
     * of it and every listener on it stays where the user can reach.</p>
     *
     * <p>Offered unconditionally rather than only when floating, because the question a caption asks is
     * <i>"do you have chrome"</i> and the answer does not depend on who is asking. Nothing calls this
     * while the container is in a region — a region is not a caption.</p>
     */
    @Override
    public UIElement captionChrome() {
        return header;
    }

    /**
     * Takes its header and its action row back from a caption that held them, in place. Call it when the window that
     * adopted them lets go, before the container is shown anywhere else; a no-op when they never left.
     */
    public void reclaimChrome() {
        if (header.parentElement() != this) insertAt(0, header);
        header.setState(WindowFrame.ADOPTED_CHROME_STATE, false);
        if (trailing.parentElement() != header) header.append(trailing);
        trailing.setState(WindowFrame.ADOPTED_CHROME_STATE, false);
    }

    /**
     * The view's own controls, for a caption's button strip.
     *
     * <p>In a region they sit at the right of this panel's header; in a frame the whole header is adopted
     * into the caption, where it shrink-wraps to its title — it may not grow, because the emptied label
     * after it is the window's only pointer-transparent element and therefore its entire drag region. So
     * the actions would sit against the title with the caption's width between them and the window
     * buttons. Adopted separately, they land where they belong: immediately left of Dock, pin and
     * minimise.</p>
     *
     * <p>The whole trailing row, not {@link #titleActions} alone: the ⋮ and the hide mark are its
     * siblings, and leaving them behind would split one strip of icons across both ends of the caption.
     * The hide mark is already suppressed while adopted, since the frame draws its own.</p>
     */
    @Override
    public UIElement captionActions() {
        // AND IT STILL ANSWERS TO THIS CONTAINER. An ActionButton resolves its command against the element
        // it is TOLD about, or against itself when nothing named one -- and a view that named nothing was
        // perfectly correct while the button sat in its own header. Adopted into a caption, "itself" climbs
        // into the window frame instead and every action quietly resolved against the wrong subtree: the
        // buttons drew, hovered and pressed, and did nothing. The opener is the engine's own answer to a
        // node lent somewhere it does not belong -- the same reason a popup has one -- so the walk outward
        // steps back in here whatever the row is currently parented to.
        trailing.setOpener(this);
        return trailing;
    }

    /**
     * Hides the header's own ✕ while something else is drawing one.
     *
     * <p>A frame's caption has a close button, so an adopted header's hide button sits four pixels from
     * a button that does the same thing. Suppressed rather than removed: the docked presentation has no
     * close button of its own and must be unchanged, and taking the element out of the tree would mean
     * putting it back on the return trip — one more thing to get wrong for no gain.</p>
     *
     * <p>This is <b>not</b> the "hide yours" antipattern {@code WindowChrome} argues against. That is
     * about hiding a whole bar and leaving its state on an invisible copy; here the bar is the thing
     * being moved, and what is hidden is one redundant control inside it.</p>
     */
    public void setHideButtonVisible(boolean visible) {
        hasHide = visible;
        StyleGroup.inlinePipeline(hide.getStyle().getLayoutGroup(),
                l -> l.display(visible ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
    }
}
