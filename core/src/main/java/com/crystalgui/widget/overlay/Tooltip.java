package com.crystalgui.widget.overlay;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.State;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.Styleable;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIDocument;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.crystalgui.ui.service.Drag;
import org.joml.Vector2f;

/**
 * A tooltip — an element promoted into the {@linkplain UIElement#document().isPromoted(this) top layer} and kept
 * anchored to another element.
 *
 * <h3>Why this needs the top layer at all</h3>
 * <p>A tooltip's whole job is to draw <em>outside</em> the thing it describes. Before the top layer
 * existed there was no way to do that: {@code drawSubtree} paints depth-first under every ancestor's
 * scissor, so a tooltip on a row inside an {@code overflow: hidden} scroller was clipped to the
 * scroller. Promotion is what lets it escape ancestor clip, opacity and transform — see
 * {@link TopLayer#add}.</p>
 *
 * <h3>Placement</h3>
 * <p>Recomputed <b>every frame</b> from the anchor's current box rather than cached at show time.
 * That is not laziness — an anchor can scroll, animate, or be reflowed by a sibling's text wrapping,
 * and a cached position would silently drift away from it. Cost is a few floats per visible tooltip,
 * and only while one is visible.</p>
 *
 * <p>Placement is below the anchor by default and <b>flips above</b> when there is not enough room
 * below, then clamps horizontally into the containing block. This is the useful subset of the web's
 * CSS Anchor Positioning ({@code position-try-fallbacks}); the full property surface is deliberately
 * not implemented yet.</p>
 *
 * <p><b>No pixel values here.</b> The gap between anchor and tooltip is the tooltip's own
 * {@code margin} from the built-in stylesheet — Java positions it flush to the anchor edge and lets the
 * cascade decide the spacing, per this codebase's rule that widgets write structure, stylesheets
 * write geometry.</p>
 */
public class Tooltip extends UIElement {

    public static final Name NAME = Name.of("tooltip");

    public static final State<Tooltip, String> TEXT =
            State.<Tooltip, String>of("text", StateTypes.STRING,
                            Tooltip::getBaseText, Tooltip::setText, "")
                    .omittedWhen("")
                    .describedAs("The tooltip's text.");

    /**
     * Reads {@code getBaseText} and not {@code getText}, and the difference matters: the displayed text
     * has the resolved accelerator appended, so writing it would send a client its own decoration back
     * and a round trip would append it twice.
     */
    public static final WidgetContract<Tooltip> CONTRACT = WidgetContracts.register(
            WidgetContract.of(Tooltip.class, "tooltip")
                    .state(TEXT)
                    .build());


    /** {@code tooltip::part(label)} in a sheet. */
    public static final String LABEL_PART = "label";

    /** The row holding the label and the shortcut. @see #setShortcut */
    public static final String HEADING_PART = "heading";

    /** The shortcut beside the label, dimmer. @see #setShortcut */
    public static final String SHORTCUT_PART = "shortcut";

    /** The line under the heading. @see #setDescription */
    public static final String DESCRIPTION_PART = "description";

    /**
     * Which side of its anchor the tooltip prefers, and how far off it sits.
     *
     * <h3>Why this is settable rather than always below</h3>
     *
     * <p>Below is right for the common case — a toolbar button, a truncated label — and wrong for anything
     * in a narrow vertical rail. An activity bar button is 16px in a 20px column, so a tooltip below it
     * covers the <em>next</em> button down, which is the one you were about to read. Both editors place a
     * stripe tooltip to the side for exactly that reason.</p>
     *
     * <p>A preference, not an instruction: {@link AnchoredPlacement} still flips to the opposite side when
     * there is no room, so a right-hand rail gets its tooltips on the left without anyone configuring
     * it.</p>
     */
    private AnchoredPlacement.Side side = AnchoredPlacement.Side.BOTTOM;

    /**
     * On a tooltip placed to the LEFT or RIGHT of its anchor rather than above or below it.
     *
     * <p>What the sheet needs to know to stop applying the gap as a vertical margin. Written from the
     * side actually used, not the preference, since {@link AnchoredPlacement} flips.</p>
     */
    public static final String BESIDE_STATE = "beside";

    /** {@code tooltip::part(arrow)}. @see #setArrow */
    public static final String ARROW_PART = "arrow";

    /** On a tooltip with an arrow, which the sheet gives a border an arrow can join. */
    public static final String ARROW_STATE = "arrow";

    /** On a tooltip placed ABOVE its anchor: the sheet turns its gap upward. @see #BESIDE_STATE */
    public static final String ABOVE_STATE = "above";

    /** On a tooltip while it shows, which the sheet fades it in on. */
    public static final String OPEN_STATE = "shown";

    /** Distance from the anchor's edge, in logical pixels. Zero for the flush look a label wants. */
    private float gap;

    public Tooltip setSide(AnchoredPlacement.Side preferred) {
        this.side = preferred == null ? AnchoredPlacement.Side.BOTTOM : preferred;
        return this;
    }

    public Tooltip setGap(float pixels) {
        this.gap = pixels;
        return this;
    }

    @Nullable
    private TooltipArrow arrow;
    private boolean ignoresPageZoom;

    /**
     * Gives the tooltip an arrow pointing at its anchor, on whichever side it ends up: it follows a flip, and stays on
     * the anchor's middle where the tooltip was pushed along an edge. Off by default.
     *
     * <pre>{@code
     * Tooltip.attach(button, "Pakacord!").setSide(AnchoredPlacement.Side.RIGHT).setArrow(true);
     * }</pre>
     *
     * <ul>
     *   <li>The arrow's length is added to the gap, so {@link #setGap} is from its tip.</li>
     *   <li>It takes the tooltip's background colour and border; a gradient or image background it does not follow.</li>
     *   <li>Its size and rounding are {@code tooltip::part(arrow)}'s {@code width}, {@code height} and
     *       {@code border-radius}. The tooltip draws its edge with {@code border}: an {@code outline} would cross it.</li>
     * </ul>
     */
    public Tooltip setArrow(boolean on) {
        if (on == (arrow != null)) return this;
        if (on) {
            arrow = new TooltipArrow();
            arrow.set(Attribute.PART, ARROW_PART);
            shadow.append(arrow);
        } else {
            shadow.remove(arrow);
            arrow = null;
        }
        setState(ARROW_STATE, on);
        return this;
    }

    /**
     * Draws at one size whatever the application is zoomed to, for the tooltip of something that does too.
     *
     * @see Popover#ignoresPageZoom
     */
    public Tooltip ignoresPageZoom(boolean ignores) {
        this.ignoresPageZoom = ignores;
        return this;
    }

    /** The element whose edge this sits against, or null for the anchor's own. @see #setEdgeOf */
    @Nullable
    private UIElement edgeOf;

    /**
     * Sits against {@code bar}'s edge rather than its anchor's, centred on the anchor along it: a
     * button in a bar names itself from the bar's edge, as Windows' taskbar tooltips sit on the taskbar.
     *
     * <pre>{@code
     * Tooltip.attach(button, "Start").setSide(AnchoredPlacement.Side.TOP).setEdgeOf(taskbar);
     * }</pre>
     *
     * <p>Null puts it back against the anchor. {@code bar} should contain the anchor along the side used.</p>
     */
    public Tooltip setEdgeOf(@Nullable UIElement bar) {
        this.edgeOf = bar;
        return this;
    }

    @Nullable
    private UIElement within;

    /**
     * Keeps a tooltip that sits against an {@linkplain #setEdgeOf edge} inside {@code box} across: near either end it
     * slides in rather than hanging out past it.
     *
     * <pre>{@code
     * tooltip.setSide(AnchoredPlacement.Side.TOP).setEdgeOf(timeline).setWithin(timeline);
     * }</pre>
     *
     * <p>Only above or below, and only while it is narrower than {@code box}.</p>
     */
    public Tooltip setWithin(@Nullable UIElement box) {
        this.within = box;
        return this;
    }

    @Nullable
    private UIElement centredOn;

    /**
     * Places the tooltip by {@code group} rather than its anchor, which still shows it: for a button that is one piece of
     * a larger control.
     *
     * <pre>{@code
     * mute.tooltip().setSide(AnchoredPlacement.Side.TOP).setCentredOn(speakerAndSlider);
     * }</pre>
     *
     * <p>Null puts it back by the anchor.</p>
     */
    public Tooltip setCentredOn(@Nullable UIElement group) {
        this.centredOn = group;
        return this;
    }

    /** How far the pointer's own picture reaches below its tip, which {@link #setAtPointer} keeps clear of. */
    private static final float POINTER_REACH = 18f;

    private boolean atPointer;

    /**
     * Sits by the pointer and moves with it, rather than against the anchor's edge: for an anchor whose parts each say
     * something, such as a map. Off by default.
     *
     * <pre>{@code
     * Tooltip.attach(map, "The Whispering Wood").setAtPointer(true);
     * }</pre>
     *
     * <p>{@link #setSide} is then a side of the pointer, and {@link #setEdgeOf} has no effect.</p>
     */
    public Tooltip setAtPointer(boolean on) {
        this.atPointer = on;
        return this;
    }

    public AnchoredPlacement.Side getSide() {
        return side;
    }

    private final ShadowRoot shadow;
    private final UIText label;
    private final UIText shortcut = new UIText("");
    private final UIText description = new UIText("");

    /**
     * What {@link #setText} wrote — what this tooltip says outside every {@linkplain #addRegion region}.
     *
     * <p>Held separately from the label because a region overwrites the label and the base text has to
     * survive that: without it, moving the pointer off a region would have nothing to go back to.</p>
     */
    private String baseText;

    /** Regions, in the order added. The <b>deepest</b> one containing the pointer wins. @see #addRegion */
    @Nullable
    private List<Region> regions;

    /** Which region is currently speaking, so a frame that changes nothing writes nothing. */
    @Nullable
    private Region activeRegion;

    @Nullable
    private UIElement anchor;
    private boolean placementTickerRunning;

    /** The anchor a wait is running for, or null when none is. @see #showAfterDelay */
    @Nullable
    private UIElement pendingAnchor;

    /** The tip's stay once the pointer has left, its {@code interest-delay-end}. @see #leave */
    private Connection lingering = Connection.DISCONNECTED;

    /** That wait's countdown to the show. */
    private Connection delayTimer = Connection.DISCONNECTED;

    /** Whether the cascade has been run for this node since it joined. @see #resolveStyleOnce */
    private boolean styleResolved;

    public Tooltip() {
        this("");
    }

    public Tooltip(String text) {
        this(NAME, text);
    }

    /** A tooltip of another kind, which a subclass's sheet addresses; {@code text} is its label. */
    protected Tooltip(Name name, String text) {
        super(name);
        this.shadow = attachShadow();
        this.baseText = text == null ? "" : text;
        this.label = new UIText(text == null ? "" : text);
        // SELF-SIZING, forced rather than detected. The wrap bound in UIText.selfMaxWidthForWrap is only
        // consulted for a label that sizes ITSELF; one that latched "takes what it is handed" wraps against
        // its own content box instead — which the sheet's max-width has already clamped, so the box comes
        // out at the maximum while the glyphs run on past it unwrapped. That is exactly what a long tooltip
        // over a short anchor looked like: a background two thirds the length of its own text.
        //
        // The latch is decided by the FIRST measurement, which happens here with the label empty and its
        // ancestors unmeasured — the racy case forceSelfSizeWidth exists for.
        // forceSelfSizeWidth is GONE, and its absence is the fix rather than a loss: it existed
        // because UIText latched "does it size itself" from its FIRST measurement, which here
        // happened with the label empty and its ancestors unmeasured. Min-content is a question
        // the engine asks per layout now (Measurable.Fit), so there is no latch to pre-empt.
        this.label.setHitTest(false);
        this.label.set(Attribute.PART, LABEL_PART);
        // IntelliJ's HelpTooltip: [title  shortcut] over a description. The row and the line are empty, and
        // take no space, until a caller says there is a shortcut or a description.
        UIElement heading = new UIElement();
        heading.set(Attribute.PART, HEADING_PART);
        heading.setHitTest(false);
        StyleGroup.defaultPipeline(heading.getStyle().getLayoutGroup(), l -> l.flexDirection(FlexDirection.ROW));
        heading.append(this.label);
        shortcut.set(Attribute.PART, SHORTCUT_PART);
        shortcut.setHitTest(false);
        heading.append(shortcut);
        description.set(Attribute.PART, DESCRIPTION_PART);
        description.setHitTest(false);
        this.shadow.append(heading);
        this.shadow.append(description);
        collapseWhenEmpty(shortcut);
        collapseWhenEmpty(description);

        // A tooltip is decoration: it must never eat the pointer, or hovering the tooltip that
        // appeared under the cursor would count as leaving the anchor, hiding it, which un-hovers
        // the tooltip, which shows it again — a flicker loop. The web marks tooltips
        // pointer-events: none for exactly this reason.
        setHitTest(false);

        setHidden(true);
    }

    /**
     * A closed tooltip is {@code display: none}, exactly as a closed popover is on the web.
     *
     * <p>This is not cosmetic. A tooltip lives as an internal child of its anchor so the cascade
     * works, and an ordinary child participates in its parent's flex flow — so a <em>hidden</em>
     * tooltip would silently pad every element that had one. {@code display: none} takes it out of
     * Taffy's layout entirely, and is also short-circuited by both {@code drawSubtree} and
     * {@code elementHitTest}, so one property covers layout, paint and input together.</p>
     */
    /**
     * Hides the box while it has nothing to say, and brings it back when it does.
     *
     * <h3>An empty tooltip is never wanted, anywhere</h3>
     *
     * <p>It draws a bare rounded rectangle over whatever is underneath — an answer-shaped thing with no
     * answer in it, which reads as a rendering fault rather than as silence. The dock recorded this as a
     * REASON NOT TO WIRE a region without a base text; it is really a reason to make emptiness mean
     * "say nothing", which is what every other text surface in the engine already does.</p>
     *
     * <p>That is what lets a REGION be the only thing a tooltip says. The project tree wants exactly
     * that: its icon knows what a file declares, and the row itself has nothing to add that the row is
     * not already showing — where a dock tab genuinely does, because a tab is a name with no path
     * around it.</p>
     */
    private void applyEmptiness() {
        setHidden(label.text().isEmpty());
    }

    private void setHidden(boolean hidden) {
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.display(hidden ? TaffyDisplay.NONE : TaffyDisplay.FLEX));
        // The closed state is a declared opacity, so the fade has a value to start from, as a popover's does
        setState(OPEN_STATE, !hidden);
    }

    /**
     * Attaches a hover tooltip to {@code anchor} and returns it.
     *
     * <p>This lives here rather than as {@code UIElement.setTooltip} on purpose. {@link UIElement} is
     * the core DOM node that every widget is built on; a tooltip is a widget. Putting the wiring on
     * {@code UIElement} inverted that — core would import {@code ui.elements} — and it grew the class
     * every element in the tree pays for by a field and three methods, for a feature most elements
     * never use. Here, the cost is borne only by trees that actually have a tooltip.</p>
     *
     * <p>The tooltip becomes an <b>internal child of the anchor</b>, which keeps the cascade behaving
     * the way the web's does: it inherits {@code color}, {@code font-family} and the rest from where
     * it sits in the tree, not from wherever it happens to paint. Promotion moves only its Taffy node
     * and its paint/hit-test entry. Being internal, it is skipped by public traversal and by
     * {@code UIDescriptionCodec}, like every other internal child.</p>
     *
     * <p>Shown a beat after {@code mouseenter}, hidden immediately on {@code mouseleave}. The wait is
     * {@code tooltip-delay} in the cascade rather than a constant here — which is what this paragraph
     * used to say was "separate work". {@link #showAfterDelay} has the argument for why it exists at
     * all; the asymmetry with hiding is deliberate and is explained there too.</p>
     */
    /**
     * What this tooltip describes, or {@code null} while it belongs to nothing.
     *
     * <p>Public because the tooltip is no longer a CHILD of its anchor -- it joins the document, so
     * walking an anchor's children can no longer answer "does this have a tooltip". This can.</p>
     */
    @Nullable
    public UIElement anchor() {
        return anchor;
    }

    /**
     * Opt IN to a hover delay — {@code tooltip.delayed} in the sheets.
     *
     * <p>A tooltip shows immediately by default, because most of them label something the pointer was
     * aimed at and a wait there just makes the answer feel broken. The delay is for the opposite case:
     * a control the pointer CROSSES on its way somewhere else, where showing at once means a box
     * arriving over the thing you are already clicking. A window caption's minimise, maximise and
     * close are the standing example — the same three marks in the same corner that every window
     * manager has drawn since Windows 95, which nobody reads and everybody aims at.
     *
     * <p><b>A class rather than a selector on the anchor</b>, and that is forced: a tooltip is a child
     * of the DOCUMENT, not of what it describes, so {@code .node-controls tooltip} matches nothing at
     * all. Two rules in the shipped sheets were written that way and had never once applied.</p>
     *
     * <p>{@link #setDelay} is the same thing from Java, for a caller who wants a length of its own.</p>
     */
    public static final String WAIT_CLASS = "delayed";

    /**
     * How long the pointer must rest on the anchor before this tooltip shows, in seconds.
     *
     * <p>The same {@code tooltip-delay} the sheets set, written at INLINE origin — so this is the
     * easy way to say what {@link #WAIT_CLASS} says, without a class and a rule for one tooltip.
     * Zero is the default; a positive value asks the pointer to rest first.</p>
     *
     * <p><b>It outranks an ordinary sheet rule</b>, which is the engine's meaning of a value a caller
     * set on one object rather than a look a theme chose: INLINE beats both USER_AGENT and
     * STYLESHEET. A theme that must override it anyway says {@code !important}, which is the only
     * origin above.</p>
     *
     * <p>Clamped at zero. A negative wait is not a shorter one; it is the {@code !(delay > 0)} test
     * in {@link #showAfterDelay} deciding it has already elapsed, which is what zero already means.</p>
     */
    public Tooltip setDelay(float seconds) {
        StyleGroup.inlinePipeline(getStyle().getGeneralGroup(),
                g -> g.tooltipDelay(Math.max(0f, seconds)));
        return this;
    }

    /** What {@link #anchorTo} attached this to, shown or not; null where nothing did. */
    @Nullable
    private UIElement attachedTo;

    @Nullable
    UIElement attachedTo() {
        return attachedTo;
    }

    /** Whether this would say something with the pointer at {@code (x, y)}. */
    boolean saysAt(float x, float y) {
        if (!baseText.isEmpty()) return true;
        if (regions == null) return false;
        for (Region region : regions) {
            if (region.element.document() == document() && region.element.containsSurfacePoint(x, y)) return true;
        }
        return false;
    }

    /** Set by a press on the anchor and cleared when the pointer leaves it; no tip shows in between. */
    private boolean pressedSinceEnter;

    public static Tooltip attach(UIElement anchor, String text) {
        return new Tooltip(text).anchorTo(anchor);
    }

    /**
     * Shows this tooltip while the pointer rests on {@code anchor}, as {@link #attach} does: what a subclass with
     * content of its own attaches through.
     *
     * <pre>{@code
     * new ItemTooltip(stack::get).anchorTo(slot);
     * }</pre>
     */
    protected final <T extends Tooltip> T anchorTo(UIElement anchor) {
        Objects.requireNonNull(anchor, "anchor");
        Tooltip tooltip = this;
        attachedTo = anchor;
        // NOT A CHILD OF THE ANCHOR, which is what the old engine did and what this engine cannot.
        //
        // A tooltip was an internal child of the thing it describes, so the cascade gave it colour and
        // font for free. Here nearly every anchor worth a tooltip is a composite with a SHADOW ROOT
        // and no slot -- a Button, a taskbar entry, a rail button -- and a light child of such a node
        // is never composed at all: no box, no paint, no promotion, and nothing anywhere reporting a
        // problem. It reads as the tooltip never firing.
        //
        // The document is where it goes instead. It is promoted to the top layer the moment it shows,
        // so its parent was never what positioned it; what is genuinely lost is the inherited colour
        // and font, which `widgets/tooltip.css` states on `tooltip` outright -- and the sheet was already
        // fighting that inheritance for `white-space`, on the argument that a tooltip is not part of
        // its anchor's text flow. It is a little more so now.
        tooltip.joinDocumentOf(anchor);

        // Listeners are attached exactly once, here, against a tooltip that is created in the same
        // breath. The earlier UIElement.setTooltip could be called repeatedly — and a
        // set(text)/set(null)/set(text) cycle silently attached a second pair every time.
        anchor.onMouseEnter.attachListener((el, event) -> {
            // ENTERED BY A CLICK, NOT BY THE HAND: a press that rebuilt what is under a still pointer -- a Hide that
            // became a Show -- counts as pressed here, and the tip waits for the pointer to leave, as a browser's does.
            UIDocument window = anchor.document();
            if (!pointerOver(anchor)) return;
            if (window != null && !window.input().pointerMovedSincePress()) {
                tooltip.pressedSinceEnter = true;
                return;
            }
            tooltip.showAfterDelay(anchor);
        }, false, false);
        // A DESCENDANT THAT OVERHANGS THE ANCHOR, a menu or launcher parented to its button, is hover on the anchor
        // too, so the tip is withdrawn once the pointer is over the anchor's own box no longer.
        anchor.onMouseMove.attachListener((el, event) -> {
            if ((tooltip.isShown() || tooltip.pendingAnchor == anchor) && !pointerOver(anchor)) tooltip.leave(anchor);
        }, false, false);
        anchor.onMouseLeave.attachListener((el, event) -> {
            tooltip.pressedSinceEnter = false;
            tooltip.leave(anchor);
        }, false, false);
        // A PRESS ANSWERS THE QUESTION, as in every toolkit: the tip goes, and stays gone until the pointer
        // leaves. Otherwise a dropdown opened its list under the hint for the thing just clicked. On the capture
        // phase, so a control that stops its own press still reaches this.
        anchor.onMouseDown.attachListener((el, event) -> {
            tooltip.pressedSinceEnter = true;
            tooltip.hide();
        }, true, false);
        @SuppressWarnings("unchecked")
        T self = (T) this;
        return self;
    }

    /** The pointer left {@code anchor}: gone now, or after its {@code interest-delay-end}. */
    private void leave(UIElement anchor) {
        float hold = anchor.computedStyle().get(StylePropertyRegistry.INTEREST_DELAY_END);
        if (!(hold > 0f) || !isShown() || this.anchor != anchor) {
            hide();
        } else if (!lingering.isConnected()) {
            UIDocument window = document();
            if (window != null) lingering = window.scheduler().after(this, hold, this::hide);
        }
    }

    /** Whether the pointer is inside {@code anchor}'s own box, which is not implied by hovering it: its descendants count. */
    private static boolean pointerOver(UIElement anchor) {
        UIDocument window = anchor.document();
        if (window == null) return false;
        ReadOnlyVec2f pointer = window.input().pointer();
        return anchor.containsSurfacePoint(pointer.x(), pointer.y());
    }

    /** Detaches a tooltip created by {@link #attach}, hiding it and removing it from its anchor.
     * The anchor's hover listeners become inert rather than being removed — they hold only this
     * instance, which no longer has anywhere to show. */
    public void detach() {
        hide();
        UIElement parent = parentElement();
        if (parent != null) parent.remove(this);
    }

    /** The internal text element, so callers can style or measure it without opening the tree. */
    public UIText getLabel() {
        return label;
    }

    /**
     * Sets what this tooltip says when the pointer is in none of its {@linkplain #addRegion regions}.
     *
     * <p>With no regions — which is every tooltip in the engine but the dock's tabs — that is simply
     * what it says, and this is the plain setter it has always been.</p>
     */
    public Tooltip setText(String text) {
        this.baseText = text == null ? "" : text;
        if (activeRegion == null) label.setText(baseText);
        return this;
    }

    /**
     * The chord beside the text, dimmer — {@code "Ctrl+="}. Empty or null for none.
     *
     * <pre>{@code
     * tooltip.setText("Expand Selected").setShortcut("Ctrl+=")
     *         .setDescription("Press Ctrl+Shift+= to expand all nodes");
     * }</pre>
     *
     * <p>Local presentation, like the accelerator a menu row draws: not part of the tooltip's wire state.</p>
     */
    public Tooltip setShortcut(@Nullable String chord) {
        shortcut.setText(chord == null ? "" : chord);
        collapseWhenEmpty(shortcut);
        return this;
    }

    public String getShortcut() {
        return shortcut.text();
    }

    /** The line under the text, dimmer and wrapped — IntelliJ's help-tooltip description. Empty or null for none. */
    public Tooltip setDescription(@Nullable String text) {
        description.setText(text == null ? "" : text);
        collapseWhenEmpty(description);
        return this;
    }

    public String getDescription() {
        return description.text();
    }

    private static void collapseWhenEmpty(UIText part) {
        boolean empty = part.text().isEmpty();
        StyleGroup.inlinePipeline(part.getStyle().getLayoutGroup(),
                l -> l.display(empty ? TaffyDisplay.NONE : TaffyDisplay.FLEX));
    }

    /** What is <b>displayed</b> — a region's wording while one is active, else {@link #getBaseText}. */
    public String getText() {
        return label.text();
    }

    /** What this tooltip says outside every region. @see #setText */
    public String getBaseText() {
        return baseText;
    }

    // ── Regions ──────────────────────────────────────────────────────────────────

    /**
     * Says {@code text} instead while the pointer is inside {@code region}.
     *
     * <p>IntelliJ's editor tab is the shape this exists for: hovering the <b>icon</b> tells you what the
     * declaration is ("Final class"), and hovering anywhere else on the tab tells you where the file is.
     * One control, two things worth saying, decided by which part of it you are pointing at.</p>
     *
     * <h3>Why a region rather than a second tooltip on the sub-element</h3>
     *
     * <p>Two reasons, and the first is fatal on its own. <b>The sub-element is usually unhittable.</b> A
     * composite's parts are {@code setHitTest(false)} as a rule — click-focus targets the exact element
     * hit rather than the nearest focusable ancestor, so a hittable tab icon swallows the press that
     * selects the tab and the drag that starts from it. An unhittable element receives no
     * {@code mouseenter} at all, so a tooltip attached to it could never fire.</p>
     *
     * <p>And second, {@code Enter} does not bubble but <em>is</em> dispatched to every element in the
     * entered chain — so even where the part is hittable, a tooltip on the part and one on the whole
     * would both show, stacked over each other. Making the innermost win would mean arbitration between
     * tooltips; one tooltip that changes its wording needs none.</p>
     *
     * <p>Resolved on the placement ticker rather than from a {@code mousemove} listener, for the reason
     * placement itself is: a region can be reflowed out from under a stationary pointer, and a listener
     * would only notice the next time the mouse moved.</p>
     */
    public Tooltip addRegion(UIElement region, @Nullable String text) {
        return addRegion(region, text, region);
    }

    /**
     * As {@link #addRegion(UIElement, String)}, placed against {@code placedAgainst} rather than the region —
     * for regions that are one statement split across several elements.
     *
     * <pre>{@code
     * hint.addRegion(label, text, row);   // the name and its value say one thing, as one pill under the row
     * hint.addRegion(value, text, row);   // rather than a pill that jumps as the pointer crosses between them
     * }</pre>
     */
    public Tooltip addRegion(UIElement region, @Nullable String text, UIElement placedAgainst) {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(placedAgainst, "placedAgainst");
        // REPLACED, NEVER STACKED, and empty REMOVES.
        //
        // Both follow from the callers being pooled. A dock tab re-anchors its icon region every time the
        // icon is re-read, and a tree row is a different file every time the view recycles it -- so
        // appending would grow one dead region per refresh, each pointing at an element that is either
        // detached or now showing something else. There is no remove() to pair with an add here, so
        // "say nothing about this element" has to be spellable, and empty is how every other text setter
        // in the engine spells it.
        if (regions != null) regions.removeIf(existing -> existing.element == region);
        if (text == null || text.isEmpty()) {
            if (activeRegion != null && activeRegion.element == region) {
                activeRegion = null;
                label.setText(baseText);
            }
            return this;
        }
        if (regions == null) regions = new ArrayList<>(2);
        regions.add(new Region(region, text, placedAgainst));
        return this;
    }

    /** Drops every region, so a rebuilt anchor does not accumulate them. */
    public Tooltip clearRegions() {
        regions = null;
        activeRegion = null;
        label.setText(baseText);
        return this;
    }

    /** How many regions this tooltip has — the only observable that a caller wired one. */
    public int regionCount() {
        return regions == null ? 0 : regions.size();
    }

    /**
     * Picks the deepest region under the pointer and puts its wording on the label.
     *
     * <p><b>Deepest, not first.</b> Regions nest — an icon inside a header inside a tab — and the answer
     * a person wants is the most specific thing they are pointing at, which is the same rule hit-testing
     * and {@code :hover} already follow. Order of registration is not that.</p>
     *
     * <p>Geometry only: {@link UIElement#containsScreenPoint} is a rounded-box containment test and does
     * not consult {@code hitTest}, which is precisely why an unhittable part can still have a region.</p>
     */
    private void resolveRegion() {
        if (regions == null) return;
        UIDocument window = document();
        if (window == null) return;
        ReadOnlyVec2f pointer = window.input().pointer();

        Region deepest = null;
        int deepestDepth = -1;
        for (Region region : regions) {
            UIElement element = region.element;
            // A region whose element has left the tree cannot contain anything -- and asking would read a
            // stale transform rather than answering false.
            if (element.document() != window) continue;
            if (!element.containsSurfacePoint(pointer.x(), pointer.y())) continue;
            int depth = element.depth();
            if (depth > deepestDepth) {
                deepestDepth = depth;
                deepest = region;
            }
        }

        if (deepest == activeRegion) return;
        activeRegion = deepest;
        label.setText(deepest == null ? baseText : deepest.text);
    }

    /** A sub-area of the anchor with wording of its own. @see #addRegion */
    private static final class Region {
        private final UIElement element;
        private final String text;
        private final UIElement placedAgainst;

        private Region(UIElement element, String text, UIElement placedAgainst) {
            this.element = element;
            this.text = text;
            this.placedAgainst = placedAgainst;
        }
    }

    /** A tooltip owns its label; it has no public content slot. */

    @Nullable
    public UIElement getAnchor() {
        return anchor;
    }

    // ── Show / hide ─────────────────────────────────────────────────────────

    /**
     * Draws this tooltip where it stands in its parent's flow — a picture of one, for a Library card or a style
     * guide.
     *
     * <pre>{@code
     * card.append(new Tooltip("Rename the file").setShortcut("F2").presentInline());
     * }</pre>
     *
     * <p>Nothing is promoted, anchored or placed. Do not {@code showFor} a tooltip presented this way.</p>
     */
    public Tooltip presentInline() {
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).positionType(TaffyPosition.RELATIVE));
        return this;
    }

    /**
     * Promotes this tooltip and anchors it to {@code anchor}. Idempotent — calling it again while
     * already shown just re-anchors and raises.
     */
    public Tooltip showFor(UIElement anchor) {
        if (anchor == null || anchor.document() == null) return this;
        if (dragIsLive(anchor)) return hide();
        joinDocumentOf(anchor);
        lingering.disconnect();
        // Whatever was being waited for, this supersedes it -- including the ordinary case where the
        // ticker itself is the caller.
        cancelPendingShow();
        if (this.anchor != anchor) invalidateStyleMatch();
        this.anchor = anchor;

        if (ignoresPageZoom) {
            getStyle().getGeneralGroup().set(StyleOrigin.INLINE, StylePropertyRegistry.ZOOM,
                    1f / document().styles().pageZoom());
        }
        setHidden(false);
        document().promote(this);
        // BEFORE placement, not after: the wording decides the box, and the box decides whether the
        // tooltip flips above its anchor. Resolving afterwards places the previous frame's text.
        resolveRegion();
        applyEmptiness();
        reposition();

        if (!placementTickerRunning) {
            placementTickerRunning = true;
            UIDocument window = document();
            // AFTER LAYOUT: placement reads this tooltip's own measured box -- see Popover.
            if (window != null) window.scheduler().afterLayout(this, this::tickPlacement);
        }
        return this;
    }

    /**
     * Shows this tooltip once the pointer has rested on {@code anchor} for {@code tooltip-delay}.
     *
     * <h3>Why a delay at all</h3>
     *
     * <p>A hover is not a request. The pointer crosses a dozen controls on the way to the one it wants,
     * and a tooltip on each of them is a box flickering over whatever you were reading — in a tab strip,
     * over the very tabs you are trying to look at. Waiting for the pointer to STOP is what separates
     * "passed over this" from "asked about this", which is why every desktop toolkit has this wait and
     * none of them sets it to zero.</p>
     *
     * <h3>...and why hiding has none</h3>
     *
     * <p>Not an oversight and not symmetry worth having. The delay exists to infer intent from
     * hesitation, and leaving carries no such ambiguity: the pointer is elsewhere, so the answer is no
     * longer about anything. A hide delay would leave a box over the control you just moved onto.</p>
     *
     * <p>Counted down on a frame ticker rather than against {@code System.nanoTime()}: the frame delta is
     * the same clock every other timed thing here advances on, it pauses when the window does, and it
     * sidesteps the arbitrary-origin trap that clock carries.</p>
     *
     * <p>A delay of zero — the property's initial value, so anything the user-agent sheet does not reach
     * — shows immediately, which is exactly what every caller got before this existed.</p>
     */
    public Tooltip showAfterDelay(UIElement anchor) {
        if (anchor == null || anchor.document() == null) return this;
        if (dragIsLive(anchor) || pressedSinceEnter) return hide();

        // JOINED AND STYLED BEFORE THE DELAY IS READ, and both halves are the point.
        //
        // A widget tooltips itself in its own constructor, where its anchor is in no document yet, so
        // `attach` cannot join and the first join happens here. `tooltipDelay()` is a CASCADED value:
        // on a node the cascade has never seen it answers the property's initial, which is 0 — read
        // as "no delay", so the FIRST hover of every tooltip in the application appeared instantly and
        // every hover after it waited properly. The old engine did not have this because a tooltip was
        // a CHILD of its anchor, in the tree and styled long before anything hovered it.
        joinDocumentOf(anchor);
        resolveStyleOnce();

        // Back before a lingering tip went: it is still up, and waits for nothing
        if (lingering.isConnected() && this.anchor == anchor) return showFor(anchor);
        float delay = anchor.computedStyle().get(StylePropertyRegistry.INTEREST_DELAY_START);
        if (Float.isNaN(delay)) delay = getStyle().getGeneralGroup().tooltipDelay();
        // `!(delay > 0)` rather than `delay <= 0`, which is FALSE for NaN -- so a NaN would be taken as a
        // real wait and counted down forever, and the tooltip would simply never appear. The engine has
        // paid for that exact comparison once already, in TextEditor.lineHeight.
        if (!(delay > 0f)) return showFor(anchor);

        pendingAnchor = anchor;
        delayTimer.disconnect();
        UIDocument window = document();
        if (window != null) delayTimer = window.scheduler().after(this, delay, this::firePendingShow);
        return this;
    }

    /**
     * Puts this tooltip in {@code anchor}'s document, if it is not already somewhere.
     *
     * <p>Called from BOTH {@link #attach} and {@link #showFor}, because {@code attach} is routinely
     * called while a screen is still being built and the anchor is in no document yet — every widget
     * that tooltips itself does so in its own constructor. Doing it only at attach time means every
     * such tooltip is silently never shown; doing it only at show time means one that COULD have been
     * placed early is not. Both, and the second is a no-op whenever the first worked.</p>
     */
    /**
     * Runs the cascade once, for a tooltip that has only just joined.
     *
     * <p>One pass, once per tooltip, on the frame it first joins — and only then, because it is
     * asking a question about a node the frame's own style pass could not have seen. It is called
     * from input dispatch, which runs after this frame's style and layout, so nothing this frame is
     * invalidated by it: what it produces is a value to read, and the box follows next frame with
     * everything else.</p>
     */
    private void resolveStyleOnce() {
        if (styleResolved) return;
        UIDocument host = document();
        if (host == null) return;
        styleResolved = true;
        host.calculateStyle(0f);
    }

    private void joinDocumentOf(UIElement anchor) {
        UIDocument host = anchor.document();
        if (parent() == null && host != null) host.append(this);
        takeThemeOf(anchor);
    }

    /**
     * The theme set on {@code anchor} or around it, below its document; null for none. For an overlay the
     * document hosts, which would otherwise be in the document's theme: a tooltip, a dialog.
     */
    @Nullable
    static String themeAround(UIElement anchor) {
        UIDocument host = anchor.document();
        String found = null;
        for (Styleable at = anchor; at != null && at != host && found == null; at = at.inheritsFrom()) {
            found = at.themeId();
        }
        return found;
    }

    /** The theme taken from an anchor; empty for none. Another one here was set on the tooltip itself, and stays. */
    private String takenTheme = "";

    /**
     * Takes the theme {@code anchor} is in, as nothing else gives it to a tooltip: its parent is the document.
     *
     * <p>Not the document's own, which it has already. Set here as well, that theme would start again at the tooltip, and
     * its values would replace the ones an app's {@code :root} gives the same names.</p>
     */
    private void takeThemeOf(UIElement anchor) {
        if (!get(Attribute.THEME).equals(takenTheme)) return;
        String found = themeAround(anchor);
        takenTheme = found == null ? "" : found;
        setTheme(found);
    }

    /**
     * Abandons a wait in progress. Idempotent, and safe when nothing is pending.
     *
     * <p>Folded into {@link #hide} rather than left to callers: a tooltip told to hide during its own
     * countdown would otherwise still appear afterwards, over an anchor the pointer left a second ago.</p>
     */
    public Tooltip cancelPendingShow() {
        pendingAnchor = null;
        delayTimer.disconnect();
        return this;
    }

    /** True while the pointer has entered but the wait has not elapsed — the only observable of it. */
    public boolean isShowPending() {
        return pendingAnchor != null;
    }

    /**
     * Whether a drag is running in {@code anchor}'s window — in which case no tooltip may show.
     *
     * <h3>Not an edge case: a drag pins the pointer to what it picked up</h3>
     *
     * <p>{@code startDrag} takes pointer capture, and the spec treats everything during capture as
     * inside the capturing element's boundary — that is what stops {@code :hover} flickering across
     * every element a drag crosses. The cost is that the source stays hovered for the whole gesture, so
     * its delay elapses <em>in mid-air</em> and the tip appears next to the thing you are carrying,
     * over the strip you are aiming at. A tab drag showed the dragged file's full path across the tabs
     * it was being dropped between.</p>
     *
     * <p>Every toolkit suppresses this, and the reason is not the overlap: a tooltip answers "what is
     * this", and while you are holding the thing the question is already answered. Asked here rather
     * than left to each widget — the stripe rail hid its own on mouse-down and no other consumer knew
     * it had to, which is the shape of rule that gets rediscovered once per widget.</p>
     *
     * <p>Checked at all three moments a tip can reach the screen: both entry points, and every frame of
     * {@link #tickPlacement} — a drag can begin while one is already up, which neither entry point
     * would ever be called again for.</p>
     */
    private static boolean dragIsLive(UIElement anchor) {
        if (anchor == null) return false;
        UIDocument window = anchor.document();
        return window != null && window.input().mode(Drag.class) != null;
    }

    /**
     * Demotes and detaches from its anchor. The placement ticker drops itself on the next frame.
     *
     * <p><b>A tooltip that has never been shown can still be hidden</b>, and both entry points do
     * exactly that: each answers a live drag with {@code return hide()} <em>before</em> joining a
     * document, since a widget tooltips itself in its own constructor and the first join happens on the
     * first hover. So hovering anything tooltipped while dragging a window threw, in the frame's own
     * enter dispatch.</p>
     */
    public Tooltip hide() {
        cancelPendingShow();
        lingering.disconnect();
        this.anchor = null;
        UIDocument window = document();
        if (window != null) window.demote(this);
        setHidden(true);
        return this;
    }

    public boolean isShown() {
        UIDocument window = document();
        return anchor != null && window != null && window.isPromoted(this);
    }

    /**
     * Re-place once this element's own box is known.
     *
     * <p>{@link #showFor} runs before the promoted node has ever been laid out, so at that moment
     * this tooltip's width and height are both 0 — and flipping and clamping are decided by exactly
     * those. Without this hook the first frame is placed as if the tooltip were a point, and only
     * the next frame's ticker corrects it: a visible one-frame jump.</p>
     *
     * <p>Same shape as {@code UIText}, which also re-derives geometry after layout and pushes it back
     * at IMPORTANT origin. It settles for the same reason: {@code replaceOrPutCandidate} no-ops on an
     * unchanged value, so the extra pass stops re-dirtying the tree as soon as placement holds still.</p>
     */
    /**
     * Places the tip once its own box exists.
     *
     * <p>Was an {@code onLayoutChanged} override, which this engine has no counterpart for by design:
     * layout is one pass with no feedback into it. The post-layout hook is where a widget that must
     * READ its measured box goes, and it is registered per show rather than standing.</p>
     */
    private void placeAfterLayout() {
        if (isShown()) reposition();
    }

    /**
     * Re-runs placement against the anchor's current box.
     *
     * <p>The geometry — reading the anchor through the transform chain rather than its layout box,
     * flipping above when cramped, clamping into the containing block — lives in
     * {@link AnchoredPlacement}, extracted here when {@code Popover} became its second consumer. A
     * tooltip is just {@code Side.BOTTOM} with no offset.</p>
     */
    public void reposition() {
        // AGAINST WHATEVER IS SPEAKING. A region exists because a sub-area of the anchor means something
        // of its own, so the box has to point at the thing it is describing rather than at the element it
        // happens to be parented to. A dock TAB is small enough that the difference is a few pixels and
        // this went unnoticed there; a full-width tree ROW put "Final class" at the left edge of the
        // panel, a hundred pixels from the icon it was about.
        //
        // Re-read every frame rather than latched at show time, for the same reason the placement is:
        // the pointer moves from label to icon without ever leaving the anchor, and the ticker calls
        // resolveRegion() immediately before this.
        UIElement against = activeRegion != null ? activeRegion.placedAgainst : centredOn != null ? centredOn : anchor;
        // CENTRED WHEN IT SITS BESIDE ITS ANCHOR, and left-aligned when it sits under one.
        //
        // The default hangs a popup from the anchor's leading edge, which is right for a dropdown and
        // right for a tooltip UNDER a button -- the anchor is the wider of the two, so the tip reads as
        // belonging to its left end, and two tests pin exactly that. Beside a 20px rail button it is the
        // other way round: the tip is TALLER than the button, so a shared top edge puts the words below
        // the icon they name. The short axis is the one where the two sizes differ, so it is the one
        // that has to be centred.
        // A bar's button names itself centred over the button, as Windows' taskbar does. So does one with an arrow,
        // which then sits in the middle of it.
        AnchoredPlacement.CrossAlign cross = side.isVertical() && edgeOf == null && arrow == null
                ? AnchoredPlacement.CrossAlign.START
                : AnchoredPlacement.CrossAlign.CENTER;
        // AND THE SHEET IS TOLD WHICH IT IS. `tooltip` carries a `margin-top` that IS the gap under an
        // anchor -- the sheet says so, and says a theme flipping one above would want margin-bottom. It
        // is neither when the tip sits BESIDE its anchor: there the top margin is not a gap at all but a
        // shove down the cross axis, which is what put the rail's labels below the icons they name.
        setState(BESIDE_STATE, !side.isVertical());
        UIDocument document = document();
        // The arrow's length in the document's pixels, which the gap is in
        float clear = gap;
        if (arrow != null && box() != null && document != null && document.box() != null) {
            clear += arrow.protrusion() * box().zoom() / document.box().zoom();
        }
        AnchoredPlacement.Placed placed = null;
        if (atPointer && document != null) {
            ReadOnlyVec2f pointer = document.input().pointer();
            Vector2f at = AnchoredPlacement.pointerToRoot(document, pointer.x(), pointer.y());
            placed = AnchoredPlacement.placeInRect(this, new AnchoredPlacement.Rect(at.x(), at.y(), 0f, POINTER_REACH), side, clear, cross);
        } else if (edgeOf != null && against != null && document != null) {
            AnchoredPlacement.Rect own = AnchoredPlacement.anchorRectInRoot(against, document);
            AnchoredPlacement.Rect edge = AnchoredPlacement.anchorRectInRoot(edgeOf, document);
            if (own != null && edge != null) {
                // The anchor's extent along the side, the bar's across it
                AnchoredPlacement.Rect rect = side.isVertical()
                        ? new AnchoredPlacement.Rect(own.x(), edge.y(), own.width(), edge.height())
                        : new AnchoredPlacement.Rect(edge.x(), own.y(), edge.width(), own.height());
                if (side.isVertical()) rect = keptWithin(rect, document);
                placed = AnchoredPlacement.placeInRect(this, rect, side, clear, cross);
            }
        }
        if (placed == null) placed = AnchoredPlacement.place(this, against, side, clear, cross);
        if (placed == null) return;
        setState(ABOVE_STATE, placed.side() == AnchoredPlacement.Side.TOP);
        if (arrow != null) arrow.point(this, placed);
    }

    /** {@code anchor}, or where it has to be for a tooltip centred on it to stay inside {@link #within}. */
    private AnchoredPlacement.Rect keptWithin(AnchoredPlacement.Rect anchor, UIDocument document) {
        if (within == null || box() == null || document.box() == null) return anchor;
        AnchoredPlacement.Rect bounds = AnchoredPlacement.anchorRectInRoot(within, document);
        float width = box().width() * box().zoom() / document.box().zoom();
        if (bounds == null || width > bounds.width()) return anchor;
        float centred = anchor.x() + (anchor.width() - width) / 2f;
        float left = Math.max(bounds.x(), Math.min(centred, bounds.x() + bounds.width() - width));
        return new AnchoredPlacement.Rect(left, anchor.y(), width, anchor.height());
    }

    /** The wait is over: shows the tip, unless its anchor has gone or the pointer is no longer on it. */
    private void firePendingShow() {
        UIElement target = pendingAnchor;
        // An anchor that has gone sends no leave, and a wait that fired against one would put a tip over whatever
        // took its place
        if (target == null || !target.isConnected() || !pointerOver(target)) {
            cancelPendingShow();
            return;
        }
        // showFor clears the pending state itself, so this cannot fire twice
        showFor(target);
    }

    /** Keeps placement current while shown, then drops itself. Registration is idempotent
     * ({@code HashSet}-backed) but the flag avoids re-registering on every {@code showFor}. */
    private void tickPlacement(float deltaSeconds, Connection self) {
        {
            if (!isShown()) {
                placementTickerRunning = false;
                { self.disconnect(); return; }
            }
            // AN ANCHOR THAT HAS GONE CANNOT SEND A LEAVE. `hide()` hangs off the anchor's
            // onMouseLeave, and a node that leaves the tree emits nothing — so a tooltip whose anchor
            // was rebuilt stayed on screen for ever, and every rebuild stranded another. Three of them
            // were visible over one panel at once.
            if (anchor == null || !anchor.isConnected() || anchor.box() == null) {
                hide();
                placementTickerRunning = false;
                { self.disconnect(); return; }
            }
            // A DRAG CAN START UNDER A TIP THAT IS ALREADY UP, which neither show path would be called
            // again for. @see #dragIsLive
            if (dragIsLive(anchor)) {
                hide();
                placementTickerRunning = false;
                { self.disconnect(); return; }
            }
            resolveRegion();
            // EVERY FRAME, because the pointer moves between regions without leaving the anchor: a row
            // whose icon speaks and whose label does not has to fall silent halfway across itself.
            applyEmptiness();
            reposition();
            return;
        }
    }
}
