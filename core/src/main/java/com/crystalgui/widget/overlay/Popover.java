package com.crystalgui.widget.overlay;

import java.util.function.Supplier;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.box.Box;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.ui.dom.*;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.AnchoredPlacement;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;

/**
 * A light-dismissable, anchored, top-layer popup — the web's <b>Popover API</b>.
 *
 * <p>The shared base under menus, dropdowns and context menus. Everything those widgets need beyond
 * their own content is here: promotion, anchored placement that tracks its anchor, Escape, and
 * click-outside-to-close.</p>
 *
 * <h3>A base class, not an attribute — and the divergence is deliberate</h3>
 * <p>On the web {@code popover} is an <em>attribute</em> usable on any element, the way {@code inert} is.
 * Here it is a class, because unlike {@code inert} — which is a single property with subtree semantics —
 * popover-ness is a bundle of <em>behaviour</em> (show/hide, placement, dismissal, focus restore) with no
 * meaning for an element that does not want all of it. Widget-shaped behaviour lives in widget classes in
 * this engine; {@code Tooltip} and {@code Dialog} set that precedent. What genuinely has to be
 * element-level to work — the invoker link that light dismiss consults — <em>is</em> on
 * {@code UIElement}.</p>
 *
 * <h3>{@code AUTO} vs {@code MANUAL}</h3>
 * <p>Straight from the spec, and the distinction is which of the two dismissal mechanisms applies:</p>
 * <ul>
 *   <li>{@link Mode#AUTO} — joins the popover stack. Light-dismissed by a press outside, closed by
 *       Escape, and closes when an unrelated auto popover opens. What a menu wants.</li>
 *   <li>{@link Mode#MANUAL} — neither. Stays open until code closes it. What a persistent inspector
 *       panel or a toast wants.</li>
 * </ul>
 *
 * <h3>Nesting</h3>
 * <p>A popover opened from inside another (a submenu) does not dismiss its parent, and pressing outside
 * both closes the chain from the top down. That falls out of {@link com.crystalgui.ui.service.Dismiss#lightDismiss} finding the
 * target's innermost popover ancestor — see there for why the invoker counts as part of the popover.</p>
 */
public class Popover extends UIElement {

    public static final Name NAME = Name.of("popover");

    /** The slot a popover with parts of its own shows its light children through: {@code popover::part(popover-content)}. */
    public static final String CONTENT_PART = "popover-content";

    public static final State<Popover, Mode> MODE =
            State.of("mode", StateTypes.enumOf(Mode.class), Popover::getMode, Popover::setMode, Mode.AUTO)
                    .describedAs("Auto closes on a click outside or Escape; Manual closes only when code says so.");

    public static final WidgetContract<Popover> CONTRACT = WidgetContracts.register(
            WidgetContract.of(Popover.class, "popover")
                    .state(MODE)
                    .withDescribedChildren()
                    .build());



    public enum Mode {
        /** Light dismiss + Escape, and part of the popover stack. */
        AUTO,
        /** Dismissed only by code. */
        MANUAL
    }

    /** Emitted after the popover closes, however it closed. */
    public final Signal.Action onClosed = new Signal.Action();

    @Getter
    private Mode mode = Mode.AUTO;

    @Getter
    private boolean open;

    /** Whether it shows its open look: from its first frame with a box, or always when presented inline. */
    private boolean shown;

    /** Which side of the anchor to prefer. Flipping and clamping are {@link AnchoredPlacement}'s job. */
    @Getter
    @Setter
    private AnchoredPlacement.Side preferredSide = AnchoredPlacement.Side.BOTTOM;

    /** How the popup lines up with its anchor across the main axis; centred by a subclass that hangs off a button. */
    private AnchoredPlacement.CrossAlign crossAlign = AnchoredPlacement.CrossAlign.START;

    /** How this lines up with its anchor along the side it opens on: centred, as a launcher over its button, or from its start. */
    public final void setCrossAlign(AnchoredPlacement.CrossAlign align) {
        this.crossAlign = align == null ? AnchoredPlacement.CrossAlign.START : align;
    }

    /**
     * What this was opened from without being its invoker: a context menu's site. Opening closes only the popovers it is
     * not inside, so a menu over a field in a launcher leaves the launcher open; a press on it still closes the menu.
     */
    @Nullable
    private UIElement openedWithin;

    /** @see #openedWithin */
    void openedWithin(@Nullable UIElement within) {
        this.openedWithin = within;
    }

    /** Whether placement fits this to the room beside its anchor rather than letting it cover the anchor. @see #fitsRoom */
    private boolean fitsRoom;

    /**
     * Never covers its anchor: opens on the side with room, or the roomier one, its {@code max-height} that room. For a
     * popover whose content scrolls, such as a list; one that cannot shrink is cut off instead.
     *
     * <pre>{@code
     * new Popover().fitsRoom(true);
     * }</pre>
     */
    public Popover fitsRoom(boolean fits) {
        this.fitsRoom = fits;
        if (!fits) dropRoom();
        return this;
    }

    /** Takes back the maximum that fitting wrote. */
    private void dropRoom() {
        getStyle().removeCandidates(LayoutProperties.MAX_HEIGHT, slot -> slot.origin() == StyleOrigin.INLINE);
        getStyle().removeCandidates(LayoutProperties.MAX_WIDTH, slot -> slot.origin() == StyleOrigin.INLINE);
    }

    /** Whether placement writes this popover's width as its anchor's. @see #matchesAnchorWidth */
    private boolean matchesAnchorWidth;

    /**
     * As wide as its anchor, as CSS's {@code width: anchor-size(width)}: a list under a text field, as Discord's
     * emoji list. Content wider than that scrolls sideways in a scroller; narrower content fills it. A sheet's
     * {@code min-width} and {@code max-width} still hold, so one under a very narrow anchor stays readable. No effect when
     * opened at a point.
     *
     * <pre>{@code
     * new Popover().matchesAnchorWidth(true);
     * }</pre>
     */
    public Popover matchesAnchorWidth(boolean matches) {
        this.matchesAnchorWidth = matches;
        return this;
    }

    /** Whether this draws at the screen's and desktop's scale whatever the app's zoom. @see #ignoresPageZoom */
    private boolean ignoresPageZoom;

    /**
     * Draws at one size whatever the application is zoomed to, as a browser's context menus and autofill lists do. For a
     * picker or a list too large to grow with the page.
     *
     * <pre>{@code
     * Popover palette = new Popover().ignoresPageZoom(true);
     * palette.showFor(button, button);      // the same size at 100 % and at 200 %
     * }</pre>
     *
     * <p>A document's zoom has two parts, {@code StyleEngine.setZoom(device, page)}: the device's (the screen's scale
     * times the desktop's) and the page's (the application's own). While open, this gives itself a CSS
     * {@code zoom: 1 / page}; zoom multiplies down the tree, so the two cancel and everything inside, lengths and fonts
     * alike, is laid out at the device scale. It still follows:</p>
     * <ul>
     *   <li>the screen's and the desktop's scale, so it is not tiny on a 175 % screen;</li>
     *   <li>a {@code zoom} an author sets on an element it is inside.</li>
     * </ul>
     *
     * <p>Easy to get wrong:</p>
     * <ul>
     *   <li>The {@code zoom} is written inline, so one set on this popover by a sheet or by Java is overridden.</li>
     *   <li>Set it on the outermost popover only: those inside it are already at the device scale.</li>
     *   <li>Its {@code width}, {@code max-height} and other lengths are in its own pixels, not the page's: an anchor's
     *       size read in Java is converted by {@code box.zoom()}, as {@link AnchoredPlacement#anchorRectInRoot} does.</li>
     *   <li>No stylesheet can say this: CSS has no value for the page's zoom.</li>
     * </ul>
     */
    public Popover ignoresPageZoom(boolean ignores) {
        this.ignoresPageZoom = ignores;
        return this;
    }

    private void applyPageZoom() {
        UIDocument document = document();
        if (!ignoresPageZoom || document == null) return;
        float zoom = 1f / document.styles().pageZoom();
        // Once: inside a popover that already undid it, there is nothing left to undo
        for (UIElement above = parentElement(); above != null; above = above.parentElement()) {
            if (above instanceof Popover popover && popover.ignoresPageZoom) zoom = 1f;
        }
        getStyle().getGeneralGroup().set(StyleOrigin.INLINE, StylePropertyRegistry.ZOOM, zoom);
    }

    /** Gap between anchor and popup, in logical px. */
    @Getter
    @Setter
    private float offset = 0f;

    /**
     * Which side of its anchor this opens on, and how far off it.
     *
     * <p>A popover attached to something at the edge of the window must not rely on the flip to save it.
     * {@code ProcessesPopover} hangs off the status bar, where {@code BOTTOM} has no room
     * at all — it flipped, and it flipped to a position flush against the bar, so the list appeared to be
     * growing out of the thing it was covering. Naming the side and a gap says what was meant instead of
     * depending on the fallback to arrive at it.</p>
     */
    public final void setPreferredSide(AnchoredPlacement.Side side, float gap) {
        this.preferredSide = side == null ? AnchoredPlacement.Side.BOTTOM : side;
        this.offset = gap;
    }

    /** Set when anchored to an element; null when anchored to a bare point (a context menu). */
    @Nullable
    private UIElement anchor;

    /** What this hangs off, or null at a bare point. */
    @Nullable
    final UIElement anchor() {
        return anchor;
    }
    private float pointX, pointY;
    /** @see #clears */
    private float pointClears;
    private boolean anchoredToPoint;
    /** Asked for the point at each placement; null for a fixed one. */
    @Nullable
    private Supplier<float[]> pointSource;
    /** The page's zoom the point was given at, so a fixed one keeps its place on screen; 0 until first placed. */
    private float pointZoom;

    /** True once {@link #moveTo} has been called — the popup is where the user put it, not where its
     * anchor says. Cleared by every show, so this survives a drag but not a reopen. */
    @Getter
    private boolean freelyPositioned;

    /** Whether {@link #focusBeforeOpen} was drawing a focus ring when this opened — see {@link #hide}. */
    private boolean focusBeforeOpenWasVisible;

    /** Focus to hand back on close — the same restore {@code Dialog} does, for the same reason: a menu
     * that swallows your place in the page is worse than one that never took focus. */
    @Nullable
    private UIElement focusBeforeOpen;

    /** Whether closing hands focus back. @see #restoresFocus */
    private boolean restoresFocus = true;

    /**
     * Whether closing hands focus back to what held it when this opened. On by default, which is what a menu
     * wants. Off for a popup that never takes focus — a field's suggestion list — where the "restore" lands on the
     * field the person just clicked away from.
     *
     * <pre>{@code
     * Popover suggestions = new Popover().restoresFocus(false);   // closing on blur must not refocus the field
     * }</pre>
     */
    public Popover restoresFocus(boolean restore) {
        restoresFocus = restore;
        return this;
    }

    private boolean placementTickerRunning;

    /**
     * Whether placement has actually written a position yet.
     *
     * <p><b>A popup is DRAWN on the frame it opens, and on that frame it has never been laid out</b> —
     * so {@code AnchoredPlacement} has no width or height to flip and clamp against and returns
     * without writing anything, leaving the popup at its containing block's origin: the top-left
     * corner of the top layer. The next frame's post-layout hook puts it right, which is a visible
     * jump from the corner to the anchor.</p>
     *
     * <p>The old engine did not have this: {@code onLayoutChanged} fired INSIDE the layout loop, so a
     * placement write re-dirtied layout and settled within the same frame. This engine lays out once
     * with no feedback into it — a post-layout hook may move a box and may not add one — so the write
     * lands on the following frame by construction, and the only honest answer is not to PAINT an
     * unplaced popup. One frame of nothing is what every toolkit shows; one frame in the corner is
     * what none of them does.</p>
     */
    private boolean placed;

    /**
     * Where an unplaced popup is laid out.
     *
     * <p>Far enough off that no viewport can show it, and a POSITION rather than an opacity or a
     * {@code display}. Opacity was tried and does not work: the sheets transition it, so writing 0
     * eases DOWN from 1 and the unplaced frame is still drawn at about 0.9 — in the corner.
     * {@code display: none} is worse, because a popup with no box is one placement can never measure,
     * which makes the state permanent. Off-screen lays out, gets a box, and is measured and placed by
     * the post-layout hook before the frame after it.</p>
     */
    private static final float UNPLACED = -1e5f;

    /** When this was last shown, on {@code UIDocument}'s monotonic show sequence — see
     * {@link com.crystalgui.ui.service.Dismiss#lightDismiss(UIElement, int)}. */
    @Getter
    private int lastShownSeq;

    /**
     * This popover's shadow tree, for a subclass with parts of its own ({@code Menu}'s item column).
     *
     * <p>A bare {@code Popover} has none: its content IS the caller's, so light children are exactly
     * right and a slot would be a box in the way. The root is created on first ask, which is what
     * lets a subclass add parts without every plain popover paying for one.</p>
     */
    protected final ShadowRoot shadow() {
        if (shadowRoot() == null) {
            ShadowRoot root = attachShadow();
            // The caller's content still has to appear, so the default slot goes in FIRST -- a shadow
            // tree with no slot hides every light child, silently.
            UISlot content = new UISlot();
            content.set(Attribute.PART, CONTENT_PART);
            root.append(content);
        }
        return shadowRoot();
    }

    public Popover() {
        this(NAME);
    }

    /** For a subclass that is its own kind — {@code Menu}. See {@link Button#Button(Name, String)}. */
    protected Popover(Name name) {
        super(name);
        // Closed popovers are display:none — out of layout, unpainted and unhittable in one property,
        // exactly as a closed popover is on the web.
        applyOpenState();
    }

    /**
     * <b>Always</b> — a resizable popover gets all eight handles.
     *
     * <p>This used to answer {@code false}, and the reason was real rather than cautious:
     * {@link AnchoredPlacement} is the single writer of {@code left} and {@code top} on an anchored popup,
     * a leading handle moves the box by writing exactly those, and two writers means the handle and the
     * placement fight every frame. What the constraint bought was the trailing three — bottom, right and
     * the corner — which is CSS's own default grabber, so it looked like a convention rather than a
     * limitation and went unquestioned.</p>
     *
     * <p><b>{@link #moveTo} dissolves it.</b> It does not add a second writer; it <em>hands ownership
     * over</em>, and {@link #reposition()} goes quiet from that point on — so there is still exactly one
     * writer at any moment, which is the property the refusal was protecting. {@link #applyResizeOrigin}
     * routes the leading edges through it, and re-showing re-anchors, so a popup resized from the top does
     * not open detached forever afterwards.</p>
     */
    @Override
    public boolean canMoveResizeOrigin() {
        return true;
    }

    public Popover setMode(Mode mode) {
        Mode next = mode == null ? Mode.AUTO : mode;
        if (next == this.mode) return this;
        this.mode = next;
        // Contracted state: whether this dismisses on a click outside is the server's to decide, and a
        // change made after the window opened reached nobody.
        notifyStateChanged();
        return this;
    }

    // ── Show / hide ─────────────────────────────────────────────────────────

    /** Opens anchored to an element — a dropdown under its button. {@code invoker} is what the user
     * pressed, and is excluded from light dismiss so the press that opens it cannot also close it. */
    public Popover showFor(UIElement anchor, @Nullable UIElement invoker) {
        this.anchor = anchor;
        // Self-attaching, so no caller has to remember. This is what makes Menu.addSubmenu's
        // "the caller parents the child" contract stop being a trap -- a submenu is always shown FOR its
        // parent item, which is in the tree by definition.
        attachIfNeeded(anchor);
        this.anchoredToPoint = false;
        this.freelyPositioned = false;
        setOpener(invoker != null ? invoker : anchor);
        return open();
    }

    /**
     * Opens at a point in <b>root space</b> — a context menu at the pointer. Same primitive as
     * {@link #showFor}, with a zero-sized anchor; see {@link AnchoredPlacement#placeAtPoint}.
     *
     * <p><b>Pass {@code null} for {@code invoker} unless the popup genuinely toggles.</b> An invoker is
     * excluded from light dismiss, which is what a toggle button needs — otherwise its own press would close
     * the menu it just opened. A context menu is not a toggle: naming its trigger surface as the invoker
     * makes that whole surface unable to dismiss the menu, so left-clicking the very area you right-clicked
     * does nothing. (Observed exactly that way.) Nothing is lost by passing {@code null}: a popover opened
     * during a press is already protected from that press by
     * {@link com.crystalgui.ui.service.Dismiss#lightDismiss(UIElement, int)}.</p>
     */
    public Popover showAt(float rootX, float rootY, @Nullable UIElement invoker) {
        this.pointX = rootX;
        this.pointY = rootY;
        this.pointClears = 0f;
        this.pointSource = null;
        this.pointZoom = 0f;
        this.anchoredToPoint = true;
        this.anchor = null;
        this.freelyPositioned = false;
        setOpener(invoker);
        return open();
    }

    /**
     * As {@link #showAt(float, float, UIElement)}, at a point that moves: {@code point} is asked at every placement, so
     * the popover follows what it was opened on through a scroll or a zoom. A caret's list or picker.
     *
     * <pre>{@code
     * popover.showAt(() -> {
     *     float[] at = editor.visibleAnchorInWindow(offset);   // {x, y, line height}, or null out of view
     *     return at == null ? null : new float[] {at[0], at[1] + at[2]};
     * }, editor);
     * }</pre>
     *
     * <ul>
     *   <li>{@code point} gives {@code {x, y}} in the document's pixels, and must give one now.</li>
     *   <li>While it gives null the popover stays where it last was.</li>
     * </ul>
     */
    public Popover showAt(Supplier<float[]> point, @Nullable UIElement invoker) {
        float[] now = point.get();
        showAt(now[0], now[1], invoker);
        pointSource = point;
        return this;
    }

    /**
     * Puts this popover in the tree if it is not there, next to whatever it is being shown from.
     *
     * <p><b>A popover that can be shown but is not attached is a trap, and it caught this codebase four
     * times in one afternoon.</b> Promotion needs a node in the tree, so every caller had to remember to
     * parent one first — and the failure arrives a frame later, from inside a hover ticker, with nothing
     * in the stack naming the show that caused it. Submenus made it worse: {@link Menu#addSubmenu}
     * deliberately does not parent its child, so a caller had to know to attach each one separately.</p>
     *
     * <p>Attaching on demand removes the requirement rather than documenting it. {@link #hostFor} picks
     * the nearest ancestor that accepts children, so the popover lands beside the thing it belongs to and
     * inherits its cascade — which is where a caller doing this by hand should have put it anyway.</p>
     */
    protected void attachIfNeeded(@Nullable UIElement near) {
        // parent(), not getParent(): at the top of a shadow tree, such as a dropdown's menu, the parent is its root
        if (parent() != null || near == null) return;
        UIDocument window = near.document();
        if (window == null) return;
        hostFor(window, near).append(this);
    }

    /**
     * Whether there is anything worth putting on screen — asked once, at the moment of opening.
     *
     * <p>A popover holding arbitrary content always has something; {@link Menu} answers for its rows, so
     * a context menu whose every contributor declined shows nothing rather than an empty box. Override
     * this rather than each {@code show} method: both entry points route through one {@code open()}.</p>
     *
     * <pre>{@code
     * @Override protected boolean hasContentToShow() { return getItemCount() > 0; }
     * }</pre>
     */
    protected boolean hasContentToShow() {
        return true;
    }

    private Popover open() {
        // AN EMPTY POPUP IS NOT A POPUP. Right-clicking a status bar with no entries registered opened a
        // 120x10 rounded sliver -- the menu's own padding with nothing between it. Refused here rather
        // than at each caller, because the callers that can produce one are every menu built from a
        // registry, and each would need the same three lines.
        if (!hasContentToShow()) return this;
        UIDocument window = document();
        if (window == null) throw new IllegalStateException(
                "A Popover must be attached to a window before it can be shown"
                        + " — and it could not attach itself, because " + (anchor == null
                        ? "it has no anchor to find a host from. Add it to the tree, or show it with an"
                                + " anchor that is already in one."
                        : "its anchor is not in a window either."));
        // Bumped for a re-show too, not just a first open: a context menu re-shown at a new position by a
        // press must be exempt from that press's light dismiss, or right-clicking elsewhere closes it instead
        // of moving it.
        lastShownSeq = window.dismiss().recordShown(this);

        if (open) { // already showing: re-anchor and raise, rather than making the caller close first
            reposition();
            document().promote(this, host());
            if (mode == Mode.AUTO) window.dismiss().pushAutoPopover(this);
            return this;
        }

        // Anything unrelated that is already open goes first. Nesting survives because a popover opened
        // from inside another has that one as its popover ancestor.
        if (mode == Mode.AUTO) {
            window.dismiss().lightDismiss(opener() != null ? opener() : openedWithin != null ? openedWithin : this);
        }

        open = true;
        if (hitTestOffForClose) {
            hitTestOffForClose = false;
            setHitTest(true);
        }
        // A RE-SHOW STARTS UNPLACED TOO: hide() may have left the popup detached and its box with it,
        // so the first frame of the second open has exactly the problem the first one had.
        placed = freelyPositioned;
        // OFF-SCREEN FIRST, on the same channel placement itself uses. `open()` runs during input
        // dispatch, so the first layout of this popup is the very next one -- and placement cannot
        // have run yet, because it flips and clamps against a width and height that do not exist
        // until that layout has happened. Without this the popup is laid out at its containing
        // block's origin and DRAWN there: a menu in the top-left corner for exactly one frame.
        if (!placed) {
            StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                    l -> l.left(UNPLACED).top(UNPLACED));
        }
        applyOpenState();
        document().promote(this, host());
        if (mode == Mode.AUTO) {
            window.dismiss().pushAutoPopover(this);
            window.dismiss().pushCloseWatcher(this);
        }

        focusBeforeOpen = window.focus().focused();
        // Captured WITH its ring state — see hide(). Read now, because opening this popover is about to
        // take focus away and the flag goes with it.
        focusBeforeOpenWasVisible = focusBeforeOpen != null && focusBeforeOpen.isFocusVisible();
        onOpened();
        startPlacementTicker();
        reposition();
        return this;
    }



    /**
     * Somewhere legal to parent a popup, near {@code source}.
     *
     * <p><b>The window root is not a safe answer, and assuming it was is a shipped crash.</b>
     * {@code TopLayer.add} refuses an element that is not already attached, so a popover has to be
     * parented before it can be promoted — and every call site reached for {@code ui.rootElement}. That
     * works right up until the root is a composite: {@code Crystal} returns
     * {@code acceptsPublicChildren() == false}, so right-clicking the Project panel threw
     * {@code UnsupportedOperationException} out of the mouse-down dispatch.</p>
     *
     * <p>Walking outward from the source to the first element that accepts children is the right answer
     * rather than merely a working one. Promotion reparents the <em>Taffy</em> node to the root anyway, so
     * the DOM parent decides only cascade inheritance and lifetime — and both of those are better served
     * by the nearest legal ancestor than by the root. A menu opened inside a themed panel inherits that
     * panel's colours, and it goes away when the panel does.</p>
     *
     * @param near where the popup belongs, usually the element that was clicked. Null falls back to the
     *             root, which is correct for a window-level popup like the command palette
     */
    public static UIElement hostFor(UIDocument window, @Nullable UIElement near) {
        return window.overlayHost(near);
    }

    /**
     * Draws this popover as it looks open, where it stands in its parent's flow — a picture of one, for a
     * Library card or a style guide.
     *
     * <pre>{@code
     * Menu menu = new Menu();
     * menu.addItem("Cut");
     * card.append(menu.presentInline());
     * }</pre>
     *
     * <p>Only the appearance: nothing is promoted, placed, dismissed or focused, and {@link #isOpen()} stays
     * false, so {@link #hide()} has nothing to undo. Do not {@code show} a popover presented this way.</p>
     */
    public Popover presentInline() {
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).positionType(TaffyPosition.RELATIVE));
        setShown(true);
        return this;
    }

    /** {@code :open}: from its first frame with a box, not from {@link #show()}, so a sheet's fade in plays. */
    @Override
    public boolean matchesOpen() {
        return shown;
    }

    @Override
    public boolean isPopoverOpen() {
        return shown;
    }

    private void setShown(boolean value) {
        if (shown == value) return;
        shown = value;
        invalidateStateMatch(PseudoClasses.OPEN);
        invalidateStateMatch(PseudoClasses.POPOVER_OPEN);
    }

    /**
     * Where it is hosted while open, for what belongs under part of the shell rather than above everything: null is
     * the top layer. @see UIDocument#promote(UIElement, UIElement)
     */
    @Nullable
    protected UIElement host() {
        return null;
    }

    /** Hook for subclasses to move focus inside, once the popover is open and promoted. */
    protected void onOpened() {}

    /** Closes and hands focus back to whatever held it beforehand. */
    /**
     * Declares this popover <b>single-use</b>: it leaves the tree once it has finished hiding.
     *
     * <pre>{@code
     * Popover palette = new Popover().removeWhenHidden();
     * palette.showFor(button, button);   // built afresh on every press, and gone after each
     * }</pre>
     *
     * <p>For a popover built per opening. {@link #hide} keeps a popover parented so it can be shown again,
     * so one built per press and never removed stays in the tree, hidden, for as long as its host lives.
     * The same rule as {@code Dialog.removeWhenClosed}, and it waits for the close fade the same way.</p>
     */
    public Popover removeWhenHidden() {
        removeWhenHidden = true;
        // ALREADY CLOSED, perhaps still fading: it leaves once that has landed
        if (!open && parent() != null) removeOnceItHasGone();
        return this;
    }

    /** @see #removeWhenHidden() */
    private boolean removeWhenHidden;

    /** Set by {@link #hide} while a closing box may still be laid out, and undone by the next show. */
    private boolean hitTestOffForClose;

    private void demoteOnceItHasGone(UIDocument window) {
        if (get(Attribute.HIT_TEST)) {
            hitTestOffForClose = true;
            setHitTest(false);
        }
        window.scheduler().afterLayout(this, (delta, self) -> {
            if (open) { self.disconnect(); return; }
            if (box() != null) return;
            window.demote(this);
            { self.disconnect(); return; }
        });
    }

    /** Leaves the tree on the first frame this popover has no box, which is when its fade has landed. */
    private void removeOnceItHasGone() {
        UIDocument window = document();
        if (window == null) {
            removeSelf();
            return;
        }
        window.scheduler().afterLayout(this, (delta, self) -> {
            if (open) { self.disconnect(); return; }
            if (box() != null) return;
            removeSelf();
            { self.disconnect(); return; }
        });
    }

    public Popover hide() {
        if (!open) return this;

        // Everything stacked above this goes too — the spec's "hide all popovers until". Closing a parent
        // menu while its submenu stayed open would leave the child orphaned in the top layer, still painting
        // and still taking Escape, with nothing left to explain where it came from. Runs while this popover
        // is STILL in the stack, so it is found as their ancestor and only the ones above it are closed.
        UIDocument openWindow = document();
        if (openWindow != null && mode == Mode.AUTO) openWindow.dismiss().lightDismiss(this);

        open = false;
        applyOpenState();
        // DEMOTED ONCE ITS BOX HAS GONE, so a sheet that names `display` in its transition list fades it out
        // where it was, as a dialog does; with no fade the box goes on the next layout. Unhittable meanwhile.
        // NULL WHEN HIDDEN FROM A DETACH, which already demoted it: closing a window with a menu open.
        if (openWindow != null) demoteOnceItHasGone(openWindow);
        setOpener(null);

        UIDocument window = document();
        if (window != null) {
            window.dismiss().popAutoPopover(this);
            window.dismiss().popCloseWatcher(this);
            if (restoresFocus && focusBeforeOpen != null && focusBeforeOpen.document() == window) {
                // Hand back the focus RING exactly as it was, rather than deciding afresh.
                //
                // requestFocus is PROGRAMMATIC and therefore always rings. Using it unconditionally meant
                // creating a node from the create menu outlined the ENTIRE GraphView — the canvas had
                // been focused by a CLICK (no ring), and closing the menu silently promoted that to a
                // keyboard-style focus it never had.
                //
                // Deriving it from the policy instead is the trap this replaced: FocusPolicy.CLICK IS
                // tabbable (only CLICK_NOT_TABBABLE is not), so "is it tabbable?" answers yes for the
                // canvas and rings it anyway. How focus was ACQUIRED is the only thing that settles it,
                // and the element already records that as :focus-visible — so remember it and put it
                // back. A popover opened from a button the user tabbed to still returns the ring.
                if (focusBeforeOpenWasVisible) {
                    window.focus().requestFocus(focusBeforeOpen);
                } else {
                    window.focus().requestPointerFocus(focusBeforeOpen);
                }
            }
        }
        focusBeforeOpen = null;
        focusBeforeOpenWasVisible = false;
        anchor = null;

        onClosed.emit();
        if (removeWhenHidden) removeOnceItHasGone();
        return this;
    }

    /**
     * The popover this one was opened from, or {@code null} if it is the root of its chain.
     *
     * <p>Derived from the invoker rather than stored, because the invoker is already the relationship that
     * dismissal reasons about — a second, parallel parent link could disagree with it. Found by walking the
     * invoker's ancestors, so a submenu opened from a row inside a menu resolves to that menu.</p>
     */
    @Nullable
    public Popover parentPopover() {
        for (UIElement el = opener(); el != null; el = el.parentElement()) {
            if (el instanceof Popover popover && popover != this && popover.isOpen()) return popover;
        }
        return null;
    }

    /**
     * Closes this popover <b>and every popover it was opened from</b> — the whole chain, innermost first.
     *
     * <p>This is what activating a leaf item must do, and the distinction from {@link #hide()} is the whole
     * point: {@code hide()} closes this one and its descendants, which for a submenu leaves the parent menu
     * standing. The ARIA menu pattern is explicit that activating a menuitem "closes the menu" — the menu,
     * not the submenu — and every native menu collapses the full chain the same way. Escape is the operation
     * that peels one level; choosing something is not.</p>
     *
     * <p>The chain is collected <em>before</em> anything closes, because {@link #hide()} clears the invoker
     * link that {@link #parentPopover()} walks — gathering as it went would lose the rest of the chain after
     * the first step.</p>
     */
    public void hideChain() {
        List<Popover> chain = new ArrayList<>();
        chain.add(this);
        for (Popover parent = parentPopover(); parent != null && parent.continuesChain();
             parent = parent.parentPopover()) {
            chain.add(parent);
        }
        for (Popover popover : chain) popover.hide();
    }

    /**
     * Whether {@link #hideChain} keeps climbing past this popover — false here, true for a {@code Menu}.
     *
     * <p>{@link #parentPopover} answers the nearest open popover above the opener, which is the menu a
     * submenu hangs off <b>and equally</b> any popover the menu merely sits inside. Those are not the same
     * relationship: a dropdown inside a dialog, a style lab or a panel popup is CONTAINED by it rather than
     * a level of it, and no toolkit shuts the dialog because you picked something from a select in it.
     * Climbing indiscriminately did exactly that — choosing a face closed the type lab around it.</p>
     */
    protected boolean continuesChain() {
        return false;
    }

    /**
     * The close-watcher hook — Escape, and the target of {@link com.crystalgui.ui.service.Dismiss#lightDismiss}.
     *
     * <p>Only {@code AUTO} responds, which is the whole of the mode distinction: a {@code MANUAL} popover
     * declines and Escape falls through to whatever is underneath it in the stack.</p>
     */
    @Override
    public boolean requestClose() {
        if (!open || mode != Mode.AUTO) return false;
        hide();
        return true;
    }

    private void applyOpenState() {
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.display(open ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
        if (open) {
            // THE OPEN LOOK ON THE FIRST FRAME WITH A BOX, not this one, as a dialog's: a box coming out of
            // `display: none` has no earlier opacity, so the sheet's fade in snapped. `:open` is held off
            // until then too, since it is what the sheet keys the fade on; isOpen() stays true for logic.
            setShown(false);
            revealAfterLayout();
        } else {
            setShown(false);
            // AND CLOSING DOES NOT. The subtree is display:none by the line above, so nothing will read
            // a descendant's computed style before the next open re-adds the class and re-matches them
            // all. A picker with a full result list is 345 elements, and re-matching them on the way out
            // cost 443 rematches and 566 layout nodes on the frame that dismisses it.
            // @see UIElement#removeClassWithoutRematchingSubtree
            // No subtree-sparing variant on this engine, and none is needed: a class change marks
            // THIS node and its own exposed parts, never a subtree, so the cost the old method
            // existed to dodge is not there to dodge.
        }
    }

    /**
     * Lets {@code :open} and {@code :popover-open} through, on the first frame this
     * popover has a box.
     * RECURSES, and must: a rule keyed through either decides what every descendant looks like.
     */
    private void revealAfterLayout() {
        UIDocument window = document();
        if (window == null) {
            reveal();
            return;
        }
        window.scheduler().afterLayout(this, (delta, self) -> {
            if (!open) { self.disconnect(); return; }
            if (box() == null) return;
            reveal();
            { self.disconnect(); return; }
        });
    }

    private void reveal() {
        setShown(true);
    }

    // ── Placement ───────────────────────────────────────────────────────────

    /**
     * Moves this popup to a point in root space and <b>detaches it from its anchor</b> — what a drag on a
     * title bar calls.
     *
     * <p>This does not break the "only {@code AnchoredPlacement} writes {@code left}/{@code top} on an
     * anchored popup" rule; it is how a popup stops being anchored. {@link #reposition()} goes quiet from
     * here on, so there is still exactly one writer at any moment — which is the property that mattered.
     * Without the handover the placement ticker simply overwrites the drag every frame and the popup
     * appears nailed down.</p>
     *
     * <p>Re-showing re-anchors: {@link #showFor} and {@link #showAt} both clear this, so a menu you moved
     * once does not open in that spot forever afterwards.</p>
     */
    public Popover moveTo(float rootLeft, float rootTop) {
        freelyPositioned = true;
        // Off its anchor, there is no side for it to fit
        if (fitsRoom) dropRoom();
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.left(rootLeft).top(rootTop));
        return this;
    }

    /**
     * Whether {@link #moveTo} has taken this popup off its anchor.
     *
     * <p>Matters most to a subclass that <b>overrides</b> {@link #reposition()}: the base implementation
     * returns early on this, and an override that forgets to overwrites the user's drag on the very next
     * tick — the popup follows the pointer and snaps back, every frame, which reads as the drag not being
     * implemented rather than as being fought.</p>
     *
     * <p>Public rather than protected because it is also the only <em>observable</em> of a move: whether a
     * popup is still anchored is not derivable from its box, since an anchored one and a dragged one can
     * be in the same place. {@code NodeCreationMenuTest} asserts on exactly that.</p>
     */
    public boolean isFreelyPositioned() {
        return freelyPositioned;
    }

    /**
     * A leading-edge resize moves the origin, and here that means <b>handing over from the anchor</b>.
     *
     * <p>The base writes {@code left}/{@code top} directly, which on an anchored popup is the one thing
     * nothing else may do: {@link AnchoredPlacement} is the single writer, and {@link #reposition()} would
     * overwrite the drag on the very next tick — the top edge would follow the pointer for one frame and
     * snap back, every frame. {@link #moveTo} is the legal route, and it is legal precisely because it
     * transfers ownership rather than competing for it. Same handover a drag on the body uses; this is the
     * other gesture that moves a popup.</p>
     */
    @Override
    public void applyResizeOrigin(float left, float top) {
        moveTo(left, top);
    }
    /**
     * What it was opened at is under a line of text this tall: opening upwards, it ends above the line and not over it.
     *
     * <pre>{@code
     * popover.showAt(x, y + lineHeight, null).clears(lineHeight);   // after showAt, which forgets it
     * }</pre>
     */
    public Popover clears(float lineHeight) {
        this.pointClears = lineHeight;
        reposition();
        return this;
    }

    /** What this lies beside, in the document's space: {@code anchor}'s own box, unless a subclass lines up with more. */
    @Nullable
    protected AnchoredPlacement.Rect anchorRect(UIElement anchor, UIDocument document) {
        return AnchoredPlacement.anchorRectInRoot(anchor, document);
    }

    /** Re-runs placement against the current anchor. */
    public void reposition() {
        if (!open) return;
        applyPageZoom();
        if (freelyPositioned) return;
        if (anchoredToPoint) {
            UIDocument document = document();
            if (document == null) return;
            float zoom = document.styles().layoutZoom();
            float[] now = pointSource == null ? null : pointSource.get();
            if (now != null) {
                pointX = now[0];
                pointY = now[1];
                pointZoom = zoom;
            } else if (pointZoom == 0f) {
                pointZoom = zoom;
            }
            float kept = pointZoom / zoom;
            float clears = pointClears * kept;
            AnchoredPlacement.placeInRect(this, new AnchoredPlacement.Rect(pointX * kept, pointY * kept - clears, 0f, clears),
                    preferredSide, getOffset(), AnchoredPlacement.CrossAlign.START, fitsRoom);
        } else if (anchor != null) {
            UIDocument document = document();
            AnchoredPlacement.Rect rect = document == null || anchor.document() != document ? null
                    : anchorRect(anchor, document);
            Box self = box(), root = document == null ? null : document.box();
            if (rect != null && matchesAnchorWidth && self != null && root != null) {
                float width = rect.width() * root.zoom() / self.zoom();
                StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.width(width));
            }
            if (rect != null) AnchoredPlacement.placeInRect(this, rect, preferredSide, getOffset(), crossAlign, fitsRoom);
        } else {
            return;
        }
        // PLACEMENT IS A NO-OP UNTIL THERE IS A BOX, so "was it placed" is a question about the box
        // rather than about having called this. @see #placed
        // Placement writes nothing while there is no box, so "has it been placed" is a question
        // about the box rather than about having called this. @see #UNPLACED
        if (!placed && box() != null) placed = true;
    }

    /**
     * Re-place once this element's own box is known.
     *
     * <p>{@code open()} runs before the promoted node has ever been laid out, so at that moment width and
     * height are both 0 — and flipping and clamping are decided by exactly those. Without this hook the
     * first frame is placed as if the popover were a point, and only the next frame's ticker corrects it:
     * a visible one-frame jump. Same hook, same reason, as {@code Tooltip} and {@code UIText}.</p>
     */
    private void startPlacementTicker() {
        if (placementTickerRunning) return;
        UIDocument window = document();
        if (window == null) return;
        placementTickerRunning = true;
        // AFTER LAYOUT, which is what the onLayoutChanged override this replaced was for. Placement
        // flips and clamps against this popover's OWN width and height, and an ordinary hook runs
        // before layout -- so on the opening frame it would place the popover as if it were a point
        // and correct on the next: a visible one-frame jump.
        window.scheduler().afterLayout(this, this::tickPlacement);
    }

    /** Keeps placement current while open, then drops itself. */
    private void tickPlacement(float deltaSeconds, Connection self) {
        if (!open) {
            placementTickerRunning = false;
            { self.disconnect(); return; }
        }
        reposition();
        return;
    }
}
