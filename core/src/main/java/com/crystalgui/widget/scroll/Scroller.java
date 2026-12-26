package com.crystalgui.widget.scroll;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.service.Input;
import com.crystalgui.core.signal.Connection;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import dev.vfyjxf.taffy.style.FlexDirection;
import com.crystalgui.ui.service.Drag;

/**
 * A scrollbar: a track with a variable-length thumb.
 *
 * <h3>Layout</h3>
 * <pre>
 * scroller            flex along the bar's axis
 * ├── ::part(head)        step-back button — display:none by default
 * ├── ::part(track)       the groove; flex-grow 1
 * │   └── ::part(thumb)   length = viewport/content ratio, position = value
 * └── ::part(tail)        step-forward button — display:none by default
 * </pre>
 *
 * <p>Four nodes to LDLib's five: its extra wrapper between track and bar is dropped. The buttons are
 * {@code display: none} in the shipped themes (Ore hides them too), which costs no layout at all —
 * and because they're flex items, hiding them makes {@code track} fill the whole bar, so the
 * geometry with buttons off is identical to having no buttons.</p>
 *
 * <p>The groove is {@code track} rather than the root precisely so the thumb's percentages are
 * measured <em>between the buttons</em>. Painting the groove on the root would make the thumb's
 * travel wrong the moment a theme turned the buttons on.</p>
 *
 * <h3>Relationship to Slider</h3>
 * <p>Nearly the same control, with one real difference: a slider's thumb is a fixed size, a
 * scrollbar's length encodes how much of the content is visible. That's why the thumb is sized in
 * <em>percentages</em> here rather than by {@code Slider}'s flex weights — a percentage expresses
 * "this fraction of the track" directly.</p>
 *
 * <p>Standalone on purpose: a scrollbar is useful without a scroll container behind it (a future
 * TextArea needs exactly this), which is why it isn't buried inside {@code ScrollerView}.</p>
 */
public class Scroller extends UIElement {

    public static final Name NAME = Name.of("scroller");

    public enum Orientation {
        HORIZONTAL,
        VERTICAL
    }

    /** The groove. {@code scroller::part(track)} in a sheet. */
    public static final String TRACK_PART = "track";
    /** The draggable block. */
    public static final String THUMB_PART = "thumb";
    /** Step-back button (up / left). Hidden by default; a theme opts in with {@code display: flex}. */
    public static final String HEAD_PART = "head";
    /** Step-forward button (down / right). Hidden by default. */
    public static final String TAIL_PART = "tail";
    /**
     * Present while the orientation is vertical, so CSS can flip the bar's own axis.
     *
     * <p>A CLASS and not a part: it goes on the bar ITSELF, and a part names something a rule reaches
     * INTO a widget for. {@code scroller:state(vertical)::part(thumb)} is the shape a theme writes.</p>
     */
    public static final String VERTICAL_STATE = "vertical";

    /** Fires whenever the value actually changes, from any source. 0..1. */
    public final Signal.Value<Float> onValueChanged = new Signal.Value<>();

    /**
     * A request to move by a signed fraction of the range — emitted by the step buttons and by
     * track-paging clicks, <em>not</em> by dragging.
     *
     * <p>Separate from {@link #onValueChanged} on purpose. A container that eases its scrolling keeps
     * this bar's value showing the <em>rendered</em> position, so a nudge expressed as "set value to
     * X" would be overwritten by the next sync before the animation caught up — clicks would never
     * accumulate. A relative intent lets the container apply it to its own target instead.</p>
     */
    public final Signal.Value<Float> onScrollIntent = new Signal.Value<>();

    /** True as the thumb is taken, false as it is let go. */
    public final Signal.Value<Boolean> onDragging = new Signal.Value<>();

    private final UIElement head;
    private final UIElement track;
    private final UIElement thumb;
    private final UIElement tail;

    /**
     * How far one button press moves the value, as a fraction of the whole range.
     *
     * <p>Small on purpose. Browser scrollbar arrows nudge by roughly one line, <em>not</em> by a
     * chunk proportional to the content — so a container that knows its real geometry should set this
     * from a pixel step ({@code ScrollerView} does: {@code lineHeight / contentLength}), keeping a
     * click worth the same distance no matter how long the list is.</p>
     */
    private float stepFraction = 0.05f;

    /** True while the thumb is being dragged. Lets a container tell a drag (which must land instantly,
     * or the thumb lags the cursor) apart from a button/page click (which should ease). */
    @lombok.Getter
    private boolean dragging = false;

    private Orientation orientation = Orientation.VERTICAL;
    /** Scroll position, 0..1. */
    private float value = 0f;
    /** Visible fraction of the content, 0..1 — drives the thumb's length. */
    private float visibleRatio = 1f;
    /** The thumb length its position was last placed for, in percent of the groove. */
    private float appliedPercent = 100f;

    private float dragStartValue;

    private final ShadowRoot shadow;

    /**
     * A scrollbar is the document's chrome, as a browser's native one: it keeps the device's scale at every page zoom
     * (Blink's {@code ScrollbarThemeAura::ScrollbarThickness}, DIPs times {@code ScaleFromDIP}), and its sheet still
     * styles it.
     */
    @Override
    public boolean followsPageZoom() {
        return false;
    }

    @Override
    public CssDefaults widgetDefaults() {
        return CssDefaults.WEB;
    }

    public Scroller() {
        super(NAME);
        this.shadow = attachShadow();
        this.head = newPart(HEAD_PART);
        this.track = newPart(TRACK_PART);
        this.thumb = new UIElement();
        this.thumb.set(Attribute.PART, THUMB_PART);
        // Inside the TRACK, not beside it -- its position is a percentage of the groove. A part is a
        // part wherever in the shadow tree it lives; `part` is a name, not a place.
        this.track.append(this.thumb);
        this.tail = newPart(TAIL_PART);

        // The groove takes whatever the buttons leave. With them hidden (the default) that's the
        // entire bar, so the layout is the same as if they didn't exist.
        StyleGroup.defaultPipeline(track.getStyle().getLayoutGroup(), l -> l.flexGrow(1));

        setOrientation(Orientation.VERTICAL);
        applyThumb();

        // PER PART, NEVER AN IDENTITY TEST ON THE HOST'S OWN TARGET. This was one listener on the
        // scroller comparing `event.getTarget()` against thumb/head/tail/track, which is what the old
        // engine needed and what this engine makes impossible: the parts live in a SHADOW TREE, and a
        // listener attached to the host is outside it, so every event from inside is RETARGETED to the
        // host before the listener runs. `target == thumb` could therefore never be true, the chain
        // fell through to `target == this`, and a press on the thumb "jumped" the thumb to where it
        // already was -- a bar that highlights under the pointer and refuses to move, with no error
        // anywhere. Attaching inside the shadow tree stops the retarget, because the listener is then
        // a shadow-including ancestor of what it is listening for.
        thumb.onMouseDown.attachListener((el, event) -> {
            if (!isEnabled()) return;
            beginDrag(event.getPosition().x(), event.getPosition().y());
            // Or the press bubbles on to the track and jumps the thumb out from under the drag that
            // just started.
            event.stopPropagation();
        }, false, false);
        head.onMouseDown.attachListener((el, event) -> {
            if (!isEnabled()) return;
            beginRepeat(-1f);
            event.stopPropagation();
        }, false, false);
        tail.onMouseDown.attachListener((el, event) -> {
            if (!isEnabled()) return;
            beginRepeat(1f);
            event.stopPropagation();
        }, false, false);
        // The track and the scroller's own body both mean "jump to here": one listener, on the host,
        // reached by a press on the track that nothing above consumed and by a press on the scroller
        // outside the track.
        this.events.getGroup(MouseEvent.Down.class).connect(event -> {
            if (!isEnabled()) return;
            // Jump to where you clicked, centring the thumb there, rather than paging by a
            // screenful. Absolute rather than relative on purpose: setValue routes through the
            // container's normal (eased) path, so the thumb glides to the spot.
            setValue(valueForThumbCentredAt(event));
        });
    }

    private UIElement newPart(String partName) {
        UIElement part = new UIElement();
        part.set(Attribute.PART, partName);
        shadow.append(part);
        return part;
    }

    /** The step-back button. Hidden unless a theme shows it; wired either way. */
    public UIElement head() {
        return head;
    }

    /** The step-forward button. */
    public UIElement tail() {
        return tail;
    }

    /** The groove the thumb travels in. */
    public UIElement track() {
        return track;
    }

    public float getStepFraction() {
        return stepFraction;
    }

    /** How far one head/tail press moves the value, as a fraction of the whole range. */
    public Scroller setStepFraction(float stepFraction) {
        this.stepFraction = Math.max(0f, stepFraction);
        return this;
    }

    /** The bar owns a fixed structure; there is no content to host. */

    public UIElement thumb() {
        return thumb;
    }

    // ── Value / ratio ───────────────────────────────────────────────────────

    public float getValue() {
        return value;
    }

    /** Scroll position as 0..1. Clamped; signals only on a real change. */
    public Scroller setValue(float newValue) {
        float clamped = Math.max(0f, Math.min(1f, newValue));
        if (clamped == this.value) return this;
        this.value = clamped;
        applyThumb();
        onStyleChanged();
        onValueChanged.emit(clamped);
        return this;
    }

    public float getVisibleRatio() {
        return visibleRatio;
    }

    /**
     * Fraction of the content currently visible, 0..1 — the thumb's length. A ratio of 1 means
     * everything fits, i.e. nothing to scroll.
     *
     * <p>Floored at a small minimum so an enormous content area still leaves a grabbable thumb rather
     * than a sub-pixel sliver.</p>
     */
    public Scroller setVisibleRatio(float ratio) {
        float clamped = Math.max(MIN_THUMB_RATIO, Math.min(1f, ratio));
        if (clamped == this.visibleRatio && thumbPercent() == appliedPercent) return this;
        this.visibleRatio = clamped;
        applyThumb();
        return this;
    }

    private static final float MIN_THUMB_RATIO = 0.1f;

    public Orientation getOrientation() {
        return orientation;
    }

    public Scroller setOrientation(Orientation orientation) {
        this.orientation = orientation;
        boolean vertical = orientation == Orientation.VERTICAL;
        // The bar lays its parts out along its own axis, so head/track/tail stack correctly whichever
        // way it points.
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(),
                l -> l.flexDirection(vertical ? FlexDirection.COLUMN : FlexDirection.ROW));
        if (vertical) {
            setState(VERTICAL_STATE, true);
        } else {
            setState(VERTICAL_STATE, false);
        }
        applyThumb();
        return this;
    }

    public Scroller attachListener(Signal.Value.Listener<Float> action) {
        onValueChanged.connect(action);
        return this;
    }

    // ── Press-and-hold repeat ───────────────────────────────────────────────

    /** Pause before a held button starts repeating, so a single click stays a single step. */
    private static final float REPEAT_DELAY_SECONDS = 0.3f;
    /**
     * How fast a held arrow scrolls, in "lines" per second.
     *
     * <p>Applied as a tiny increment <em>every frame</em> rather than as a whole line every N
     * milliseconds. Same idea as a browser's held arrow: the update rate stays as high as the frame
     * rate, and the slowness comes from each step being small — which is much smoother than fewer,
     * bigger jumps at the same average speed.</p>
     */
    private static final float HOLD_LINES_PER_SECOND = 5f;

    /** 0 when nothing is held, otherwise -1 (head) or +1 (tail). */
    private float heldDirection = 0f;
    /** The pause before a held button repeats. */
    private Connection repeatDelay = Connection.DISCONNECTED;

    /**
     * Steps once, then keeps stepping while the button stays down — the auto-repeat every desktop
     * scrollbar has. A single click is one step because the first repeat waits
     * {@link #REPEAT_DELAY_SECONDS}.
     */
    private void beginRepeat(float direction) {
        requestScroll(direction * stepFraction);
        this.heldDirection = direction;
        repeatDelay.disconnect();
        UIDocument document = document();
        if (document == null) return;
        repeatDelay = document.scheduler().after(this, REPEAT_DELAY_SECONDS, () -> {
            // Let go before the pause ended: one step, and no repeat
            if (heldDirection != 0f && Input.isButtonDownNow(CgMouseCodes.LEFT_BUTTON)) {
                document.scheduler().every(this, this::tickFrame);
            } else {
                heldDirection = 0f;
            }
        });
    }

    /**
     * Runs the auto-repeat while a step button is held.
     *
     * <p>No longer has to check that the bar is still in the tree: a hook is OWNED by its node here,
     * so leaving the tree and being frozen both drop it. The old contract made that every ticker's own
     * business and named the hidden window that keeps ticking as a standing hazard.</p>
     */
    private void tickFrame(float deltaSeconds, Connection self) {
        if (heldDirection == 0f) { self.disconnect(); return; }
        // Poll the document's held button rather than wait for a mouse-up here: a release off the button
        // (or outside the window) reaches Input but never this listener, and the repeat would run forever.
        if (!Input.isButtonDownNow(CgMouseCodes.LEFT_BUTTON)) {
            heldDirection = 0f;
            { self.disconnect(); return; }
        }


        // A fraction of a line per frame, not a whole line per tick — small steps at full frame rate.
        requestScroll(heldDirection * stepFraction * HOLD_LINES_PER_SECOND * deltaSeconds);
        return;
    }

    /**
     * Emits a relative move. Falls back to applying it to this bar's own value when nobody is
     * listening, so a standalone {@code Scroller} (no container behind it) still works from its
     * buttons.
     */
    private void requestScroll(float deltaFraction) {
        if (onScrollIntent.hasListeners()) {
            onScrollIntent.emit(deltaFraction);
        } else {
            setValue(value + deltaFraction);
        }
    }

    private boolean isVertical() {
        return orientation == Orientation.VERTICAL;
    }

    /**
     * Pushes length and position into the thumb, as percentages of the track.
     *
     * <p>INLINE origin: both are runtime state, so they must outrank the sheet's resting rule, and
     * INLINE does. It was IMPORTANT, which also works and which the new engine may not use — that
     * origin sits above every author origin including {@code !important}, so a theme could never
     * override the thumb even deliberately. A theme still controls its thickness on the cross axis,
     * its background and its states.</p>
     */
    private void applyThumb() {
        float lengthPercent = visibleRatio * 100f;
        appliedPercent = thumbPercent();
        float positionPercent = value * (100f - appliedPercent);
        StyleGroup.inlinePipeline(thumb.getStyle().getLayoutGroup(), l -> {
            if (isVertical()) {
                l.heightPercent(lengthPercent).topPercent(positionPercent);
            } else {
                l.widthPercent(lengthPercent).leftPercent(positionPercent);
            }
        });
    }

    /** The thumb's length in percent of the groove: a sheet's {@code min-height} or {@code min-width} may exceed the ratio. */
    private float thumbPercent() {
        float percent = visibleRatio * 100f;
        Box groove = track.box(), laid = thumb.box();
        if (groove == null || laid == null) return percent;
        float room = isVertical() ? groove.height() : groove.width();
        if (room <= 0f) return percent;
        float length = isVertical() ? laid.height() : laid.width();
        // Within half a pixel the layout agrees with the ratio, or has not caught up with a new one
        return length - percent / 100f * room > 0.5f ? Math.min(100f, length / room * 100f) : percent;
    }

    // ── Dragging ────────────────────────────────────────────────────────────

    /**
     * The value that would put the thumb's <em>centre</em> under a track click.
     *
     * <p>Offsetting by half the thumb is what makes it land centred instead of starting there; the
     * denominator is the thumb's travel (groove minus thumb), not the groove, so clicking the very
     * end reaches exactly 1. {@link #setValue} clamps, so clicks in the half-thumb margins at each
     * end simply pin to the extremes.</p>
     */
    private float valueForThumbCentredAt(MouseEvent.Down event) {
        var local = toLocal(event.getPosition().x(), event.getPosition().y());
        var groove = track.box();
        var t = thumb.box();

        float pos = isVertical() ? local.y() : local.x();
        float start = isVertical() ? groove.y() : groove.x();
        float grooveLength = isVertical() ? groove.height() : groove.width();
        float thumbLength = isVertical() ? t.height() : t.width();

        float travel = Math.max(1f, grooveLength - thumbLength);
        return (pos - start - thumbLength / 2f) / travel;
    }

    /** Distance the thumb can travel: the GROOVE minus the thumb's own length — not the whole bar,
     * which would be wrong the moment a theme shows the head/tail buttons. */
    private float travelLength() {
        var groove = track.box();
        var t = thumb.box();
        float span = isVertical() ? groove.height() - t.height() : groove.width() - t.width();
        return Math.max(1f, span);
    }

    /** Takes the RAW pointer position — {@code Drag} converts to local space itself. */
    private void beginDrag(float rawMouseX, float rawMouseY) {
        var window = document();
        if (window == null) return;
        this.dragStartValue = this.value;
        this.dragging = true;
        onDragging.emit(true);
        float travel = travelLength();
        // An anonymous class rather than a lambda so onDragEnd can clear the dragging flag — a
        // container reads it to decide between an instant landing and an eased one.
        Drag.start(this, rawMouseX, rawMouseY,
                new Drag.Listener() {
                    @Override
                    public void onDragUpdate(float mx, float my, float sx, float sy, float dx, float dy) {
                        // Delta from the grab point, so grabbing the thumb anywhere along its length
                        // doesn't teleport it under the cursor — as Slider and SplitView do.
                        float delta = isVertical() ? dy : dx;
                        setValue(dragStartValue + delta / travel);
                    }

                    @Override
                    public void onDragEnd(float mx, float my) {
                        dragging = false;
                        onDragging.emit(false);
                    }
                });
    }
}
