package com.crystalgui.workbench.stripe;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.ui.service.FrameScheduler;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.keymap.KeyChord;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.DragPreview;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.region.RegionDropOverlay;
import com.crystalgui.workbench.region.RegionDropZones;
import com.crystalgui.workbench.toolwindow.ToolWindowManager;
import com.crystalgui.workbench.view.ViewContainer;
import com.crystalgui.workbench.view.ViewContainerRegistry;
import org.joml.Vector2f;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.dnd.InsertionMarker;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.MenuBuilder;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.dock.DockArea;
import com.crystalgui.workbench.dock.panel.DockPanelDescriptor;
import com.crystalgui.workbench.dock.panel.DockPanelRegistry;
import com.crystalgui.workbench.region.DockRegion;
import com.crystalgui.workbench.region.RegionSide;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.Input;


import javax.annotation.Nullable;

import java.util.Comparator;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One of the two rails of tool-window buttons — IntelliJ's tool window stripe, VS Code's Activity Bar.
 *
 * <h3>Two of these, and the rail is derived</h3>
 *
 * <p>A workbench mounts a {@link StripeRail#LEFT} and a {@link StripeRail#RIGHT}, and neither owns a list.
 * Each asks, for every singleton panel type, whether {@code StripeRail.of(region, side)} names it — so a
 * button appears on the correct rail by <em>being asked again</em> rather than by being moved, and the two
 * rails cannot disagree about which of them holds a type. See {@link StripeRail} for the 2x2 and for why
 * placement is the primitive end of it.</p>
 *
 * <h3>What it is a view of</h3>
 *
 * <p>One button per <b>singleton</b> panel type — which is to say per container, since a tool window that
 * registered no views is a container holding itself ({@link ViewContainerRegistry}). That filter is stated
 * on the type: {@link DockPanelDescriptor#isSingleton()} distinguishes "one instance, hidden and reshown"
 * from "a document, of which there are many". Documents never appear on a rail in either editor — they live
 * in the editor area and are reached by opening a file — so a rail listing them would grow without bound and
 * duplicate the tab strip.</p>
 *
 * <h3>Every button runs a command</h3>
 *
 * <p>The rail holds no toggling logic of its own: a click runs {@code view.<typeId>} through the
 * {@link Commands}, which is the same command a keybinding or a menu item would run. This is
 * VS Code's arrangement exactly — the Activity Bar item for the Explorer and {@code Ctrl+Shift+E} both
 * invoke {@code workbench.view.explorer} — and it is the difference between a bar that <em>presents</em> a
 * capability and one that is a second, subtly different way to reach it. The second kind is where "the
 * button works but the shortcut doesn't" comes from.</p>
 *
 * <h3>State is announced, not polled</h3>
 *
 * <p>A button is {@code :checked} while its panel is open. That fact lives in the layout, which changes for
 * reasons a rail cannot see — a panel closed from its own header, a session restored, a container moved.
 * {@code DockArea.onDidChangeLayout} and {@link ToolWindowManager#onDidChangePlacement} are the two
 * announcements; this class used to poll all of it every frame, on the argument that the walk was cheap.
 * The cheapness argument was true and beside the point — the reason to stop polling is not cost but that a
 * frame is the wrong thing to be listening to.</p>
 *
 * <h3>Deliberately not here yet</h3>
 *
 * <p>Overflow into a {@code …} menu, reordering within a group, right-click hide, and {@code Alt+1..9}. All
 * are real parts of both originals and none changes the shape above.</p>
 */
public class StripeView extends UIElement {
    /** One rail of tool-window buttons. */
    public static final Name NAME = Name.of("activitybar");





    /**
     * The badge's part name — what a sheet addresses it by.
     *
     * <p>It lives in the Button's shadow tree, so a descendant selector from {@code activitybar}
     * reaches nothing; the class beside it is kept only so both engines' sheets can share a name while
     * both run.</p>
     */
    public static final String BADGE_PART = "badge";

    /**
     * On the badge while it is a dot rather than a count — {@link ViewContainerRegistry#DOT}.
     *
     * <p>A class, so the dot's glyph and its position over the icon are the sheet's business. IntelliJ
     * draws it in the icon's top-right corner, which is a placement decision and not something to hard-code
     * beside the text it replaces.</p>
     */
    public static final String DOT_STATE = "dot";

    /** One tool-window button. */
    public static final String ITEM_CLASS = "activity-bar-item";
    /** On the rail button whose panel currently owns the focus — at most one at a time, and none at
     * all while the editor is focused, since the editor region has no rail button. */
    public static final String PANEL_FOCUSED_STATE = "panel-focused";

    /**
     * The stretch between the two groups, which is what pushes the bottom one to the foot of the rail.
     *
     * <h3>A spacer, after two goes at an auto margin</h3>
     *
     * <p>{@code margin-top: auto} is the obvious spelling and it is a trap here, because auto margins
     * <b>share</b> the free space with every other auto margin in the container. On the whole bottom group
     * it spread the group evenly down the rail; moved to just the first button it was correct until the
     * insertion gap could also lead that group, at which point two of them split the space and the rail
     * came apart in three places.</p>
     *
     * <p>One element that is always present and always between the groups cannot do any of that. Nothing
     * has to work out which button leads, so nothing can get it wrong while a drag is rearranging them.</p>
     */
    public static final String SPACER_CLASS = "activity-bar-spacer";

    /**
     * The rule between an anchor's two halves — IntelliJ's {@code StripeButtonSeparator}.
     *
     * <p>Not decoration. A rail's top group shows {@code PRIMARY} and {@code SECONDARY} as two contiguous
     * runs in one stripe, and a reorder only means something <em>inside</em> one of them — so without a
     * visible boundary the rail is five buttons you cannot freely rearrange, with no way to tell which
     * four are actually a list. That reads as a broken drag, and was reported as one: dragging the fourth
     * button below the fifth is impossible when the fifth is in the other half, and starts working the
     * moment the fifth is dragged across into the same one.</p>
     *
     * <p>Shown only when both halves have something in them, since a rule above or below nothing is a
     * boundary between one thing and no things.</p>
     */
    public static final String SEPARATOR_CLASS = "activity-bar-separator";

    /**
     * The tool window a rail button stands for — what its context menu's commands resolve against.
     *
     * <p>Provided by the button itself, so a press anywhere inside one (the badge, the glyph) answers it:
     * {@code DataContext} walks outward and stops at the first provider, which is the button.</p>
     */
    public static final DataKey<String> BUTTON_TYPE = DataKey.create("stripeButton", String.class);

    /** On the rail while it labels its buttons. @see ToolWindowManager#isShowingNames() */
    public static final String NAMES_STATE = "with-names";

    /** The ⋯ button that lists what has been hidden. @see #more */
    public static final String MORE_CLASS = "activity-bar-more";

    /** What ⋯ says on hover — IntelliJ's wording. */
    private static final String MORE_TOOLTIP = "More tool windows";

    /**
     * On ⋯ while its menu is up.
     *
     * <p>A button that opened something stays lit until it closes — otherwise the menu is on screen with
     * nothing saying what put it there, and the pointer moving off the button makes it look dismissed. It
     * is the same affordance {@code :checked} gives a rail button whose panel is open, said as a class
     * because the menu's lifetime is not a cascade state.</p>
     */
    public static final String MORE_OPEN_STATE = "menu-open";

    /** Command ids are {@code view.} plus the panel type — {@code view.project}, {@code view.problems}. */
    public static final String COMMAND_PREFIX = "view.";

    /**
     * How far a tooltip sits off the rail, in logical pixels.
     *
     * <p>In Java rather than CSS because it is an argument to placement, not a box property — nothing in
     * the cascade positions a promoted popup, and {@code AnchoredPlacement} is deliberately the only thing
     * that writes {@code left}/{@code top} on one.</p>
     */
    private static final float TOOLTIP_GAP = 4f;

    private final Workbench workbench;
    private final StripeRail rail;

    /** Panel type → its button, for the types this rail currently owns. */
    private final Map<String, ItemButton> buttons = new LinkedHashMap<>();

    /** The stretch that pushes the bottom group to the foot of the rail. @see #SPACER_CLASS */
    private final UIElement spacer = new UIElement();

    /** The rule between the anchor's two halves. @see #SEPARATOR_CLASS */
    private final UIElement separator = new UIElement();

    /**
     * <b>More tool windows</b> — IntelliJ's ⋯, listing every tool window whose button has been hidden.
     *
     * <p>On the LEFT rail alone: the list is the whole workbench's, so a second copy on the right would be
     * a second door to one room. Picking a row opens that tool window, and opening is what brings its
     * button back ({@code ToolWindowManager.showPanel}) — IntelliJ words that as a property of opening
     * rather than of this menu, which is the reading that also covers a shortcut and the palette.</p>
     */
    private final Button more = new Button("");

    /** The ⋯ menu while it is up, so a second press closes what the first opened. @see #openMore */
    private final List<Menu> moreLive = new ArrayList<>();

    /** The gap a drag opens where the button would land. @see InsertionMarker */
    private final InsertionMarker insertion =
            new InsertionMarker(InsertionMarker.Axis.VERTICAL).mode(InsertionMarker.Mode.IN_FLOW);

    /** What follows the cursor while a tool window is being moved; its label says where a drop would put it. */
    private DragPreview dragPreview = DragPreview.of("");

    /** The type currently in flight from this rail, so it can be left out of its own drop list. */
    @Nullable
    private String dragging;

    /**
     * Set while a press turned into a drag, so the release does not also toggle the panel.
     *
     * <p>A stripe button is both a control and a handle, and the release ends both gestures — so without
     * this, dragging a tool window to another rail also <em>opened</em> it, which is not what either
     * reference does and not what the gesture meant.</p>
     *
     * <p>A latch rather than a test of {@link #dragging}, deliberately: whether the click arrives before or
     * after the controller clears the drag is an ordering detail of the input handler, and a guard that
     * depends on it is a guard that breaks when that ordering is tuned. Armed when the drag activates,
     * disarmed by the release it suppresses, and reset by the next press.</p>
     */
    private boolean suppressActivation;

    // ── Subscriptions and deferred work ─────────────────────────────────────────────────────────

    @Nullable
    /** The window-registry commands this rail put there, so {@link #dispose()} can take them back. */
    private final java.util.List<String> registered = new java.util.ArrayList<>();

    private Connection panelSubscription;

    @Nullable
    private Connection badgeSubscription;

    @Nullable
    private Connection placementSubscription;

    /** @see ToolWindowManager#isShowingNames() */
    @Nullable
    private Connection namesSubscription;
    private Connection focusSubscription;

    /** The registry a deferred sync runs against. @see #requestSync */
    @Nullable
    private Commands commands;

    private boolean pendingSync;

    public StripeView(Workbench workbench, StripeRail rail) {
        super(NAME);
        this.workbench = workbench;
        this.rail = rail;
        setState(rail.name().toLowerCase(Locale.ROOT), true);
        insertion.parkIn(this);
        spacer.addClass(SPACER_CLASS);
        spacer.setHitTest(false);
        append(spacer);
        separator.addClass(SEPARATOR_CLASS);
        separator.setHitTest(false);
        append(separator);
        StripeCommands.register();
        more.addClass(MORE_CLASS);
        more.setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        applyIcon(more, "crystalgui:actions/more");
        more.setDisplayed(false);
        more.attachListener(this::openMore);
        Tooltip.attach(more, MORE_TOOLTIP)
                .setSide(rail == StripeRail.RIGHT ? AnchoredPlacement.Side.LEFT
                                                  : AnchoredPlacement.Side.RIGHT)
                .setGap(TOOLTIP_GAP);
        append(more);
        onConnected(() -> document().scheduler().afterLayout(this, seconds -> fit()));
        // ON THE RAIL, so it opens on the blank space below the buttons as well as on one -- "right-click a
        // tool window bar" is how IntelliJ words the gesture, and Show Tool Window Names is the bar's
        // setting rather than any button's. The builder is handed whatever was pressed, so a press ON a
        // button gets the fuller menu.
        ContextMenu.attach(this, Commands.process(), this::contextMenuFor);
        // NO DROP TARGET HERE. It used to accept drops on the rail itself, which meant landing a drag on a
        // twenty-pixel stripe -- aiming at the control rather than at the place. The whole workbench is
        // the target now; see RegionDropOverlay.
    }

    public StripeRail rail() {
        return rail;
    }

    /**
     * Drops down ⋯, or closes it.
     *
     * <p><b>Against the WINDOW's registry</b>, never the global one: a rail's per-window commands are
     * registered there on purpose — a second workbench sharing one global command would toggle a panel in
     * a window nobody is looking at — and {@code ActionButton} fixes its registry at construction, which
     * is why this is a plain button presenting its own menu.</p>
     */
    private void openMore() {
        UIDocument window = document();
        if (window == null || commands == null) return;
        // A SECOND PRESS CLOSES what the first opened: this button is the menu's invoker, so light dismiss
        // leaves the menu to it. ActionButton does exactly this.
        if (!moreLive.isEmpty()) {
            more.setState(MORE_OPEN_STATE, false);
            MenuBuilder.discard(moreLive);
            return;
        }
        Menu built = moreMenu();
        if (built.getItemCount() == 0) return;
        UIElement before = window.focus().focused();
        moreLive.addAll(MenuBuilder.present(built, more, window));
        more.setState(MORE_OPEN_STATE, true);
        built.onClosed.connect(() -> {
            more.setState(MORE_OPEN_STATE, false);
            MenuBuilder.discard(moreLive);
            // THE KEYS GO BACK where they were: the menu took them for its rows, and a detached row is
            // nowhere a keymap can resolve from. ActionButton and ContextMenu.attach both do this.
            if (before != null && before.document() != null && window.focus().focusable(before)) {
                window.focus().requestPointerFocus(before);
            }
        });
        // AND OPEN IT. `present` only APPENDS the chain to the overlay host -- a Menu is a Popover and
        // starts closed, so without this the rows existed, were parented and were laid out off-screen,
        // and the press looked like it had done nothing at all.
        built.showFor(more, more);
    }

    /**
     * What ⋯ drops down: every tool window whose button is hidden, named and iconed as the rail would
     * draw it.
     *
     * <p><b>Built from the DESCRIPTORS, not from the commands.</b> A command row takes its label and its
     * icon from the {@code Command}, and the rail's per-window commands carry neither — they are
     * {@code view.<typeId>} with a title and nothing else, so the menu came out as a column of raw ids
     * with no glyphs. The descriptor is where a tool window's name and icon actually live, and it is what
     * the rail reads to draw the button this row stands in for.</p>
     *
     * <p>The accelerator still comes from the keymap, so a row names the same chord the button's tooltip
     * does.</p>
     */
    private Menu moreMenu() {
        Menu menu = new Menu();
        ToolWindowManager toolWindows = workbench.toolWindowManager();
        for (ItemButton button : buttons.values()) {
            if (!overflow.contains(button.typeId)) continue;
            DockPanelDescriptor descriptor = toolWindows.descriptorOf(button.typeId);
            if (descriptor == null) continue;
            MenuItem item = menu.addItem(descriptor.title());
            item.setIcon(descriptor.icon(), null);
            KeyChord chord = Keymap.acceleratorFor(this, commandIdFor(button.typeId));
            if (chord != null) item.setAccelerator(chord.toString());
            item.attachListener(() -> toolWindows.togglePanel(button.typeId));
        }
        if (rail != StripeRail.LEFT) return menu;
        for (String typeId : toolWindows.hidden()) {
            DockPanelDescriptor descriptor = toolWindows.descriptorOf(typeId);
            if (descriptor == null) continue;
            MenuItem item = menu.addItem(descriptor.title());
            item.setIcon(descriptor.icon(), null);
            KeyChord chord = Keymap.acceleratorFor(this, commandIdFor(typeId));
            if (chord != null) item.setAccelerator(chord.toString());
            // OPENING IS WHAT RESTORES IT -- showPanel puts the button back, which is IntelliJ's rule
            // stated where it belongs rather than here. @see ToolWindowManager#showPanel
            item.attachListener(() -> toolWindows.showPanel(typeId));
        }
        return menu;
    }

    /**
     * The bar's context menu — the fuller one on a button, the bar's own setting anywhere else.
     *
     * <p>{@code Move to} lists every slot rather than only the other three: the one it is already in comes
     * back checked, which is how a menu says where you are as well as where you could go.</p>
     */
    private ContextMenu contextMenuFor(UIElement pressed) {
        if (buttonOf(pressed) == null) return ContextMenu.builder().item(StripeCommands.SHOW_NAMES);
        return ContextMenu.builder()
                .item(StripeCommands.HIDE)
                .submenu("Move to", move -> {
                    for (DockRegion region : StripeCommands.REGIONS) {
                        for (RegionSide side : RegionSide.values()) {
                            move.item(StripeCommands.moveTo(region, side));
                        }
                    }
                })
                .separator()
                .item(StripeCommands.SHOW_NAMES);
    }

    /** The rail button {@code pressed} is in, or null for the bar itself. */
    @Nullable
    private ItemButton buttonOf(@Nullable UIElement pressed) {
        for (UIElement walk = pressed; walk != null && walk != this; walk = walk.parentElement()) {
            if (walk instanceof ItemButton button) return button;
        }
        return null;
    }

    /** The rail builds its own buttons; it holds nothing a caller puts there. */

    public static String commandIdFor(String typeId) {
        return COMMAND_PREFIX + typeId;
    }

    /**
     * The {@code :checked} half. Subscribable immediately — it needs no window and no registry.
     *
     * <p>{@code :checked} <b>is</b> "is this panel open", which is derived from the layout, so it moves
     * exactly when the layout does and only a structural change can move it.</p>
     */
    public void listenToLayout(DockArea dock) {
        dock.onDidChangeLayout.connect(this::refresh);
    }

    /**
     * Follows a live drag: the gap this rail opens, and — if the drag started here — its ghost's label.
     *
     * <p>Subscribed rather than driven, which is the half of this that used to be the other way round.
     * {@link RegionDropOverlay} resolves which slot the pointer means, because it is the one thing that
     * can; what a rail <em>does</em> about that is the rail's own business, and it owns both the parts
     * involved. It used to be reached into for them.</p>
     */
    public void listenToDrag(RegionDropOverlay overlay) {
        overlay.onDidChangeAim.connect(this::onAim);
    }

    /**
     * Applies an aim to this rail's own parts.
     *
     * <p><b>The ghost is only this rail's business while {@code dragging} is set</b>, which is true on
     * exactly one rail: the one the drag started from, which is the one holding the ghost. That test
     * replaced asking the drag controller which element the live ghost happened to be — a question with a
     * correct answer and no owner.</p>
     */
    /** What the ghost says anywhere a region would not take the drop. Beside RegionDropZones' labels. */
    private static final String FLOAT_LABEL = "Float";

    /**
     * Floats {@code typeId} at the pointer, which is where the drag was let go.
     *
     * <p><b>The position is converted into the owning window's local space</b>, because that is what a
     * floated frame's {@code left}/{@code top} mean — it is parented into that window's overlay slot,
     * whose origin is the window's own. Two ways to get this wrong and both place the frame neatly
     * somewhere else: the pointer position is <em>raw surface pixels</em>, so using it directly is out
     * by {@code uiScale}; and a drag callback's own coordinates have already been converted against the
     * drag SOURCE — the rail button — so they are in that element's local space rather than this one's.
     * </p>
     *
     * <p>With no owning frame — a bare {@code UIDocument} with nothing open on its desktop — the float
     * becomes top-level and its insets are the desktop's, so the root is the right space. A legitimate
     * host rather than a fallback: refusing there would make the gesture work in the application and
     * not in a test.</p>
     */
    private void tearOut(String typeId) {
        UIDocument window = document();
        if (window == null) return;
        ReadOnlyVec2f pointer = window.input().pointer();
        UIElement space = window.focus().scopeOf(this);
        if (space == null) space = window;
        Vector2f local = space.toLocal(pointer.x(), pointer.y());
        workbench.toolWindowManager().floatPanelUnder(typeId, local.x(), local.y());
    }

    private void onAim(RegionDropOverlay.Aim aim) {
        if (dragging != null) {
            // NO SLOT MEANS FLOAT, everywhere. It used to mean "say nothing", which made the gesture
            // read as a drag that only works at the edges -- and it was, because nothing performed a
            // tear-out. Now that releasing anywhere outside a region band floats the tool window, the
            // label is true wherever the ghost is: over the editor, over another window, over the
            // desktop. A ghost that goes blank the moment you leave the workbench would say the
            // opposite of what the release is about to do.
            dragPreview.text(aim.slot() != null ? RegionDropZones.labelFor(aim.slot()) : FLOAT_LABEL);
            dragPreview.flipped(isRightOfCentre(aim.screenX()));
        }
        if (aim.slot() == null) {
            hideInsertion();
            return;
        }
        showInsertion(aim.slot().region(), aim.slot().side(), aim.screenX(), aim.screenY());
    }

    /**
     * Whether a pointer is past the middle of the window, which is what flips the ghost's label.
     *
     * <p>By position rather than by whether the text would fit: the label changes length as the
     * destination changes, so a fit test flips and unflips while the pointer sits still.</p>
     */
    private boolean isRightOfCentre(float screenX) {
        UIDocument window = document();
        if (window == null) return false;
        Box box = window.box();
        if (box == null) return false;
        // `toLocal` puts the document's own origin at zero, so there is no origin term to subtract.
        return window.toLocal(screenX, 0f).x() > box.width() / 2f;
    }

    /**
     * The buttons half, which needs a command registry and therefore a window.
     *
     * <p>Split from {@link #listenToLayout} because the two halves become available at different moments,
     * and folding them together would delay the layout half for no reason.</p>
     *
     * <p><b>Catches up before subscribing.</b> A signal only reports what happens after you subscribe,
     * and the workbench registers its own panel types in its constructor — long before there is a window.
     * Subscribing without the initial pass leaves the rail permanently empty of everything that existed
     * first, which is the failure mode of every "replace a poll with an event" change; it is the one this
     * landing actually hit, and it is why the order here is written down.</p>
     */
    public void listenToPanels(DockPanelRegistry<UIElement> registry, Commands commands) {
        this.commands = commands;
        // HERE, not in the constructor. The rail is a FIELD INITIALISER on Workbench, so it is built
        // before the constructor body assigns the tool-window manager -- reaching for it there is a
        // guaranteed NPE, and one that only fires once something actually constructs a workbench.
        if (badgeSubscription == null) {
            // A badge is a fact about a CONTAINER, which is why it could not exist before containers did.
            badgeSubscription = workbench.toolWindowManager().viewContainers().onDidChangeBadge
                    .connect((containerId, text) -> {
                        ItemButton button = buttons.get(containerId);
                        // The style is READ HERE rather than carried on the signal, so a Pair does not have
                        // to become a Triple and both rails' subscriptions do not have to change to pass
                        // along something they can already ask for.
                        if (button != null) {
                            button.setBadge(text, workbench.toolWindowManager().viewContainers()
                                    .badgeStateOf(containerId));
                        }
                    });
        }
        if (placementSubscription == null) {
            // A MOVE IS TWO RAILS' BUSINESS. The rail losing the button and the rail gaining it both
            // re-ask, which is why neither needs to be told which of them it was.
            placementSubscription = workbench.toolWindowManager().onDidChangePlacement
                    .connect(typeId -> requestSync());
        }
        if (namesSubscription == null) {
            // BOTH RAILS, one setting -- each re-asks rather than being told, exactly as a move is handled.
            namesSubscription = workbench.toolWindowManager().onDidChangeNames().connect(this::requestSync);
        }
        // Re-attaching a workbench to a second window calls this again, and the previous subscription
        // would otherwise still be live -- syncing the OLD window's registry forever. Connections are
        // Disposable now, so dropping the last one is one line rather than a flag.
        if (panelSubscription != null) panelSubscription.disconnect();
        sync(commands);
        panelSubscription = registry.onDidRegister.connect(descriptor -> sync(commands));
    }

    /**
     * Subscribes to focus so the rail can light the button whose panel owns it.
     *
     * <p><b>Takes the window rather than reaching for {@code document()}</b>, which returned
     * null here and left the subscription silently unmade: this runs from {@code onWindowChanged},
     * during the very attach that sets those references, so the rail does not yet know its own window
     * while the caller has had it all along. Passing what the caller holds removes the ordering
     * question instead of timing around it.</p>
     *
     * <p>Straight from the input handler's announcement rather than polled per frame — the shape
     * {@code onDidChangeFocus} exists to delete, and one this class already refuses elsewhere ("a
     * rail that nothing is moving costs no per-frame work at all"). {@code refresh()} is a
     * comparison per button and re-matches only the ones that changed, so a focus move restyles the
     * two buttons involved and nothing else.</p>
     */
    public void listenToFocus(UIDocument window) {
        if (focusSubscription != null) focusSubscription.disconnect();
        focusSubscription = window.focus().onDidChangeFocus.connect(focused -> refresh());
        refresh();
    }

    /**
     * Registers a toggle command for every singleton panel type, and gives this rail the buttons it owns.
     *
     * <p>Idempotent, so it is safe to call again after a host registers more panels — which it does:
     * {@code CrystalEditor} adds its inspector and emitted-source panels after the workbench is
     * constructed.</p>
     *
     * <p><b>It removes as well as adds.</b> A type this rail used to own may have been dragged to the other
     * one, and a sync that only ever added would leave the button on both rails — two buttons for one
     * container, each lighting up when it opened. Membership is asked freshly every time rather than
     * tracked, which is what makes the answer incapable of drifting.</p>
     */
    /**
     * Gives back everything this rail put somewhere that outlives it.
     *
     * <p>Its {@code view.<type>} commands live in the WINDOW's registry, which is the surface's and not
     * the workbench's — deliberately, because each one captures this workbench and a captured owner
     * cannot be registered once for the application. The cost of that choice is this method: without
     * it the surface holds a command holding a workbench holding its whole tree, for ever.</p>
     */
    public void dispose() {
        if (commands != null) {
            for (String id : registered) commands.unregister(id);
        }
        registered.clear();
        if (panelSubscription != null) panelSubscription.disconnect();
        if (badgeSubscription != null) badgeSubscription.disconnect();
        if (placementSubscription != null) placementSubscription.disconnect();
        if (namesSubscription != null) namesSubscription.disconnect();
        // AND THE WINDOW'S OWN FOCUS SIGNAL, which is the one that outlives everything else here: it
        // belongs to the SURFACE, so a rail that never let go of it kept its workbench alive for as long
        // as the desktop existed, whatever else was cleaned up.
        if (focusSubscription != null) focusSubscription.disconnect();
        panelSubscription = null;
        badgeSubscription = null;
        placementSubscription = null;
        namesSubscription = null;
        focusSubscription = null;
    }

    public void sync(Commands commands) {
        this.commands = commands;
        ToolWindowManager toolWindows = workbench.toolWindowManager();
        for (DockPanelDescriptor descriptor : workbench.panels().descriptors()) {
            if (!descriptor.isSingleton()) continue;
            String typeId = descriptor.typeId();

            // The COMMAND is ensured before the ownership check, not after. Conflating the two makes "not
            // my button" mean "not my command", and the RIGHT rail would then register only the commands
            // for the panels that happen to be anchored right -- a palette missing half its entries, on a
            // rail that looks perfectly correct.
            String commandId = commandIdFor(typeId);
            if (!commands.contains(commandId)) {
                commands.register(Command.of(commandId, descriptor.title())
                                         .run(() -> workbench.togglePanel(typeId)));
                // REMEMBERED, so it can be taken back. These go in the WINDOW's registry and each one
                // captures this workbench, so a workbench that never withdrew them left its whole tree
                // reachable from the surface for as long as the surface lived -- and a second
                // application opening in the same window inherited a rail command pointing at a
                // workbench that had been disposed.
                registered.add(commandId);
            }

            DockRegion region = toolWindows.regionOf(typeId);
            RegionSide side = toolWindows.sideOf(typeId);
            ItemButton existing = buttons.get(typeId);
            // A HIDDEN BUTTON IS TREATED AS NOT THIS RAIL'S, which is the same answer for the same reason:
            // the rail does not carry it. Filtering in reorder() instead would leave the element appended
            // and unordered, drawn wherever it happened to land.
            if (StripeRail.of(region, side) != rail || !toolWindows.isStripeButtonShown(typeId)) {
                if (existing != null) {
                    // removeInternalChild, never removeSelf: removeChild deliberately REFUSES an internal
                    // child, silently and by returning false, so the button would stay in the tree while
                    // this map forgot it -- and the next sync would try to add it again and throw.
                    remove(existing);
                    buttons.remove(typeId);
                }
                continue;
            }

            ItemButton button = existing;
            if (button == null) {
                button = buildButton(descriptor, commandId, commands);
                buttons.put(typeId, button);
            }
            // NOTHING ELSE PER BUTTON. Which group it belongs to is not stamped on it: reorder() asks
            // slotButtons, so the answer is derived at layout time from the placement rather than cached
            // on the element where it could go stale. A class used to live here and
            // was read by exactly one method, which is one more copy of the truth than is needed.
        }
        reorder();
        refresh();
        refreshNames();
    }

    /**
     * Labels the buttons, or stops — IntelliJ's <i>Show Tool Window Names</i>.
     *
     * <p>A CLASS on the rail plus each button's own text: the sheet decides what a labelled rail looks
     * like, and the buttons carry a name whether or not one is being drawn, so turning it on is a style
     * change rather than a rebuild.</p>
     */
    private void refreshNames() {
        boolean names = workbench.toolWindowManager().isShowingNames();
        setState(NAMES_STATE, names);
        for (ItemButton button : buttons.values()) button.setText(names ? button.title : "");
    }

    private ItemButton buildButton(DockPanelDescriptor descriptor, String commandId,
                                   Commands commands) {
        ItemButton button = new ItemButton(workbench, descriptor.typeId(), descriptor.title());
        button.addClass(ITEM_CLASS);
        // Not in the tab sequence. This is the ARIA roving-tabindex case the engine already models: a rail
        // of eight buttons is one Tab press to skip past, not eight -- and every one of them is reachable
        // from the command palette anyway, which is the accessible path that matters.
        button.setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        applyIcon(button, descriptor.icon());
        // The label is the tooltip, because the button is icon-only. Without it the rail is a column of
        // glyphs with no way to learn what they are -- the one complaint the New UI's icon-only stripe
        // reliably attracts.
        //
        // TO THE SIDE, not below. The rail is one button wide, so a tooltip below covers the next button
        // down -- the one you were about to read. AnchoredPlacement still flips it when there is no room,
        // which is what makes the same call correct on the right-hand rail with no extra configuration.
        button.tooltip = Tooltip.attach(button, descriptor.title())
                .setSide(rail == StripeRail.RIGHT ? AnchoredPlacement.Side.LEFT
                                                  : AnchoredPlacement.Side.RIGHT)
                .setGap(TOOLTIP_GAP);
        button.attachListener(() -> {
            if (suppressActivation) {
                suppressActivation = false;
                return;
            }
            commands.run(commandId);
        });
        installButtonDrag(button, descriptor.icon());
        append(button);
        return button;
    }

    /**
     * Lays the rail out: the anchor's two halves, then the stretch, then the bottom group.
     *
     * <p>The whole arrangement is <b>derived from placement</b> every time rather than remembered on the
     * elements — which is what lets a button change region, half or order and simply appear in the right
     * place on the next sync.</p>
     *
     * <p>Re-parents the same instances rather than rebuilding them, and only when the order is actually
     * wrong — see {@link #requestSync()} for why this must never run inside the gesture that caused it.</p>
     */
    private void reorder() {
        List<UIElement> wanted = new ArrayList<>(buttons.size() + 1);
        // THE TOP GROUP IS TWO SLOTS, contiguous and in that order -- an anchor's two halves share one
        // stripe. Ordering the whole group by `order` instead interleaves them, so the halves stop being
        // runs and there is nowhere for a separator to go.
        List<ItemButton> primary = slotButtons(rail.topRegion(), RegionSide.PRIMARY);
        List<ItemButton> secondary = slotButtons(rail.topRegion(), RegionSide.SECONDARY);
        wanted.addAll(primary);
        // ALWAYS, even when nothing is shown there. The separator used to be added and REMOVED as the halves
        // filled and emptied, and a child that comes and goes cannot be an anchor: the empty lower slot is
        // placed relative to it, so on the frame it was not yet in the tree the marker fell back to the
        // start of the parent and the slot flashed at the top of the rail. It is a permanent child whose
        // APPEARANCE changes -- see refreshSeparator -- which also keeps the child order stable, so a drag
        // never re-parents anything.
        wanted.add(separator);
        wanted.addAll(secondary);
        // AFTER THE TOP GROUP, which is where IntelliJ puts it -- the rail's own overflow, not one of the
        // tool windows. Shown only when it would have something to list, and only on the LEFT: it lists
        // the whole workbench's hidden windows, so a second copy on the right would be a second door to
        // one room -- and IntelliJ's sits on the left for the same reason.
        // Either rail's while it is too short for its own buttons. @see #fit
        boolean anyHidden = listsHidden() || !overflow.isEmpty();
        for (ItemButton button : buttons.values()) button.setDisplayed(!overflow.contains(button.typeId));
        more.setDisplayed(anyHidden);
        if (anyHidden) wanted.add(more);
        // ALWAYS PRESENT, always between the groups -- see SPACER_CLASS. It is placed even when the bottom
        // group is empty, so opening one during a drag does not have to re-derive where the stretch goes.
        wanted.add(spacer);
        wanted.addAll(slotButtons(DockRegion.PANEL, rail.bottomSide()));

        int previous = -1;
        boolean correct = true;
        for (UIElement element : wanted) {
            int index = element.parent() == null ? -1 : element.parent().indexOf(element);
            if (index < 0 || index <= previous) {
                correct = false;
                break;
            }
            previous = index;
        }
        refreshSeparator();
        if (correct) return;
        for (UIElement element : wanted) {
            remove(element);
            append(element);
        }
    }

    // ── A rail too short for its buttons ────────────────────────────────────────────────────────

    /** The buttons there is no room for: under ⋯ meanwhile, and back once there is. */
    private Set<String> overflow = new HashSet<>();

    private boolean listsHidden() {
        return rail == StripeRail.LEFT && !workbench.toolWindowManager().hidden().isEmpty();
    }

    /** After layout: how many buttons fit. The top group's last go first, and one whose panel is on screen goes last. */
    private void fit() {
        Box box = box();
        if (box == null || box.height() <= 0f || dragging != null || insertion.box() != null) return;
        float each = 0f, rest = box.padding().top + box.padding().bottom;
        for (ItemButton button : buttons.values()) {
            Box own = button.isDisplayed() ? button.box() : null;
            if (own != null) each = Math.max(each, own.height() + own.margin().top + own.margin().bottom);
        }
        Box line = separator.box();
        if (line != null) rest += line.height() + line.margin().top + line.margin().bottom;
        if (each <= 0f) return;
        int room = (int) ((box.height() - rest + SLACK) / each);
        Set<String> now = new HashSet<>();
        if (buttons.size() + (listsHidden() ? 1 : 0) > room) {
            List<ItemButton> order = new ArrayList<>(slotButtons(DockRegion.PANEL, rail.bottomSide()));
            order.addAll(0, slotButtons(rail.topRegion(), RegionSide.SECONDARY));
            order.addAll(0, slotButtons(rail.topRegion(), RegionSide.PRIMARY));
            int top = order.size() - slotButtons(DockRegion.PANEL, rail.bottomSide()).size();
            List<ItemButton> leaving = new ArrayList<>();
            for (int i = top - 1; i >= 0; i--) leaving.add(order.get(i));
            for (int i = order.size() - 1; i >= top; i--) leaving.add(order.get(i));
            leaving.sort(Comparator.comparing(ItemButton::isChecked));
            // ⋯ takes a place too
            for (int i = 0; i < Math.min(leaving.size(), buttons.size() - Math.max(0, room - 1)); i++) {
                now.add(leaving.get(i).typeId);
            }
        }
        if (now.equals(overflow)) return;
        document().scheduler().nextFrame(this, () -> {
            overflow = now;
            reorder();
        });
    }

    /** The last button's margin reaches past the rail. */
    private static final float SLACK = 6f;

    /** Whether this rail currently carries a button for {@code typeId}. */
    public boolean holds(String typeId) {
        return buttons.containsKey(typeId);
    }

    /**
     * This rail's button for a type, or null when it does not carry one.
     *
     * <p>For tests and diagnostics — the same role {@code ToolWindowManager.containerOf} plays. A drag
     * has to start somewhere real, and "press the Problems button" is not expressible without it.</p>
     */
    @Nullable
    public UIElement buttonFor(String typeId) {
        return buttons.get(typeId);
    }

    /**
     * This rail's buttons in one <b>slot</b> — one region and one half of it — in stripe order.
     *
     * <p>The unit a reorder means something in, and it is <em>narrower</em> than a rail group: a rail's top
     * group shows both halves of its anchor, because IntelliJ keeps them in one stripe with a separator
     * between. Computing an insertion index over the whole group and then applying it to one half is the
     * shape of "the drag refuses to put it where I asked" — the number is right about a list that is not
     * the list being renumbered.</p>
     *
     * <p>Sorted by {@code ToolWindowState.order()}, which is what a drop writes. Registration order agrees
     * with it until something is dragged, and a rail that kept reading registration order would ignore
     * every reorder it had just been told about.</p>
     */
    private List<ItemButton> slotButtons(DockRegion region, RegionSide side) {
        ToolWindowManager toolWindows = workbench.toolWindowManager();
        List<ItemButton> found = new ArrayList<>();
        for (ItemButton button : buttons.values()) {
            if (toolWindows.regionOf(button.typeId) == region
                    && toolWindows.sideOf(button.typeId) == side) {
                found.add(button);
            }
        }
        found.sort((a, b) -> Integer.compare(toolWindows.orderOf(a.typeId), toolWindows.orderOf(b.typeId)));
        return found;
    }

    /**
     * Which half of {@code region} a point on THIS RAIL means, or {@code null} when the rail cannot say.
     *
     * <p><b>The rail's own boundary, not the workbench's midpoint.</b> {@link RegionDropZones} splits a
     * region at half its height, which is the right answer over the region's BODY — the panel area really
     * is halved there. Over the rail it is not: the separator sits wherever the upper group's buttons
     * end, which is usually near the top, so everything between it and the middle of the window read as
     * PRIMARY and a button dragged just below the separator went back where it came from.</p>
     *
     * <p>{@code railY} is in THIS RAIL'S OWN SPACE, not surface pixels: {@code worldY()} is a surface
     * coordinate while {@code height()} is logical, so comparing one against the other puts the boundary
     * at a fraction of where it belongs the moment uiScale is not 1 -- which is exactly how this read as
     * "the drag decides immediately and will not come down".</p>
     *
     * <p>The boundary is the last upper button's bottom edge, which is where the separator is drawn; with
     * nothing above it, the first lower button's top edge instead, so an empty upper half stays reachable.
     * Below every button is the lower half, which is the gesture that CREATES one.</p>
     */
    @Nullable
    public RegionSide sideAt(DockRegion region, float railY) {
        // THE BOUNDARY AS IT WAS WHEN THE DRAG STARTED, on the rail carrying it. Withdrawing a button
        // reflows the rail, so a boundary read live MOVES as a side effect of picking something up: drag
        // an UPPER button and the upper group shrinks by a slot, the boundary rises past the pointer that
        // has not gone anywhere, and the gesture reads as "below the separator" from the first frame.
        // Dragging UP never showed it, because withdrawing a lower button leaves the upper group alone --
        // which is exactly the asymmetry it was reported as.
        float boundary = boundaryFor(region);
        if (Float.isNaN(boundary)) return null;
        return railY < boundary ? RegionSide.PRIMARY : RegionSide.SECONDARY;
    }

    /**
     * The line between the halves, in this rail's space — <b>the separator's own middle</b> whenever it is
     * on screen.
     *
     * <p><b>It has to be the same line the marker's own walk uses, or the seam swallows a slot on each
     * side.</b> The index within a half comes from the midpoint of its buttons; if the side comes from
     * somewhere else, the two disagree exactly where they meet — the last place in the upper half and the
     * first in the lower both become unreachable, which is symmetric and is how it was reported. The
     * separator is a real slot sitting between the two runs, so measuring the side from its middle makes
     * "past the last upper button" and "before the first lower one" the same question asked once.</p>
     *
     * <p>The fallbacks are for the opening frame only, before the preview has given the separator a box:
     * the arrangement at drag start, then the live upper edge. Reading the LIVE edge alone is what made
     * dragging down fail originally — withdrawing an upper button shrinks that half, so the line rose past
     * a pointer that had not moved.</p>
     */
    private float boundaryFor(DockRegion region) {
        Box rail = box();
        Box line = separator.box();
        if (rail != null && line != null && region == rail().topRegion()) {
            return Box.originIn(line, rail).y + line.height() / 2f;
        }
        if (region == dragBoundaryRegion && !Float.isNaN(dragBoundary)) return dragBoundary;
        return boundaryOf(region);
    }

    /**
     * Where the upper half ends, in this rail's own space — the last upper button's bottom edge, which is
     * where the separator is drawn. With nothing above it, the first lower button's top edge instead, so
     * an empty upper half stays reachable. {@code NaN} when neither half has anything to measure.
     */
    private float boundaryOf(DockRegion region) {
        Box rail = box();
        if (rail == null) return Float.NaN;
        ItemButton last = lastOf(slotButtons(region, RegionSide.PRIMARY));
        if (last != null) {
            Box box = last.box();
            return box == null ? Float.NaN : Box.originIn(box, rail).y + box.height();
        }
        ItemButton first = firstOf(slotButtons(region, RegionSide.SECONDARY));
        if (first == null) return Float.NaN;
        Box box = first.box();
        return box == null ? Float.NaN : Box.originIn(box, rail).y;
    }

    /** @see #sideAt */
    private float dragBoundary = Float.NaN;

    /** @see #sideAt */
    @Nullable
    private DockRegion dragBoundaryRegion;

    /** The last button that still has a box — the one being carried is hidden and measures nothing. */
    @Nullable
    private ItemButton lastOf(List<ItemButton> slot) {
        ItemButton found = null;
        for (ItemButton button : slot) {
            if (!button.typeId.equals(dragging) && button.box() != null) found = button;
        }
        return found;
    }

    /** @see #lastOf */
    @Nullable
    private ItemButton firstOf(List<ItemButton> slot) {
        for (ItemButton button : slot) {
            if (!button.typeId.equals(dragging) && button.box() != null) return button;
        }
        return null;
    }

    /**
     * Shows where a drop would insert, and returns that index — or hides the marker when this rail is not
     * the target.
     *
     * <p>Driven by {@link RegionDropOverlay}, because the rail cannot see the drag: the pointer is captured
     * by the source, so a rail the drag has merely crossed is told nothing. The overlay already resolves
     * which slot the point means and is the only thing positioned to say "you are the target".</p>
     */
    int showInsertion(DockRegion region, RegionSide side, float screenX, float screenY) {
        if (StripeRail.of(region, side) != rail) {
            hideInsertion();
            return -1;
        }
        // WITHOUT THE ONE BEING CARRIED. It is hidden from the rail for the duration -- see beginDrag --
        // so it has no box to measure, and a zero-extent item in the list would make every midpoint test
        // after it answer against a cell that is not there. It is also simply not part of the list you are
        // inserting into.
        //
        // InsertionMarker now drops the withdrawn item itself, so this looks redundant and is not: doing
        // it HERE is what keeps the index this method returns in the without-the-dragged-one space the
        // rail's callers read it in. Leaving it to the marker would answer in the full-list space instead,
        // shifting every index past the dragged button by one.
        List<ItemButton> targets = slotButtons(region, side);
        targets.removeIf(button -> button.typeId.equals(dragging));
        // WHERE THIS GROUP SITS AMONG THE RAIL'S OTHER CHILDREN, for the case where it has emptied. The
        // marker places itself against a neighbour and a group with none has to be told; the rail's own
        // children include a stretch and a separator, so "the start of the parent" is right for the top
        // group and puts the bottom group's slot at the wrong end of the rail.
        if (targets.isEmpty()) prepareEmptySlot(region, side);
        previewing(region == rail.topRegion() ? side : null);
        return insertion.showFor(this, targets, screenX, screenY);
    }

    /**
     * Tells the marker where a slot goes and how big it is, for a group with nothing left in it.
     *
     * <p>Both are things the marker cannot derive and this rail can. The size travels from whichever rail
     * is <b>carrying</b> the button — this one when the drag started here, another when it did not, and a
     * button's measurement lives on the marker that withdrew it. The rail's own width is the obvious
     * substitute and is wrong: it is wider than the buttons in it by the padding that centres them.</p>
     */
    private void prepareEmptySlot(DockRegion region, RegionSide side) {
        insertion.emptySlotAfter(emptyGroupAnchor(region, side));
        for (StripeView source : workbench.stripes()) {
            if (source.dragging == null) continue;
            insertion.emptySlotSize(source.insertion.withdrawnExtent(),
                    source.insertion.withdrawnThickness());
            return;
        }
        // NOTHING IS BEING CARRIED THROUGH A RAIL AT ALL, so there is no size to state and the marker
        // draws nothing -- which is right: a drag from somewhere that is not a stripe has no button.
        insertion.emptySlotSize(0f, 0f);
    }

    /**
     * The child a group's first button would follow when the group is currently empty — {@code null} for
     * the top of the rail.
     *
     * <p>Reads straight off {@link #reorder}'s arrangement: primary, separator, secondary, the stretch,
     * then the bottom group. The stretch is always present, which is what makes it a usable anchor even
     * while both groups around it are empty.</p>
     */
    @Nullable
    private UIElement emptyGroupAnchor(DockRegion region, RegionSide side) {
        // The bottom group is everything after the stretch. `topRegion()` is never PANEL, so this is the
        // whole test.
        if (region == DockRegion.PANEL) return spacer;
        if (side == RegionSide.PRIMARY) return null;
        // THE SEPARATOR, always: it is a permanent child sitting exactly between the halves, so it is the
        // one anchor that is valid on every frame of a drag and means the same thing whichever button was
        // picked up. The last upper BUTTON was tried and is not: drag the lowest one down and the anchor is
        // the button being carried -- withdrawn, boxless -- so the slot jumped to the top of the rail.
        return separator;
    }

    void hideInsertion() {
        previewing(null);
        insertion.hide();
    }

    /**
     * Records which half a live drag is aiming at, and shows the separator for a half that is still empty
     * so the threshold you just crossed is something you can SEE.
     *
     * <p>Applied AT ONCE rather than through {@link #requestSync()}: it is a style write, which is safe
     * inside the gesture that caused it, where re-parenting is not. Deferring it to the next frame is what
     * made crossing the line flicker -- for one frame the rail had the old arrangement and the new
     * answer.</p>
     */
    private void previewing(@Nullable RegionSide side) {
        if (previewSide == side) return;
        previewSide = side;
        refreshSeparator();
    }

    /**
     * Shows the separator when it has something to separate: both halves occupied, or a live drag aiming at
     * the one that is still empty.
     *
     * <p>{@code display}, so a hidden separator is out of layout entirely and takes no room -- while
     * staying a CHILD, which is what lets the empty lower slot anchor to it on every frame.</p>
     */
    private void refreshSeparator() {
        List<ItemButton> primary = slotButtons(rail.topRegion(), RegionSide.PRIMARY);
        List<ItemButton> secondary = slotButtons(rail.topRegion(), RegionSide.SECONDARY);
        // FOR THE WHOLE DRAG, not only when the half being aimed at is empty: it is the line the side is
        // measured from, so it has to be on screen and laid out the entire time the question is being
        // asked -- and showing the user the boundary they are crossing is the point of it.
        boolean show = previewSide != null || (!primary.isEmpty() && !secondary.isEmpty());
        StyleGroup.defaultPipeline(separator.getStyle().getLayoutGroup(),
                l -> l.display(show ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
    }

    /** @see #previewing */
    @Nullable
    private RegionSide previewSide;

    /**
     * Takes the button out of the rail for the duration of a drag, and opens the gap where it was.
     *
     * <p>Both halves — and the three rules underneath them — moved to {@link InsertionMarker#withdraw}
     * when the editor's tab strip turned out to need every one of them verbatim. This is the second
     * consumer that made it worth having once, exactly as the marker's geometry was.</p>
     */
    private void beginDrag(ItemButton button) {
        if (button.typeId.equals(dragging)) return;
        ToolWindowManager toolWindows = workbench.toolWindowManager();
        // BEFORE `dragging` is set and before the withdraw below, so the boundary still counts the button
        // being picked up: it holds still under the pointer that grabbed it. @see #sideAt
        dragBoundaryRegion = toolWindows.regionOf(button.typeId);
        dragBoundary = boundaryOf(dragBoundaryRegion);
        dragging = button.typeId;
        suppressActivation = true;
        insertion.withdraw(this,
                slotButtons(toolWindows.regionOf(button.typeId), toolWindows.sideOf(button.typeId)),
                button);
    }

    /** Puts it back. Idempotent, and safe for a button this rail no longer owns. */
    private void endDrag() {
        if (dragging == null) return;
        dragging = null;
        dragBoundary = Float.NaN;
        dragBoundaryRegion = null;
        previewing(null);
        insertion.restore();
    }

    /** The index the marker is currently showing, or {@code -1}. */
    public int insertionIndex() {
        return insertion.index();
    }

    /** Lets every button's {@code :checked} state be re-evaluated if the layout has moved under it. */
    public void refresh() {
        for (ItemButton button : buttons.values()) button.revalidate();
    }

    // ── Deferred re-sync ────────────────────────────────────────────────────────────────────────

    /**
     * Re-syncs on the <b>next frame</b>, never now.
     *
     * <p>A placement change is announced from inside the drop handler of the drag that caused it, and a
     * sync re-parents buttons — including, on the losing rail, the very element the drag started from.
     * Doing that synchronously detaches the drag source mid-gesture, which is the rule this codebase has
     * paid for three times: {@code screenToLocal} goes stale and every later frame feeds the drag garbage.
     * {@code FileDecorations} routes through {@code pendingRefresh} for the same reason.</p>
     *
     * <p>The ticker is one-shot — registered on demand and dropped by returning {@code false} — so a rail
     * that nothing is moving costs no per-frame work at all.</p>
     */
    private void requestSync() {
        pendingSync = true;
        UIDocument window = document();
        if (window == null) return;
        window.scheduler().everyIfAbsent(this, syncHook);
    }

    /** Held, so the service can tell it is already live. @see FrameScheduler#everyIfAbsent */
    private final FrameScheduler.StoppingHook syncHook = this::tickSync;

    private void tickSync(float deltaSeconds, Connection self) {
        if (pendingSync && commands != null) {
            pendingSync = false;
            sync(commands);
        }
        { self.disconnect(); return; }
    }

    // ── Dragging a container between rails ──────────────────────────────────────────────────────

    /** What a stripe drag carries: the tool window being moved. */
    public record StripeDrag(String typeId) {
    }

    /**
     * Whether the pointer is over one of the workbench's rails.
     *
     * <p>Asked of the BOX rather than of the hover: a drag holds pointer capture, and capture makes hit
     * testing answer the captured element for every position — so the hovered element is this button for
     * the whole gesture and can say nothing about where the pointer actually is.</p>
     */
    private boolean overAnyRail(UIDocument window) {
        ReadOnlyVec2f pointer = window.input().pointer();
        for (StripeView rail : workbench.stripes()) {
            Box box = rail.box();
            if (box != null && box.hitTest(pointer.x(), pointer.y()) != null) return true;
        }
        return false;
    }

    private void installButtonDrag(ItemButton button, @Nullable String iconName) {
        String typeId = button.typeId;
        button.events.getGroup(MouseEvent.Down.class).attachListener((element, event) -> {
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
            // NEVER FROM THE KEYBOARD. Space and Enter on a focused element arrive as a synthesized
            // MouseEvent.Down carrying the PHYSICAL cursor position -- so activating a rail button from
            // the keyboard would start a drag anchored wherever the mouse happened to be resting, and one
            // that can never end, because capture is released by a real button-up that is not coming.
            if (event.getDetail() == Input.KEYBOARD_DETAIL) return;
            // A FRESH PRESS RE-ARMS the button. The latch is disarmed by the release it suppresses, but a
            // drag that ended anywhere other than on this button never reaches that release.
            suppressActivation = false;
            UIDocument window = document();
            if (window == null) return;

            // THE TOOLTIP GOES FIRST, and it will not go by itself. While a drag runs the pointer is
            // captured by its source, and capture substitutes hit testing "as if the pointer is always
            // over" that element -- so :hover stays pinned to this button for the whole gesture and its
            // tooltip sits there competing with the ghost, naming the thing you are already carrying.
            button.tooltip.hide();

            // THE ICON identifies what is being carried; the label is left EMPTY, because at drag start
            // the pointer is on the button and the only honest destination is "where it already is".
            // RegionDropOverlay writes one the moment the pointer resolves to a slot.
            // GRABBING, not below and right. What is being dragged is the button, at the button's own size, so the
            // icon must stay exactly under the point of the button you took hold of -- a nudge makes it look like a
            // different object appeared next to the one you grabbed.
            dragPreview = DragPreview.of(iconName, null).grabbing();
            // THE DRAG ITSELF, HELD, because by the time `onDragEnd` runs it is no longer findable.
            //
            // `Drag.end` pops the mode BEFORE it reports the end, so `input.mode(Drag.class)` inside the
            // callback answers null -- and the guard below read that as "nothing accepted the drop" and
            // tore the panel out of the region it had just been docked into. The Drop is delivered first,
            // so the dock genuinely happened and was immediately undone: the snap zone lit up, the panel
            // landed, and it floated straight back out as a window. The comment on that guard has warned
            // about exactly this since it was written.
            //
            // A one-element array because the listener is built before `start` returns, and the listener
            // is what needs to reach it.
            Drag[] gesture = new Drag[1];
            gesture[0] = Drag.start(button,
                    event.getPosition().x(), event.getPosition().y(),
                    CgMouseCodes.LEFT_BUTTON, new StripeDrag(typeId), Drag.DEFAULT_THRESHOLD_PX,
                    new Drag.Listener() {
                        @Override
                        public void onDragUpdate(float mx, float my, float sx, float sy,
                                                 float dx, float dy) {
                            // THE FIRST TICK IS WHERE THE DRAG BECOMES REAL, and that is why the button is
                            // hidden here rather than on mouse-down. A payload drag fires nothing until the
                            // pointer has passed the activation threshold, so a press that never really
                            // moved stays an ordinary click -- but hiding on the press made the button
                            // vanish the instant you touched it and come back if you let go. Idempotent, so
                            // the per-frame call costs a string comparison.
                            beginDrag(button);
                            // Nothing else per frame: where this would land is decided by DragEvent.Over on
                            // the WORKBENCH, dispatched against what is geometrically under the pointer.
                            // This listener is pinned to the source by capture and can never tell.
                        }

                        // THE HIGHLIGHT IS CLEARED HERE, from the drag's own ending, because these two
                        // callbacks are the only thing that covers every way a drag can stop. Clearing it
                        // in the Drop handler alone left the region lit after the tool window had already
                        // moved into it -- a successful drop is one of five endings, and the others reach
                        // neither Drop nor a Leave over the workbench.
                        @Override
                        public void onDragEnd(float mouseX, float mouseY) {
                            // READ BEFORE endDrag(), which clears it. `dragging` is set by beginDrag on
                            // the first drag TICK, so it is the only thing here that knows whether the
                            // gesture ever became a drag at all -- see below.
                            boolean wasDragged = dragging != null;
                            endDrag();
                            workbench.dropOverlay().clear();
                            // ── THE TEAR-OUT ────────────────────────────────────────────────────
                            // A release that no region accepted floats the tool window where it was
                            // dropped -- IntelliJ's gesture, and W8's whole reason for existing.
                            //
                            // HERE, on the drag SOURCE, and not on a drop target. It was written as a
                            // drop first, on the workbench's own overlay, which covered exactly the
                            // area that overlay covers: releasing over the editor worked and releasing
                            // over the DESKTOP did nothing at all, because out there the drop is
                            // dispatched to the desktop -- engine-side, and rightly ignorant of what a
                            // tool window is. The source is the one participant present at every
                            // ending, so it is the only place a rule about "anywhere else" can live.
                            //
                            // GATED ON THE GESTURE HAVING BEEN A DRAG. onDragEnd fires on every button
                            // RELEASE, including one that never passed the activation threshold -- so
                            // without this an ordinary CLICK on a rail button tore its panel out into a
                            // window. Every button, every time, which is what it was reported as: "any
                            // activity button opens them as a window not docked". The click still ran
                            // its command as well, so the panel opened AND was torn out in one press.
                            //
                            // Also gated on the drop having been REFUSED, or a successful dock into a
                            // region would float it straight back out. onDragCancel deliberately does
                            // neither: Escape means abandon, not tear out.
                            if (!wasDragged) return;
                            Drag live = gesture[0];
                            if (live != null && live.isDropAccepted()) return;
                            // AND NOT WHEN THE POINTER IS STILL ON A RAIL. Tearing out is the answer for
                            // "anywhere else", and the rails are not anywhere else -- they are where the
                            // button lives. A rail is not a drop target, so a release over one is refused
                            // like any other, and this branch read that refusal as the editor area: a
                            // two-pixel wobble on the stripe floated the panel out. IntelliJ's gesture is
                            // a drag INTO the editor, which is what the refusal means everywhere but
                            // here.
                            if (overAnyRail(window)) return;
                            tearOut(typeId);
                        }

                        @Override
                        public void onDragCancel() {
                            endDrag();
                            workbench.dropOverlay().clear();
                        }
                    }).preview(dragPreview);
        }, false, false);
    }

    /**
     * A button whose {@code :checked} state <b>is</b> whether its panel is open.
     *
     * <h3>Derived, never stored</h3>
     *
     * <p>{@code UIElement.isChecked()} is bound to the {@code :checked} pseudo-class, so overriding it is
     * the whole implementation — the same one line that makes {@code tab:checked} work. Deriving rather
     * than storing matters here more than usual: a panel can close for reasons the rail never sees (its own
     * header's ✕, a session restore, a container moved to the other rail), and a stored flag would be wrong
     * until something thought to correct it.</p>
     *
     * <p><b>The invalidation is the part that is easy to miss.</b> A pseudo-class is only re-evaluated when
     * something says the element's identity may have changed; without that the selector is matched once
     * and the rail stays lit for a panel that is long closed. This is the trap {@code nodeport:blank}
     * already documents. {@link #revalidate()} therefore compares against the last answer and invalidates
     * only on a change — so a settled frame costs one boolean comparison per button and touches nothing.</p>
     */
    private static final class ItemButton extends Button implements DataProvider {

        private final Workbench workbench;
        private final String typeId;
        private final String title;

        /** What a context menu opened on this button acts on. @see StripeView#BUTTON_TYPE */
        @Override
        @Nullable
        public Object getData(DataKey<?> key) {
            return key == BUTTON_TYPE ? typeId : null;
        }
        private boolean lastKnownOpen;
        private boolean lastKnownFocused;

        /**
         * Its hover label — kept, because a drag has to dismiss it.
         *
         * <p>Nothing else would. Pointer capture substitutes hit testing "as if the pointer is always over"
         * the drag source, so {@code :hover} stays pinned to this button for the whole gesture and the
         * tooltip sits there naming the thing already under the cursor on a ghost.</p>
         */
        private Tooltip tooltip;

        /** The count or dot over the icon — VS Code's activity badge. Absent until something sets one. */
        private final UIText badge = new UIText("");

        /** The caller's style class currently on {@link #badge}, so it can be swapped rather than added. */
        @Nullable private String badgeState;

        ItemButton(Workbench workbench, String typeId, String title) {
            super("");
            this.workbench = workbench;
            this.typeId = typeId;
            this.title = title;
            this.lastKnownOpen = workbench.toolWindowManager().isPanelShown(typeId);
            badge.set(Attribute.PART, BADGE_PART);
            // Never a click target: the badge sits over the icon, and a press on it means the button.
            badge.setHitTest(false);
        }

        String title() {
            return title;
        }

        /**
         * Shows or clears the badge. Attached lazily, so an unbadged rail carries no extra elements.
         *
         * <p>{@code removeInternalChild}, not {@code removeSelf} — {@code removeChild} <b>refuses</b> an
         * internal child and says so by returning false, which nothing here was reading. Clearing a badge
         * therefore left it on screen <em>and</em> left {@code getParent()} non-null, so the lazy re-attach
         * below never fired again either: one stale count, permanently.</p>
         */
        void setBadge(@Nullable String text) {
            setBadge(text, null);
        }

        void setBadge(@Nullable String text, @Nullable String state) {
            if (text == null || text.isEmpty()) {
                shadow().remove(badge);
                // AND THE DOT CLASS. The element is pooled rather than discarded, so a class left on it
                // is a class the next badge inherits -- a later count would come back wearing the dot's
                // absolute positioning and its 10px box.
                badge.setState(DOT_STATE, false);
                // CLEARED HERE TOO, not only on the next set. The element is pooled -- clearing detaches it
                // rather than discarding it -- so a class left behind is a class the next badge inherits,
                // and a Problems count would come back wearing the last run's green.
                swapState(null);
                return;
            }
            // A DOT CARRIES NO TEXT. The class is what draws it, so the label is emptied rather than left
            // holding the marker -- otherwise the glyph and the sheet's dot would both be on screen.
            boolean dot = ViewContainerRegistry.DOT.equals(text);
            badge.setText(dot ? "" : text);
            // WHICH WAY THIS BADGE SIZES, stated rather than auto-detected -- and the two forms differ.
            //
            // A COUNT is as wide as its text. A DOT is as wide as the sheet says, and its text is "" --
            // so UIText's auto-detect (contentBoxWidth() <= 0 on the first recompute, read from a box
            // that has not been laid out yet) latched "self-sizing" and pushed a width of ZERO at
            // IMPORTANT, which outranks the sheet's `width: 10px` for the element's whole life. The dot
            // was attached, classed, coloured and 0px wide: it had never once been visible, and only
            // counted badges worked because their text is incidentally the width you want.
            //
            // Set on every call, because one element serves both forms and the decision must follow the
            // form rather than whichever one happened to be first.
            badge.setState(DOT_STATE, dot);
            swapState(state);
            // THE SHADOW TREE, NOT `append`. A Button's shadow root ends in a UISlot, so a light child
            // lands IN the slot -- and an absolutely positioned box resolves against the box that HOSTS
            // it, which is then the slot rather than the button. The slot has no size of its own and an
            // out-of-flow child contributes nothing to it, so it measured 0x0 wherever it happened to
            // sit in the button's row, and `right: 0; top: -2` put the dot over the middle of the bell
            // instead of against its top-right corner. The rule's own comment states the assumption
            // this broke: "Taffy resolves an absolute child against its parent, which is the rail
            // button itself".
            //
            // Same fix, same reason, as the taskbar entry's running indicator.
            if (badge.parent() == null) shadow().append(badge);
        }

        /**
         * SWAPS the caller's style class; never merely adds it.
         *
         * <p>The badge element outlives any one badge, so adding without removing leaves both classes on
         * it and the cascade resolves whichever rule happens to win — which reads as a random colour
         * rather than as a stale class. The same rule a recycled tree row follows for its
         * {@code filetype-*} and {@code decoration-*} classes.</p>
         */
        private void swapState(@Nullable String state) {
            if (java.util.Objects.equals(badgeState, state)) return;
            if (badgeState != null) badge.setState(badgeState, false);
            badgeState = state;
            if (badgeState != null) badge.setState(badgeState, true);
        }

        @Override
        public boolean isChecked() {
            return workbench.toolWindowManager().isPanelShown(typeId);
        }

        /**
         * Whether the focus owner is inside THIS button's panel — the rail's half of the same
         * question {@code :focus-within} answers for a container.
         *
         * <p>A pseudo-class cannot express it: {@code :focus-within} is true for ANCESTORS of the
         * focus owner, and a rail button is nowhere near the panel it opens — it is in a different
         * subtree entirely. So the relationship is by ID, and the walk stops at the FIRST
         * ViewContainer found so a panel nested inside another cannot light both their icons.</p>
         */
        private boolean isPanelFocused() {
            UIDocument window = document();
            if (window == null) return false;
            for (UIElement e = window.focus().focused(); e != null; e = e.parentElement()) {
                if (e instanceof ViewContainer container) return typeId.equals(container.containerId());
            }
            return false;
        }

        /** Its icon and the element it is drawn on, retained so the focused state can flip its variant. */
        @Nullable
        CgUiImage.Icon glyph;
        @Nullable
        UIElement glyphSlot;

        void revalidate() {
            boolean open = workbench.toolWindowManager().isPanelShown(typeId);
            boolean focused = isPanelFocused();
            if (open == lastKnownOpen && focused == lastKnownFocused) return;
            lastKnownOpen = open;
            lastKnownFocused = focused;
            // A CLASS, not a pseudo-class -- the engine re-evaluates a pseudo-class on its terms and
            // this state depends on an element in a different subtree, so nothing would ever tell it
            // to look again. The same reason the search toggles use a state.
            setState(PANEL_FOCUSED_STATE, focused);
            // AND THE ICON FLIPS TO ITS DARK DRAWING, because the focused chip is the ACCENT in both
            // themes -- so in a light theme this button is the one place on screen where a light-theme
            // icon is being asked to sit on a dark ground, and the two-tone toolwindow icons go muddy on
            // it. IntelliJ ships problems_dark.svg and selects it for exactly this state.
            //
            // Only the palette icons care: a currentColor mark takes the button's own `color`, which the
            // panel-focused rule already sets to white, so it needs nothing from here. Calling this
            // for both kinds is harmless -- an icon with no dark variant on disk falls back to its base
            // file, which is how a variant-neutral icon ships once.
            if (glyph != null && glyphSlot != null) {
                CgUiImage shown = glyph.variant(focused ? FileIconTheme.Variant.DARK : null);
                StyleGroup.defaultPipeline(glyphSlot.getStyle().getGeneralGroup(), g -> g.overlay(shown));
            }
            invalidateStyleMatch();
        }
    }

    private static void applyIcon(Button button, @Nullable String iconName) {
        CgUiImage.Icon glyph = CgUiImage.findIcon(iconName);
        if (glyph == null) return;
        UIElement slot = new UIElement();
        // Unhittable, so the press lands on the button rather than on its own icon -- click-focus targets
        // the exact element hit, never the nearest focusable ancestor.
        slot.setHitTest(false);
        StyleGroup.defaultPipeline(slot.getStyle().getGeneralGroup(), g -> g.overlay(glyph));
        button.setPreIcon(slot);
        if (button instanceof ItemButton item) {
            item.glyph = glyph;
            item.glyphSlot = slot;
        }
    }
}
