package com.crystalgui.widget.scroll;

import com.crystalgui.style.property.visual.ScrollbarColor;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.property.visual.ScrollbarWidth;
import com.crystalgui.style.property.visual.scroll.ScrollbarGutter;
import com.crystalgui.ui.contract.ViewState;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.ui.service.Input;
import com.crystalgui.ui.input.keymap.KeyStroke;
import com.crystalgui.ui.dom.*;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.AlignItems;
import com.crystalgraphics.platform.input.CgModifiers;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.OverscrollBehavior;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.FlexWrap;
import com.crystalgui.ui.box.Box;
import javax.annotation.Nullable;

/**
 * A scroll container with visible scrollbars.
 *
 * <p><b>Your children are ordinary children.</b> There is no viewport or content wrapper to reach
 * through — {@code append} puts content in exactly as it does on a {@code <div>}:</p>
 *
 * <pre>{@code
 * ScrollerView list = new ScrollerView();
 * list.append(rowA);   // a direct child, like any element
 * list.append(rowB);
 * }</pre>
 *
 * <p>That is the whole reason this class is thin. Scrolling itself is an <b>element capability</b> —
 * any element with a scrolling {@code overflow} scrolls, offset by {@code scrollTop}/
 * {@code scrollLeft} through the transform chain. This adds only the two scrollbars, so if you don't
 * want visible bars you don't need this class at all: {@code overflow: hidden} on a plain element is
 * already scrollable, which is exactly what CSS says.</p>
 *
 * <p>What a caller adds lands in a {@link UISlot} inside the shadow tree, which is how a widget with
 * its own parts still takes content: the bars and the corner cannot be reached by a rule aimed at your
 * rows, and your rows cannot be reached by a rule aimed at the bars. The slot is content-sized, so the
 * scroll extent Taffy computes is the content's — the bars are absolutely positioned and contribute
 * nothing to it.</p>
 *
 * <p>Contrast LDLib2's {@code ScrollerView}: a verticalContainer wrapping a viewPort wrapping another
 * wrapper wrapping a viewContainer, plus two five-node scrollers — 13 nodes and five levels before your
 * content. This has a slot and three parts.</p>
 */
public class ScrollerView extends UIElement implements ViewState {

    @Override
    public boolean drawsOwnScrollbars() {
        return true;
    }

    /** Where a smooth scroll is heading, which is the offset itself when nothing is easing. */
    public float getTargetScrollTop() {
        return scrolled() ? scrollState().aimTop() : scrollTop();
    }

    /** @see #getTargetScrollTop() */
    public float getTargetScrollLeft() {
        return scrolled() ? scrollState().aimLeft() : scrollLeft();
    }

    // The scroll extents live on the box: geometry, which is not the node's. 0 with no box.
    private float maxScrollTop() {
        return box() == null ? 0f : box().maxScrollTop();
    }

    private float minScrollLeft() {
        return box() == null ? 0f : box().minScrollLeft();
    }

    /** How far there is to scroll across. A {@code vertical-rl} view scrolls leftwards, from {@link #minScrollLeft} to 0. */
    private float horizontalRange() {
        return box() == null ? 0f : box().maxScrollLeft() - box().minScrollLeft();
    }

    private float clientWidth() {
        return box() == null ? 0f : box().clientWidth();
    }

    private float clientHeight() {
        return box() == null ? 0f : box().clientHeight();
    }

    private float scrollWidth() {
        return box() == null ? 0f : box().scrollWidth();
    }

    private float scrollHeight() {
        return box() == null ? 0f : box().scrollHeight();
    }


    public static final Name NAME = Name.of("scrollerview");

    /** {@code scrollerview::part(v-scroller)} in a sheet. */
    /**
     * On every {@code ScrollerView}, so a sheet can reach one without naming its subclass.
     *
     * <p>The bars already learned this: a rule keyed on {@code scrollerview, listview, treeview,
     * tableview, texteditor} misses {@code ConfiguratorPanel}, because a widget's cascade identity is
     * its TAG and a subclass answers its own. Adding a subclass is one line somewhere else, nothing
     * links the two, and the omission is silent — the inspector simply never scrolled smoothly while
     * every other panel did.</p>
     */
    public static final String SCROLL_VIEW_STATE = "scroll-view";

    public static final String V_SCROLLER_PART = "v-scroller";
    /** {@code scrollerview::part(h-scroller)}. */
    public static final String H_SCROLLER_PART = "h-scroller";
    /** The slot what it scrolls goes through: {@code scrollerview::part(viewport)}. */
    public static final String VIEWPORT_PART = "viewport";
    /** The square where the two bars meet — a browser's {@code ::-webkit-scrollbar-corner}. */
    public static final String CORNER_PART = "corner";

    /**
     * On the view while its <b>vertical</b> bar is showing — the sheet's cue to reserve a gutter for it.
     *
     * <h3>Why the sheet needs telling at all</h3>
     *
     * <p>The bars are absolutely positioned, so they take no room and content runs underneath them: a
     * tree's selection band and the inspector's section headers both ran under the bar and were cut off
     * by it. The web's answer is {@code scrollbar-gutter}, and this is the state that property needs —
     * whether a bar is actually there. It cannot be derived in CSS, because "is this overflowing" is not
     * a thing a selector can ask.</p>
     *
     * <p>Only while the bar is SHOWING, so a panel with nothing to scroll does not carry a dead margin
     * down its right-hand edge. That makes the gutter appear with the bar, which is what every stable
     * gutter trades away — and the trade is right here, where most panels never scroll at all.</p>
     */
    public static final String V_GUTTER_STATE = "gutter";
    /** On the view while it keeps a gutter on the other side too, for {@code scrollbar-gutter: stable both-edges}. */
    public static final String V_GUTTER_BOTH_STATE = "gutter-both-edges";
    /** On the view while {@code scrollbar-width} is {@code thin}. */
    public static final String THIN_BARS_STATE = "thin-scrollbars";

    private final ShadowRoot shadow;
    private final UISlot viewport;
    private final Scroller verticalScroller;
    private final Scroller horizontalScroller;
    private final UIElement corner;

    /** Guards the two-way sync between scroll offset and bar value from feeding back on itself. */
    private boolean syncing = false;
    private boolean scrollbarsVisible = true;

    /** @see #setFitsMainAxis */
    private boolean fitsMainAxis;

    /** @see #setFitsCrossAxis */
    private boolean fitsCrossAxis;

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

    public ScrollerView() {
        this(NAME);
    }

    /**
     * The constructor a subclass hands its own kind to.
     *
     * <p>Without one a subclass reports {@code scrollerview} — {@code ConfiguratorPanel} extends this,
     * and a theme's {@code configuratorpanel { }} would have matched nothing while every
     * {@code scrollerview} rule reached it. The standing rule: a subclass inherits its parent's kind
     * unless it is GIVEN one, and only the parent can offer the seam.</p>
     */
    protected ScrollerView(Name name) {
        super(name);
        setState(SCROLL_VIEW_STATE, true);
        // CLICKING A SCROLLING PANEL FOCUSES IT, which is what makes the arrows scroll it and what tells
        // the chrome around it that it is the panel you are working in.
        //
        // `ListView` and `TextEditor` each set exactly this on themselves, and the base they share set
        // nothing -- so a subclass that did not remember got no focus at all. `Focus.pressed` walks up to
        // the nearest ancestor that takes focus on click and blurs when it finds none, so a press on the
        // inspector's body cleared the focus owner outright: its tab went grey, because a tab is tinted
        // from `:focus-within` on the container and there was no longer any focus within anything.
        //
        // NOT_TABBABLE deliberately, unlike those two: they are things you Tab TO, and making every
        // scrolling box in the application a tab stop would put a stop on each popup host and panel
        // body between the ones a keyboard user actually wants. A subclass that IS a destination sets
        // its own policy and overrides this -- both of them already do.
        setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        StyleGroup.defaultPipeline(getStyle().getGeneralGroup(), g -> g.overflow(Overflow.AUTO));

        // A SLOT, which is what replaced `acceptsPublicChildren() == true`. A caller's children are
        // still added with append() and still scroll; they simply land in the slot rather than beside
        // the bars, so nothing a caller adds can collide with a part and no ordering rule has to be
        // remembered. The slot is content-sized, so the scroll extent Taffy computes for this box is
        // the content's -- the bars are absolutely positioned and contribute nothing to it.
        this.shadow = attachShadow();
        this.viewport = new UISlot();
        this.viewport.set(Attribute.PART, VIEWPORT_PART);
        // THE SLOT MUST FILL THE VIEW'S WIDTH, and it does not by default: a slot is an ordinary box
        // and this engine's Taffy default is `flex-shrink: 0` with an `auto` basis, so it sizes to its
        // CONTENT. A caller's `width: 100%` row then resolves against the slot rather than against the
        // view -- measured at 42px inside a 776px scroller, which reads as the rows being unstyled
        // rather than as the box around them having collapsed.
        //
        // HEIGHT IS A MINIMUM, NEVER A SIZE, and the distinction is the whole of a scroll container:
        // `min-height: 100%` fills the viewport when the content is shorter and gets out of the way the
        // moment it is taller, which is exactly what a viewport is for. Leaving it unconstrained is what
        // the comment below argued for and it is only half right -- content must be free to EXCEED the
        // viewport, and it must also be able to FILL one.
        //
        // Nothing inside could fill before this. A window's content slot is a ScrollerView, so the whole
        // Crystal Editor -- rails, project panel, tab strip, editor, console, status bar -- was laid out
        // at its own natural height inside a 490px window: measured at `slot 582x78` under a
        // `scrollerview 582x468`, which on screen is a menu bar, a 78px sliver and nothing else. It reads
        // as the workbench having failed to build rather than as the box around it having no height.
        //
        // Height is deliberately not a fixed size: the content must be free to exceed the viewport,
        // which is the whole point of a scroll container.
        // WIDTH IS A MINIMUM TOO, for the same reason height is, and it was a SIZE -- which is what
        // stopped every band, divider and selection stripe at the viewport's right edge the moment the
        // content was wider than it. Scrolled right you saw rows running on under headers that had
        // ended, because a `width: 100%` row resolved against the VIEW while the row beside it had
        // grown past it.
        //
        // `min-width: 100%` keeps the case the note below is about -- content narrower than the view
        // still fills it, so a caller's `width: 100%` row cannot collapse to its content -- and lets the
        // slot grow to the widest row when something exceeds it, so everything in it lines up against
        // one width rather than two.
        // AND `align-self`, or the minimum above cannot be exceeded: a slot is this view's only flex
        // child, so the view's own `align-items` STRETCHES it across the cross axis and a stretched item
        // takes the container's size rather than its own content's. The minimum then never binds
        // upwards, and the slot is the viewport's width however wide the content is.
        StyleGroup.defaultPipeline(viewport.getStyle().getLayoutGroup(),
                // flexGrow too: a browser can't take a percentage of a height that came from flexing against a
                // min-height, and the slot would be 0 tall
                l -> l.minWidthPercent(100f).minHeightPercent(100f).flexGrow(1f)
                        .alignSelf(AlignItems.FLEX_START));
        // Here, not in the sheet: an owner says `row` at this origin, which a sheet would beat
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(), l -> l.flexDirection(FlexDirection.COLUMN));
        mirrorFlexContainer();
        shadow.append(viewport);

        this.verticalScroller = newBar(Scroller.Orientation.VERTICAL, V_SCROLLER_PART);
        this.horizontalScroller = newBar(Scroller.Orientation.HORIZONTAL, H_SCROLLER_PART);

        // Fills the gap the two bars leave for each other, so it isn't a hole showing the content
        // through. Same pinning/exemption as a bar; sized from their thicknesses in reserveCorner.
        // At the bars' scale, as they are: the square they leave each other is theirs
        this.corner = new UIElement() {
            @Override
            public boolean followsPageZoom() {
                return false;
            }
        };
        this.corner.set(Attribute.PART, CORNER_PART);
        StyleGroup.defaultPipeline(corner.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).right(0).bottom(0));
        StyleGroup.defaultPipeline(corner.getStyle().getGeneralGroup(), g -> g.zIndex(1));
        shadow.append(corner);
        corner.setScrollExempt(true);

        // A DRAG must land instantly or the thumb lags the cursor by the smooth-scroll duration;
        // a button or track-page click should ease, the way browser scrollbar arrows do. The bar
        // reports which is happening, so the same listener serves both.
        verticalScroller.attachListener(v -> {
            if (syncing) return;
            float top = v * maxScrollTop();
            if (verticalScroller.isDragging()) setScrollOffsets(scrollLeft(), top);
            else scrollTo(scrollLeft(), top);
        });
        horizontalScroller.attachListener(v -> {
            if (syncing) return;
            float left = minScrollLeft() + v * horizontalRange();
            if (horizontalScroller.isDragging()) setScrollOffsets(left, scrollTop());
            else scrollTo(left, scrollTop());
        });

        // Relative nudges (buttons, track paging) apply to the TARGET, not the rendered offset —
        // otherwise a second click during an in-flight animation would start over from wherever the
        // ease had got to, and repeated clicks wouldn't accumulate.
        verticalScroller.onScrollIntent.connect(
                f -> scrollBy(0f, f * scrollHeight()));
        horizontalScroller.onScrollIntent.connect(
                f -> scrollBy(f * scrollWidth(), 0f));
        // A drag writes the offset itself; letting go snaps from where it was left
        verticalScroller.onDragging.connect(held -> scrollState().hold(held));
        horizontalScroller.onDragging.connect(held -> scrollState().hold(held));

        // The wheel is handled HERE, not by the engine. A bare UIElement is programmatic-only however
        // its overflow is set; opting in is what makes something a scroll *view*. Relative to the
        // target so notches spun in quick succession accumulate instead of each restarting the ease.
        // A BUBBLE listener, not attachDefaultListener: the wheel's target is whichever row is under
        // the cursor, not this view, and default listeners only fire in the TARGET phase.
        this.events.getGroup(MouseEvent.Scroll.class).connect(event -> {
            if (!isEnabled()) return;
            // Mod+wheel is NOT scrolling. Declining it here is what lets it fall through to the keymap,
            // where `editor.zoomIn` and anything else can bind it -- and declining is the only way, since
            // the resolver runs after dispatch and only on what nothing consumed. Shift+wheel is still
            // ours: it is this view's horizontal scroll, and the convention everywhere.
            int held = Input.modifiersNow();
            if (CgModifiers.hasCtrl(held)
                    || CgModifiers.hasSuper(held)) {
                return;
            }
            int modifiers = held;

            // MOD+WHEEL IS NOT OURS. Input only consults the keymap for a wheel nothing default-prevented,
            // so consuming this is what stopped `Mod+WheelUp` reaching editor.zoomIn -- the scroller took
            // the gesture and the binding never fired. Plain and Shift+wheel stay ours.
            if (KeyStroke.hasMod(modifiers)) return;

            // Shift+wheel scrolls horizontally — the convention everywhere, and the only way to reach
            // a horizontal overflow with a plain vertical wheel.
            boolean horizontal = CgModifiers.hasShift(modifiers);

            // ...and on a view that can ONLY scroll sideways, the plain wheel drives that axis too.
            // Otherwise a horizontal-only strip (a tab bar, a toolbar) simply ignores the wheel and
            // looks broken — you'd have to know to hold shift. Browsers do the same.
            if (!horizontal && maxScrollTop() <= 0f && horizontalRange() > 0f) horizontal = true;

            Box shown = box();
            float view = shown == null ? 0f : horizontal ? shown.clientWidth() : shown.clientHeight();
            float delta = event.getScroll() * Math.min(wheelStep(), Math.max(1f, view * WHEEL_MOST_OF_VIEW));

            // THE GESTURE BELONGS TO ONE VIEW. A view further out holding it lets this one pass the wheel on
            // untouched; this one holding it keeps it even at the end. @see Input#wheelLatch
            UIDocument window = document();
            UIElement latched = window == null ? null : window.input().wheelLatch();
            if (latched != null && latched != this && isComposedAncestor(latched)) return;

            float before = horizontal ? getTargetScrollLeft() : getTargetScrollTop();
            if (horizontal) scrollBy(delta, 0f);
            else scrollBy(0f, delta);
            float after = horizontal ? getTargetScrollLeft() : getTargetScrollTop();

            // Claimed when it moved us, when the gesture is already ours, or when this view contains its
            // overscroll; otherwise it chains to an outer scroller, as browsers do between gestures.
            boolean scrollable = (horizontal ? horizontalRange() : maxScrollTop()) > 0f;
            OverscrollBehavior overscroll = getStyle().computed().get(horizontal
                    ? StylePropertyRegistry.OVERSCROLL_BEHAVIOR_X : StylePropertyRegistry.OVERSCROLL_BEHAVIOR_Y);
            boolean contains = scrollable && overscroll != null && overscroll != OverscrollBehavior.AUTO;
            if (after != before || latched == this || contains) {
                if (window != null && (after != before || latched == this)) window.input().latchWheel(this);
                event.preventDefault();
                event.stopPropagation();
            }
        });
    }

    private boolean isComposedAncestor(UIElement candidate) {
        for (UIElement at = composedParent(); at != null; at = at.composedParent()) {
            if (at == candidate) return true;
        }
        return false;
    }

    private Scroller newBar(Scroller.Orientation orientation, String partName) {
        Scroller bar = new Scroller();
        bar.setOrientation(orientation);
        bar.set(Attribute.PART, partName);
        // Absolutely positioned so the bars overlay the content rather than taking a slice of the
        // flex line — the CSS `overflow: auto` look, and it keeps children laying out as if the bars
        // weren't there.
        StyleGroup.defaultPipeline(bar.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE));
        // Above the content, always — browsers paint scrollbars on top of everything they scroll.
        // Required, not cosmetic: sortedChildren orders equal z-index by *later-inserted first*, and
        // the bars are created in this constructor, so every row added afterwards would sort above
        // them. The bar would then be behind the content and unclickable — which is exactly how it
        // first behaved.
        StyleGroup.defaultPipeline(bar.getStyle().getGeneralGroup(), g -> g.zIndex(1));
        shadow.append(bar);
        // Painted outside this element's scroll translate, so the bar stays pinned instead of
        // scrolling away with the content. Browsers get this free by not making scrollbars nodes.
        bar.setScrollExempt(true);
        return bar;
    }

    /** The vertical bar, exposed for styling/inspection. */
    public Scroller verticalScroller() {
        return verticalScroller;
    }

    public Scroller horizontalScroller() {
        return horizontalScroller;
    }

    /**
     * Pushes the current scroll state into the bars: thumb length from the visible fraction, thumb
     * position from the offset, and visibility per {@code overflow}
     * ({@code auto} shows a bar only when that axis actually overflows; {@code scroll} always does).
     *
     * <p>Call after the content changes. Cheap and idempotent.</p>
     */
    /**
     * Gives the slot the view's own {@code flex-direction}, {@code align-items}, {@code justify-content},
     * {@code flex-wrap} and gaps.
     *
     * <p><b>A slot is a real box between a host and its content, so it is the flex container the
     * content actually lays out in</b> — and none of the three inherits. The slot used to state
     * {@code COLUMN} outright, which made a horizontal scroller impossible: a TabView's tab rail is a
     * {@code ScrollerView}, its sheet gives the rail a row, and its tabs stacked vertically anyway,
     * each one full width. That took two more symptoms with it — the rail became a VERTICAL scroll
     * container, so it ate wheel notches meant for the page, and the strip bar it sized was for an axis
     * nothing scrolls on.</p>
     *
     * <p><b>Alignment is the same trap and cost a second round.</b> Three shipped rules set
     * {@code align-items} on a rail, and the dock's is {@code center} — which centred the SLOT inside
     * the rail (where it already filled it) and left the slot stretching the tabs to the rail's full
     * height. Measured: a dock tab is 17.0 tall on the old engine and was 22.0 here, so every editor
     * tab's focus ring was five pixels taller than its label needed. It reads as a restyle rather than
     * as a box having appeared between two elements that used to be adjacent.</p>
     *
     * <p>{@code justify-content} is mirrored with them although nothing sets it on a scroller today: it
     * is the identical shape, and leaving it would arm the same trap for whoever writes that rule. So is
     * {@code flex-wrap}, which a tab rail set in multiple-rows mode and nothing wrapped.</p>
     *
     * <p>Mirroring rather than inheriting is the narrowest fix that is also correct: a scroll
     * container's direction IS the axis its content runs along, and alignment set on a scroller is
     * alignment meant for what it scrolls. Written at DEFAULT origin so a sheet can still address the
     * view itself, and re-run from {@link #computedChanged} because a theme may set any of them long
     * after construction — a rail that is a row until the first restyle is worse than one that is never
     * a row, because only one of the two is reproducible.</p>
     */
    private void mirrorFlexContainer() {
        // getStyle(), not computedStyle(): computedChanged runs before that snapshot is dropped
        FlexDirection direction = getStyle().getComputed(LayoutProperties.FLEX_DIRECTION);
        AlignItems align = getStyle().getComputed(LayoutProperties.ALIGN_ITEMS);
        AlignContent justify = getStyle().getComputed(LayoutProperties.JUSTIFY_CONTENT);
        FlexWrap wrap = getStyle().getComputed(LayoutProperties.FLEX_WRAP);
        boolean row = direction == FlexDirection.ROW || direction == FlexDirection.ROW_REVERSE;
        StyleGroup.defaultPipeline(viewport.getStyle().getLayoutGroup(),
                l -> {
                    l.flexDirection(direction == null ? FlexDirection.COLUMN : direction);
                    if (align != null) l.alignItems(align);
                    if (justify != null) l.justifyContent(justify);
                    l.flexWrap(wrap == null ? FlexWrap.NO_WRAP : wrap);
                    l.set(LayoutProperties.ROW_GAP, gap(LayoutProperties.ROW_GAP));
                    l.set(LayoutProperties.COLUMN_GAP, gap(LayoutProperties.COLUMN_GAP));
                    // THE VIEW'S LENGTH ALONG THE CONTENT'S AXIS, or content-sized. @see #setFitsMainAxis
                    boolean fitsWidth = row ? fitsMainAxis : fitsCrossAxis;
                    boolean fitsHeight = row ? fitsCrossAxis : fitsMainAxis;
                    if (fitsWidth) l.widthPercent(100f);
                    else l.widthAuto();
                    if (fitsHeight) l.heightPercent(100f);
                    else l.heightAuto();
                });
    }

    private LengthPercentageAuto gap(StyleProperty<LengthPercentageAuto> own) {
        LengthPercentageAuto longhand = getStyle().getComputed(own);
        return longhand != null ? longhand : LengthPercentageAuto.ZERO;
    }

    /**
     * Lays the content out within the view along the axis it runs, as a CSS container sizes its items, instead of
     * letting it grow past the view to be scrolled: what a row whose items squeeze or wrap needs.
     *
     * <pre>{@code
     * rail.setFitsMainAxis(true);   // tabs shrink or wrap to the rail's width
     * }</pre>
     *
     * <p>Off by default, and not merely an optimisation of it: the slot is content-sized so that content can
     * exceed the view, and every list that scrolls relies on that. Items that cannot shrink still overflow, and
     * still scroll.</p>
     */
    /**
     * Lays the content out at the view's size across the axis it runs, as a page fills its window's width, instead of
     * growing to its content's longest line: what a window's content wants, which scrolls down and not sideways.
     *
     * <pre>{@code
     * windowContent.setFitsCrossAxis(true);   // a column fills the width; a long line clips or wraps, not widens it
     * }</pre>
     *
     * <p>Off by default: a list whose rows are wider than it scrolls sideways to them. Content that cannot shrink
     * still overflows, and still scrolls.</p>
     */
    public ScrollerView setFitsCrossAxis(boolean fits) {
        if (fitsCrossAxis == fits) return this;
        fitsCrossAxis = fits;
        mirrorFlexContainer();
        return this;
    }

    public ScrollerView setFitsMainAxis(boolean fits) {
        if (fitsMainAxis == fits) return this;
        fitsMainAxis = fits;
        mirrorFlexContainer();
        return this;
    }

    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue,
                                @Nullable Object newValue) {
        super.computedChanged(property, oldValue, newValue);
        if (property == LayoutProperties.FLEX_DIRECTION
                || property == LayoutProperties.ALIGN_ITEMS
                || property == LayoutProperties.JUSTIFY_CONTENT
                || property == LayoutProperties.FLEX_WRAP
                || property == LayoutProperties.ROW_GAP
                || property == LayoutProperties.COLUMN_GAP) mirrorFlexContainer();
    }

    public void refreshScrollers() {
        syncing = true;
        try {
            Overflow overflowX = getStyle().getGeneralGroup().overflowX();
            Overflow overflowY = getStyle().getGeneralGroup().overflowY();

            float maxTop = maxScrollTop();
            float maxLeft = horizontalRange();

            paintBars(computedStyle().get(StylePropertyRegistry.SCROLLBAR_COLOR),
                    computedStyle().get(StylePropertyRegistry.COLOR));
            setState(THIN_BARS_STATE, computedStyle().get(StylePropertyRegistry.SCROLLBAR_WIDTH) == ScrollbarWidth.THIN);
            boolean showsVertical = barsShown() && overflowY.showsScrollbar(maxTop > 0f);
            // A stable gutter is kept with nothing to scroll, for any value that could
            ScrollbarGutter gutter = computedStyle().get(StylePropertyRegistry.SCROLLBAR_GUTTER);
            boolean room = showsVertical || gutter.stable() && barsShown() && overflowY.isScrollContainer();
            setState(V_GUTTER_STATE, room);
            setState(V_GUTTER_BOTH_STATE, room && gutter.bothEdges());
            updateBar(verticalScroller, overflowY, maxTop > 0f,
                    clientHeight(), scrollHeight(), maxTop > 0f ? scrollTop() / maxTop : 0f);
            updateBar(horizontalScroller, overflowX, maxLeft > 0f,
                    clientWidth(), scrollWidth(), maxLeft > 0f ? (scrollLeft() - minScrollLeft()) / maxLeft : 0f);
            reserveCorner(overflowX, overflowY, maxTop > 0f, maxLeft > 0f);
        } finally {
            syncing = false;
        }
    }

    /**
     * Stops each bar short of the other when both are showing, leaving the empty square browsers put
     * in the bottom-right corner.
     *
     * <p>Without it the two bars run their full length and overlap in that corner — and with the step
     * buttons enabled the two tail buttons land on top of each other, which is what made the overlap
     * obvious. The CSS pins both bars with {@code bottom: 0}/{@code right: 0}; this overrides the far
     * edge at INLINE origin, since whether a corner is needed is runtime state, not something a
     * stylesheet can know.</p>
     */
    private void reserveCorner(Overflow overflowX, Overflow overflowY, boolean vOverflowing, boolean hOverflowing) {
        boolean both = barsShown()
                && overflowY.showsScrollbar(vOverflowing) && overflowX.showsScrollbar(hOverflowing);
        // NULL-CHECKED, and zero is the right answer here specifically: a bar that is not shown is
        // `display: none`, so it HAS no box, and a bar that is not there reserves no corner. Written
        // out rather than hidden behind an accessor that answers 0 for everything, because "not laid
        // out" and "zero wide" are different facts and only this method knows they coincide.
        Box vBar = verticalScroller.box();
        Box hBar = horizontalScroller.box();
        float vThickness = vBar == null ? 0f : vBar.width();
        float hThickness = hBar == null ? 0f : hBar.height();

        StyleGroup.inlinePipeline(verticalScroller.getStyle().getLayoutGroup(),
                l -> l.bottom(both ? hThickness : 0f));
        StyleGroup.inlinePipeline(horizontalScroller.getStyle().getLayoutGroup(),
                l -> l.right(both ? vThickness : 0f));

        // Fill the gap they just left each other, rather than leaving a hole onto the content.
        StyleGroup.inlinePipeline(corner.getStyle().getLayoutGroup(),
                l -> l.display(both ? TaffyDisplay.FLEX : TaffyDisplay.NONE)
                        .width(both ? vThickness : 0f)
                        .height(both ? hThickness : 0f));
    }

    /** The square between the two bars, exposed for styling. */
    public UIElement corner() {
        return corner;
    }

    public boolean isScrollbarsVisible() {
        return scrollbarsVisible;
    }

    /**
     * Hides the bars while leaving the view fully scrollable by wheel and by API.
     *
     * <p>Not expressible in CSS: the bars' {@code display} is runtime state written at INLINE origin,
     * which an ordinary stylesheet rule cannot outrank (a deliberate {@code !important} still can,
     * which is the right answer -- a theme that really means it should win). Distinct from {@code overflow: hidden}, which also
     * hides the bars but forbids user scrolling entirely.</p>
     *
     * <p>The case this exists for is a bar that would sit <em>on top of</em> the content rather than
     * beside it — the bars are absolutely positioned, so on a short strip (a tab bar, a toolbar) the
     * horizontal bar covers the bottom few pixels of what it is supposed to be scrolling.</p>
     */
    public ScrollerView setScrollbarsVisible(boolean scrollbarsVisible) {
        if (this.scrollbarsVisible == scrollbarsVisible) return this;
        this.scrollbarsVisible = scrollbarsVisible;
        refreshScrollers();
        return this;
    }

    /** What the bars were last told; the theme's own while {@code barThemed}. */
    private boolean barThemed = true;
    private int barThumb, barTrack;

    /** The bars read their colours from these variables, so {@code scrollbar-color} only sets them. */
    private void paintBars(ScrollbarColor color, int current) {
        boolean themed = color.auto();
        int thumbArgb = themed ? 0 : color.thumb().resolve(current), trackArgb = themed ? 0 : color.track().resolve(current);
        if (themed == barThemed && thumbArgb == barThumb && trackArgb == barTrack) return;
        barThemed = themed;
        barThumb = thumbArgb;
        barTrack = trackArgb;
        String thumb = themed ? null : CgColor.toHex(thumbArgb), track = themed ? null : CgColor.toHex(trackArgb);
        for (Scroller bar : new Scroller[]{verticalScroller, horizontalScroller}) {
            bar.setVariable("--scrollbar-thumb", thumb);
            bar.setVariable("--scrollbar-thumb-hover", thumb);
            bar.setVariable("--scrollbar-thumb-pressed", thumb);
            bar.setVariable("--scrollbar-track", track);
        }
    }

    private boolean barsShown() {
        return scrollbarsVisible && computedStyle().get(StylePropertyRegistry.SCROLLBAR_WIDTH) != ScrollbarWidth.NONE;
    }

    private void updateBar(Scroller bar, Overflow overflow, boolean overflowing,
                           float client, float content, float value) {
        boolean visible = barsShown() && overflow.showsScrollbar(overflowing);
        StyleGroup.inlinePipeline(bar.getStyle().getLayoutGroup(),
                l -> l.display(visible ? TaffyDisplay.FLEX : TaffyDisplay.NONE));
        if (!visible) return;
        bar.setVisibleRatio(content <= 0f ? 1f : client / content);
        // One arrow click = one line, regardless of how long the list is. Expressed as a fraction
        // because the bar works in 0..1 and has no idea of the content's pixel size; without this the
        // default fraction would make a click jump further the more content there is, which is the
        // opposite of how a browser's arrows feel.
        bar.setStepFraction(content <= 0f ? 0f : LINE_HEIGHT_PX / content);
        bar.setValue(value);
    }

    /** What a single scrollbar-arrow click moves. */
    private static final float LINE_HEIGHT_PX = 80f;

    /** Wheel deltas arrive already normalised to this engine's top-left-origin convention (same sign
     * as Y), so a positive notch is wheel-DOWN and increases scrollTop. */
    private static final float WHEEL_PIXELS_PER_NOTCH = 100f;

    /** How many lines of text one wheel notch moves: Windows' default. */
    protected static final int WHEEL_LINES = 3;

    /** How far a notch goes at most, as a share of the view, so what was at its edge stays in sight: Chromium's. */
    private static final float WHEEL_MOST_OF_VIEW = 0.875f;

    /**
     * How far one wheel notch scrolls, in pixels: Chrome's 100. A view with lines of its own answers three of those.
     *
     * <pre>{@code
     * protected float wheelStep() {
     *     return WHEEL_LINES * lineHeight();
     * }
     * }</pre>
     */
    protected float wheelStep() {
        return WHEEL_PIXELS_PER_NOTCH;
    }

    /**
     * Scrolls, and keeps the bars with it.
     *
     * <p>Was an override of the element's own {@code setScroll}, which this engine has no hook for —
     * scroll is the BOX's and a node cannot intercept a write to it. That is not a loss: everything
     * that scrolls this view already goes through one of the entry points below, and the post-layout
     * refresh catches whatever does not. What it does mean is that the resync is driven by geometry
     * rather than by a call, which is the honest direction: the bar's state is derived from measured
     * sizes and nothing else.</p>
     */
    @Override
    public void saveView(CgStateMap<?> out) {
        float[] aim = restoring;
        out.putFloat("scrollLeft", aim != null ? aim[0] : getTargetScrollLeft())
                .putFloat("scrollTop", aim != null ? aim[1] : getTargetScrollTop());
    }

    /** Aimed at by a restore before this view had a size, which would clamp it to 0; applied after its next layout. */
    private float[] restoring;

    @Override
    public void restoreView(CgStateMap<?> in) {
        restoring = new float[] {in.getFloat("scrollLeft", 0f), in.getFloat("scrollTop", 0f)};
        if (box() != null && box().scrollHeight() > 0f) applyRestore();
    }

    private void applyRestore() {
        float[] aim = restoring;
        restoring = null;
        if (aim != null) setScroll(aim[0], aim[1]);
    }

    public ScrollerView setScroll(float left, float top) {
        scrollTo(left, top);
        if (!syncing) refreshScrollers();
        return this;
    }

    /**
     * Resyncs the bars whenever this view's geometry changes.
     *
     * <p>Needed because bar state is derived from measured sizes, and those only exist after a
     * layout. In particular {@link #reserveCorner} reads the horizontal bar's thickness — on the very
     * frame that bar becomes visible it has not been laid out yet and still measures zero, so the
     * corner would be skipped and the two bars would overlap until something else happened to
     * refresh. Reacting to the layout instead of trusting callers to re-call
     * {@link #refreshScrollers} closes that gap.</p>
     *
     * <p>A standing POST-LAYOUT hook rather than an {@code onLayoutChanged} override, which this
     * engine has no counterpart for: layout is one pass with no feedback into it, and anything that
     * must READ a measured box goes here. It also covers what the old {@code setScroll} override
     * did — a smooth scroll moves the offset over several frames and the thumb has to travel with
     * it, which now falls out of the hook running every frame rather than needing a second ticker
     * started from inside a setter.</p>
     */
    @Override
    protected void connected() {
        // STANDING, for this view's whole life in the tree: bar state is derived from measured sizes,
        // so it has to be recomputed after every layout rather than after every call that might have
        // changed one. Dropped for free when the view leaves the tree or is frozen -- the hook is
        // owned by this node.
        document().scheduler().afterLayout(this, this::refreshAfterLayout);
    }

    private void refreshAfterLayout(float deltaSeconds) {
        if (restoring != null) applyRestore();
        if (!syncing) refreshScrollers();
    }


    /**
     * Whether a caller's content moves with the view, or the subclass moves it itself.
     *
     * <h3>Exemption only cancels the offset of the box that HOSTS you</h3>
     *
     * <p>The bars, the corner and anything else beside the slot are direct children of this view, so
     * {@code setScrollExempt(true)} on one of them cancels this view's own scroll and they hold still.
     * A node a subclass appends is NOT beside them — it lands in the slot, one level further down, and
     * by then the offset is already baked into the slot's matrix. {@code BoxTree.compose} says so where
     * it applies the rule: <em>"an element that wanted to opt out any further down would be undoing an
     * offset already baked into its parent's matrix."</em> So the exemption is a no-op there, silently.
     * </p>
     *
     * <p><b>What that cost.</b> {@code TextEditor} positions its rows in DOCUMENT coordinates and moves
     * them with one matrix per layer — Monaco's {@code linesContent} — so its text viewport, gutter and
     * fold column are all {@code setScrollExempt(true)} and have been since they were written. All three
     * were in the slot, so all three scrolled anyway: the content moved by {@code scrollTop} from the
     * slot AND by {@code scrollTop} from the layer's own transform, arriving at <b>twice</b> the offset.
     * Measured at {@code scrollTop = 300}: the layer's transform read {@code translate(0, -300)} and its
     * {@code worldY} read {@code -600}.</p>
     *
     * <p>Doubling does not look like doubling. Which rows are REALISED is computed from {@code scrollTop}
     * and which rows are VISIBLE from twice it, so the two windows drift apart as you scroll: at
     * {@code scrollTop = 160} the realised rows were 8..40 while only those from 22 up were on screen —
     * a band of text at the top of the editor and blank below it, growing until past a viewport's worth
     * the two sets stop overlapping and the editor goes empty. At {@code scrollTop = 0} they coincide
     * exactly, which is why it was reported as appearing "the second I scroll down" and read as text
     * being destroyed rather than as text being drawn twice as far away as it was placed.</p>
     *
     * <p>The old engine could not reach this: its {@code ScrollerView} had no shadow root — <em>"your
     * children are ordinary children; there is no viewport or content wrapper to reach"</em> — so a
     * child was hosted by the scrolling box itself and its exemption applied.</p>
     */
    protected final void setContentScrollExempt(boolean exempt) {
        viewport.setScrollExempt(exempt);
    }
}
