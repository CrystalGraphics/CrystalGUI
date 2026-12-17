package com.crystalgui.widget.scroll;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.visual.ScrollBehavior;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.widget.scroll.Scroller;
import com.crystalgui.widget.scroll.ScrollerView;
import dev.vfyjxf.taffy.style.FlexDirection;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Scrollbar dragging and wheel handling, driven through the same entry point real input uses.
 *
 * <p>Value maths and static geometry can both look perfect while a drag never starts — that's how the
 * Slider shipped broken — so these push events through
 * {@link com.crystalgui.ui.input.UIInputHandler#consumeMouseEvent}.</p>
 */
public class ScrollerDragTest extends UiDocumentTestBase {

    private static final float VIEWPORT = 200f;
    private static final float ROW_H = 80f;
    private static final int ROWS = 5;                 // 400px content in a 200px box

    private ScrollerView view;

    /** Whether the stub adapter reports the left button as physically held — the Scroller polls this
     * to decide when to stop auto-repeating, since a release outside the button never reaches it. */
    private boolean mouseHeld = false;
    /** Whether the stub adapter reports SHIFT as held, for the shift+wheel case. */
    private boolean shiftHeld = false;

    @Before
    public void registerStubAdapter() {
        mouseHeld = false;
        shiftHeld = false;
        TestPlatformService.install().devices(TestPlatformService.holding(() -> shiftHeld ? CgModifiers.SHIFT : 0, button -> mouseHeld));
    }

    private ScrollerView setUp(float uiScale) {
        // The base's document persists across calls where the old fixture built a fresh UIWindow
        // each time, and `dragResultIsIndependentOfUiScale` calls this twice.
        document.removeAll();
        view = new ScrollerView();
        view.layout(l -> l.width(240).height(VIEWPORT).flexDirection(FlexDirection.COLUMN));
        for (int i = 0; i < ROWS; i++) {
            view.append(new UIElement().layout(l -> l.width(240).height(ROW_H)));
        }

        UIElement root = new UIElement().layout(l -> l.width(800).height(600));
        root.append(view);

        document.append(root);
        document.styles().setZoom(uiScale, 1f);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);

        frame();
        view.refreshScrollers();
        frame();
        return view;
    }



    /** The children lay out in the slot, so the view's gaps have to reach it. */
    @Test
    public void gapSpacesTheContent() {
        for (FlexDirection direction : new FlexDirection[]{FlexDirection.COLUMN, FlexDirection.ROW}) {
            setUp(1f);
            boolean row = direction == FlexDirection.ROW;
            view.removeAll();
            UIElement first = new UIElement().layout(l -> l.width(40).height(40));
            UIElement second = new UIElement().layout(l -> l.width(40).height(40));
            view.append(first);
            view.append(second);
            document.styleEngine().addStylesheet(StyleSheet.parse(
                    "scrollerview { flex-direction: " + (row ? "row" : "column") + "; gap: 12px; }"));
            view.layout(l -> l.flexDirection(direction));
            frame();
            frame();
            float apart = row ? second.box().x() - first.box().x() : second.box().y() - first.box().y();
            assertEquals(direction.name(), 52f, apart, 0.01f);
        }
    }

    /** Runs enough frames for a smooth scroll to settle. */
    private void settle() {
        for (int i = 0; i < 120; i++) frame();
    }

    private void mouseTo(int x, int y) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, -1L));
    }

    private void press(int x, int y) {
        document.input().consumeMouseEvent(
                new CgSystemInput.Mouse.Event(x, y, 0, 0, 0, true, 0f, System.currentTimeMillis()));
    }

    private void release(int x, int y) {
        document.input().consumeMouseEvent(
                new CgSystemInput.Mouse.Event(x, y, 0, 0, 0, false, 0f, System.currentTimeMillis()));
    }

    private void wheel(int x, int y, float notches) {
        document.input().consumeMouseEvent(
                new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, notches, -1L));
    }

    /** Physical centre of the vertical scrollbar's thumb — where a user would grab it. */
    /**
     * The thumb's centre in SURFACE pixels, which is what the input entry points take.
     *
     * <p>{@code worldX()} rather than {@code x()}: the box's own offset is PARENT-RELATIVE here,
     * where the old engine's runtime cache was absolute -- and a thumb sits at 0 inside its own
     * scroller, so the ported arithmetic pressed at (4,50) and every drag test failed as though
     * the thumb were not hittable. The world position already has the root transform baked in, so
     * only the HALF-EXTENT is scaled; scaling the origin too multiplies it a second time.</p>
     */
    private int[] thumbCentrePhys(float uiScale) {
        var t = view.verticalScroller().thumb().box();
        return new int[]{
                Math.round(t.worldX() + t.width() / 2f * uiScale),
                Math.round(t.worldY() + t.height() / 2f * uiScale)
        };
    }

    // ── Wheel ───────────────────────────────────────────────────────────────

    /**
     * Direction, which was shipped backwards once already. Wheel deltas reach us already normalised
     * to the top-left-origin convention, so a POSITIVE delta means wheel-down and must increase
     * scrollTop (content moves up, later content appears).
     */
    @Test
    public void wheelDownScrollsContentDown() {
        setUp(2f);
        var c = view.box();
        int x = Math.round((c.x() + 20f) * 2f), y = Math.round((c.y() + 20f) * 2f);

        mouseTo(x, y);
        frame();
        wheel(x, y, 1f);
        // Two frames: mouse input is accumulated and dispatched in endFrame(), which runs AFTER the
        // animation tick within the same frame, so easing only begins on the next one.
        frame();
        frame();

        assertTrue("wheel-down should increase scrollTop, got " + view.scrollTop(),
                view.scrollTop() > 0f);
    }

    @Test
    public void wheelUpScrollsBackToTheStart() {
        setUp(2f);
        var c = view.box();
        int x = Math.round((c.x() + 20f) * 2f), y = Math.round((c.y() + 20f) * 2f);

        view.scrollTo(view.scrollLeft(), 80f);
        mouseTo(x, y);
        frame();
        wheel(x, y, -1f);
        frame();

        assertTrue("wheel-up should decrease scrollTop", view.scrollTop() < 80f);
    }

    /** The wheel must not scroll past the content in either direction. */
    @Test
    public void wheelIsClamped() {
        setUp(2f);
        var c = view.box();
        int x = Math.round((c.x() + 20f) * 2f), y = Math.round((c.y() + 20f) * 2f);
        mouseTo(x, y);
        frame();

        for (int i = 0; i < 50; i++) { wheel(x, y, 1f); frame(); }
        settle();
        assertEquals(view.box().maxScrollTop(), view.scrollTop(), 0.5f);

        for (int i = 0; i < 50; i++) { wheel(x, y, -1f); frame(); }
        settle();
        assertEquals(0f, view.scrollTop(), 0.5f);
    }

    // ── Smooth scrolling ────────────────────────────────────────────────────

    /** The wheel must ease rather than teleport: one notch sets a target, and the rendered offset is
     * still short of it on the very next frame. */
    @Test
    public void wheelEasesTowardTheTargetInsteadOfJumping() {
        setUp(2f);
        var c = view.box();
        int x = Math.round((c.x() + 20f) * 2f), y = Math.round((c.y() + 20f) * 2f);

        mouseTo(x, y);
        frame();
        wheel(x, y, 1f);
        frame();   // dispatches the wheel, setting the target
        frame();   // first frame that actually eases

        float target = view.getTargetScrollTop();
        assertTrue("nothing was scheduled to scroll", target > 0f);
        assertTrue("scroll jumped straight to the target instead of easing"
                        + " (at " + view.scrollTop() + " of " + target + ")",
                view.scrollTop() < target);
        assertTrue("scroll did not move at all", view.scrollTop() > 0f);

        settle();
        assertEquals("smooth scroll never reached its target", target, view.scrollTop(), 0.5f);
    }

    /** scroll-behavior: auto must still be an instant jump — the CSS default, and what a consumer
     * gets back by opting out. */
    @Test
    public void autoBehaviourJumpsImmediately() {
        setUp(2f);
        StyleGroup.importantPipeline(view.getStyle().getGeneralGroup(),
                g -> g.scrollBehavior(ScrollBehavior.AUTO));
        frame();

        view.scrollTo(view.scrollLeft(), 60f);
        assertEquals("scroll-behavior:auto should not animate", 60f, view.scrollTop(), 0.5f);
    }

    /** Dragging the thumb must never ease, or the thumb lags behind the cursor. */
    @Test
    public void draggingTheThumbIsNotSmoothed() {
        setUp(2f);
        int[] c = thumbCentrePhys(2f);
        mouseTo(c[0], c[1]);
        frame();
        press(c[0], c[1]);

        float travel = view.verticalScroller().box().height()
                - view.verticalScroller().thumb().box().height();
        mouseTo(c[0], c[1] + Math.round(travel * 0.25f * 2f));
        frame();

        assertEquals("thumb drag was animated — it must land instantly",
                view.getTargetScrollTop(), view.scrollTop(), 0.5f);
    }

    // ── Dragging ────────────────────────────────────────────────────────────

    @Test
    public void pressOnTheThumbStartsADrag() {
        setUp(2f);
        int[] c = thumbCentrePhys(2f);

        mouseTo(c[0], c[1]);
        frame();
        press(c[0], c[1]);

        var thumb = view.verticalScroller().thumb().box();
        assertTrue("press on the thumb did not start a drag."
                        + " thumb=(" + thumb.x() + "," + thumb.y()
                        + " " + thumb.width() + "x" + thumb.height() + ")"
                        + " pressedPhys=(" + c[0] + "," + c[1] + ")"
                        + " hovered=" + hit(c[0], c[1]),
                document.input().mode(Drag.class) != null);
    }

    @Test
    public void draggingTheThumbScrollsTheContent() {
        setUp(2f);
        int[] c = thumbCentrePhys(2f);

        mouseTo(c[0], c[1]);
        frame();
        press(c[0], c[1]);

        // Drag down by a quarter of the bar's travel.
        float travel = view.verticalScroller().box().height()
                - view.verticalScroller().thumb().box().height();
        mouseTo(c[0], c[1] + Math.round(travel * 0.25f * 2f));
        frame();

        assertTrue("dragging the thumb did not scroll, scrollTop=" + view.scrollTop(),
                view.scrollTop() > 0f);

        release(c[0], c[1]);
        assertFalse(document.input().mode(Drag.class) != null);
    }

    /** The guard that caught the Slider's physical-vs-logical bug. Asserts movement first so it
     * cannot pass vacuously when no drag starts at either scale. */
    @Test
    public void dragResultIsIndependentOfUiScale() {
        float atOne = dragQuarterAtScale(1f);
        float atTwo = dragQuarterAtScale(2f);
        assertTrue("the drag never scrolled, so the comparison below would be vacuous", atOne > 0f);
        assertEquals(atOne, atTwo, 2f);
    }

    private float dragQuarterAtScale(float uiScale) {
        setUp(uiScale);
        int[] c = thumbCentrePhys(uiScale);
        mouseTo(c[0], c[1]);
        frame();
        press(c[0], c[1]);

        float travel = view.verticalScroller().box().height()
                - view.verticalScroller().thumb().box().height();
        mouseTo(c[0], c[1] + Math.round(travel * 0.25f * uiScale));
        frame();
        return view.scrollTop();
    }

    // ── Bar geometry ────────────────────────────────────────────────────────

    /** Thumb length encodes the visible fraction — half the content visible, half-length thumb. */
    @Test
    public void thumbLengthReflectsTheVisibleFraction() {
        setUp(2f);
        Scroller bar = view.verticalScroller();
        float expected = VIEWPORT / (ROWS * ROW_H);
        assertEquals(expected, bar.getVisibleRatio(), 0.02f);
    }

    /** The thumb must stay inside its track at both ends. */
    @Test
    public void thumbStaysInsideTheTrackAtBothExtremes() {
        setUp(2f);
        Scroller bar = view.verticalScroller();

        view.scrollTo(view.scrollLeft(), 0f);
        frame();
        assertTrue(bar.thumb().box().y() >= bar.box().y() - 0.5f);

        view.scrollTo(view.scrollLeft(), view.box().maxScrollTop());
        frame();
        var t = bar.thumb().box();
        var track = bar.box();
        assertTrue("thumb overhangs the track at max scroll",
                t.y() + t.height() <= track.y() + track.height() + 0.5f);
    }

    // ── Both axes at once ───────────────────────────────────────────────────

    /** A view that overflows on BOTH axes, so both bars show. */
    private ScrollerView setUpBothAxes() {
        setUp(2f);
        for (UIElement child : view.children()) {
            if (!child.isScrollExempt()) child.layout(l -> l.width(400));
        }
        frame();
        view.refreshScrollers();
        frame();
        return view;
    }

    /**
     * With both bars showing they must not run into each other in the bottom-right corner — browsers
     * leave an empty square there. Without it the two bars overlap, and with the step buttons enabled
     * the two tail buttons sit on top of one another.
     */
    @Test
    public void bothBarsLeaveTheCornerClear() {
        setUpBothAxes();
        var v = view.verticalScroller().box();
        var h = view.horizontalScroller().box();

        assertTrue("both bars should be visible", v.height() > 0f && h.width() > 0f);

        float vBottom = v.y() + v.height();
        float hTop = h.y();
        assertTrue("vertical bar runs into the horizontal one (bottom " + vBottom + " vs " + hTop + ")",
                vBottom <= hTop + 0.5f);

        float hRight = h.x() + h.width();
        float vLeft = v.x();
        assertTrue("horizontal bar runs into the vertical one",
                hRight <= vLeft + 0.5f);
    }

    /** With only one axis overflowing there is no corner to reserve, so the bar spans fully. */
    @Test
    public void asingleBarSpansTheFullEdge() {
        setUp(2f);   // vertical overflow only
        var v = view.verticalScroller().box();
        assertEquals("a lone vertical bar should span the whole height",
                view.box().height(), v.height(), 1f);
    }

    /** Shift+wheel scrolls horizontally — the universal convention, and the only way to reach a
     * horizontal overflow with a plain vertical wheel. */
    @Test
    public void shiftWheelScrollsHorizontally() {
        setUpBothAxes();
        var c = view.box();
        int x = Math.round((c.x() + 20f) * 2f), y = Math.round((c.y() + 20f) * 2f);

        mouseTo(x, y);
        frame();
        shiftHeld = true;
        wheel(x, y, 1f);
        frame();
        frame();

        assertTrue("shift+wheel should scroll horizontally", view.getTargetScrollLeft() > 0f);
        assertEquals("shift+wheel must not also scroll vertically", 0f, view.getTargetScrollTop(), 0.5f);
    }

    // ── Track clicks ────────────────────────────────────────────────────────

    /**
     * Clicking the groove centres the thumb on the click rather than paging by a screenful, and
     * eases there. Checked by geometry — where the thumb ends up — rather than by the value, so it
     * would catch an off-by-half-a-thumb error that a value assertion would miss.
     */
    @Test
    public void clickingTheTrackCentresTheThumbOnTheClick() {
        setUp(2f);
        Scroller bar = view.verticalScroller();
        var groove = bar.track().box();

        // Three-quarters down the groove.
        // The assertion below compares two boxes that share a parent, so it stays in the box's own
        // parent-relative space. Only the PRESS POINT has to reach surface pixels, and `worldY()`
        // already carries the scale -- so the fraction of the groove takes it and the origin does not.
        float targetLocalY = groove.y() + groove.height() * 0.75f;
        int px = Math.round(groove.worldX() + groove.width() / 2f * uiScale());
        int py = Math.round(groove.worldY() + groove.height() * 0.75f * uiScale());

        mouseTo(px, py);
        frame();
        press(px, py);
        frame();

        assertTrue("a track click should ease, not jump",
                view.scrollTop() < view.getTargetScrollTop());

        settle();
        var thumb = bar.thumb().box();
        float thumbCentre = thumb.y() + thumb.height() / 2f;
        assertEquals("the thumb's centre should land on the click",
                targetLocalY, thumbCentre, 3f);
    }

    /** Clicking within half a thumb of the end pins to the extreme rather than overshooting. */
    @Test
    public void clickingTheEndOfTheTrackPinsToTheExtreme() {
        setUp(2f);
        Scroller bar = view.verticalScroller();
        var groove = bar.track().box();

        int px = Math.round(groove.worldX() + groove.width() / 2f * uiScale());
        int py = Math.round(groove.worldY() + (groove.height() - 1f) * uiScale());

        mouseTo(px, py);
        frame();
        press(px, py);
        settle();

        assertEquals(view.box().maxScrollTop(), view.scrollTop(), 1f);
    }

    // ── Step buttons ────────────────────────────────────────────────────────

    /** Hidden by default (as Ore and every modern desktop UI do), but fully wired — a theme turns
     * them on with CSS alone. */
    @Test
    public void stepButtonsExistAndAreHiddenByDefault() {
        setUp(2f);
        Scroller bar = view.verticalScroller();
        assertNotNull(bar.head());
        assertNotNull(bar.tail());
        assertNull("head button should be display:none by default -- and a hidden node has NO"
                + " box at all here, which is a stronger statement than a zero-height one",
                bar.head().box());
        assertNull(bar.tail().box());
    }

    /** A click moves the view by about one line, and repeated clicks accumulate — they apply to the
     * scroll TARGET, so a second click mid-animation adds to the first rather than restarting from
     * wherever the ease happened to be. */
    @Test
    public void stepButtonsNudgeByOneLineAndAccumulate() {
        setUp(2f);
        Scroller bar = view.verticalScroller();

        pressTarget(bar.tail());
        float afterOne = view.getTargetScrollTop();
        assertTrue("a step should move the view", afterOne > 0f);
        assertEquals("one click should be about one line", 80f, afterOne, 4f);

        pressTarget(bar.tail());
        assertEquals("a second click should add to the first, not restart",
                afterOne * 2f, view.getTargetScrollTop(), 2f);

        pressTarget(bar.head());
        assertEquals(afterOne, view.getTargetScrollTop(), 2f);
    }

    /**
     * A click steps by roughly one line, not by a slice of the content — so it feels the same on a
     * short list and a huge one, which is what browser arrows do. A fixed fraction would make the
     * jump grow with the content.
     */
    @Test
    public void stepIsOneLineRegardlessOfContentLength() {
        setUp(2f);
        float shortStepPx = view.verticalScroller().getStepFraction() * view.box().scrollHeight();

        // Ten times the content.
        for (int i = 0; i < ROWS * 9; i++) {
            view.append(new UIElement().layout(l -> l.width(120).height(ROW_H)));
        }
        frame();
        view.refreshScrollers();
        frame();
        float longStepPx = view.verticalScroller().getStepFraction() * view.box().scrollHeight();

        assertEquals("a step should cover the same distance regardless of content length",
                shortStepPx, longStepPx, 1f);
    }

    /**
     * Holding an arrow keeps scrolling, the way a browser's does — a short delay, then a steady
     * stream of small steps that reads as continuous motion once eased. A single click must stay a
     * single step, which is what the delay buys.
     */
    @Test
    public void holdingAStepButtonKeepsScrolling() {
        setUp(2f);
        Scroller bar = view.verticalScroller();

        mouseHeld = true;
        pressTarget(bar.tail());
        float afterClick = view.getTargetScrollTop();

        // Inside the repeat delay: still exactly one step.
        for (int i = 0; i < 10; i++) frame();   // 0.16s < 0.3s delay
        assertEquals("repeat started before the delay elapsed — a click would not be a single step",
                afterClick, view.getTargetScrollTop(), 0.5f);

        // Past the delay: it keeps going.
        for (int i = 0; i < 40; i++) frame();
        float whileHeld = view.getTargetScrollTop();
        assertTrue("holding the button did not keep scrolling", whileHeld > afterClick + 1f);

        // Release: it stops, even though the release happened nowhere near the button.
        mouseHeld = false;
        shiftHeld = false;
        frame();
        float atRelease = view.getTargetScrollTop();
        for (int i = 0; i < 40; i++) frame();
        assertEquals("repeat kept running after release", atRelease, view.getTargetScrollTop(), 0.5f);
    }

    /** Arrow clicks ease; only dragging lands instantly. */
    @Test
    public void stepButtonsAnimateWhileDraggingDoesNot() {
        setUp(2f);
        Scroller bar = view.verticalScroller();

        pressTarget(bar.tail());
        assertTrue("a step button should schedule a scroll", view.getTargetScrollTop() > 0f);
        assertTrue("a step button should ease rather than jump",
                view.scrollTop() < view.getTargetScrollTop());

        settle();
        assertEquals(view.getTargetScrollTop(), view.scrollTop(), 0.5f);
    }

    /** Showing the buttons must shorten the groove, not overlap it — otherwise the thumb's travel
     * would be measured against the whole bar and overshoot. */
    @Test
    public void showingButtonsShrinksTheTrack() {
        setUp(2f);
        Scroller bar = view.verticalScroller();
        float trackBefore = bar.track().box().height();

        document.styleEngine().addStylesheet(StyleSheet.parse(
                "scroller::part(head), scroller::part(tail) { display: flex; height: 12px; }"));
        frame();

        assertTrue("head button did not become visible",
                heightOf(bar.head()) > 0f);
        assertTrue("groove should shrink to make room for the buttons",
                bar.track().box().height() < trackBefore);
    }

    /** Dispatches a press directly at an element, bypassing coordinates — the buttons are hidden by
     * default so there is no on-screen position to click. */
    private void pressTarget(UIElement target) {
        document.input().send(target,
                new com.crystalgui.ui.event.MouseEvent.Down(
                        target, new com.crystalgui.core.data.ReadOnlyVec2f(new org.joml.Vector2f()), 0, 1));
    }

    /** Bars hide when everything fits (overflow: auto), which is the whole difference from `scroll`. */
    @Test
    public void barsHideWhenContentFits() {
        setUp(2f);
        view.removeAll();
        view.append(new UIElement().layout(l -> l.width(120).height(20)));
        frame();
        view.refreshScrollers();
        frame();

        assertEquals(0f, view.box().maxScrollTop(), 0.5f);
        assertNull("bar should be display:none when content fits, and a hidden node has no box",
                view.verticalScroller().box());
    }

    // ── Horizontal-only views ───────────────────────────────────────────────

    /** A row of children wider than the view, with nothing to scroll vertically. */
    private ScrollerView horizontalOnly() {
        view = new ScrollerView();
        view.layout(l -> l.width(100).height(40).flexDirection(FlexDirection.ROW));
        for (int i = 0; i < ROWS; i++) {
            view.append(new UIElement().layout(l -> l.width(60).height(20)));
        }
        UIElement root = new UIElement().layout(l -> l.width(400).height(300));
        root.append(view);

        document.append(root);
        document.styles().setZoom(2f, 1f);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);

        frame();
        view.refreshScrollers();
        frame();
        return view;
    }

    /**
     * On a view that can only move sideways, a plain wheel drives that axis.
     *
     * <p>Without this a tab strip or toolbar just eats the wheel and looks broken — you'd have to
     * know to hold shift, on a widget with no vertical axis at all.</p>
     */
    @Test
    public void aPlainWheelScrollsAHorizontalOnlyView() {
        horizontalOnly();
        assertEquals("precondition: nothing to scroll vertically", 0f, view.box().maxScrollTop(), 0.5f);
        assertTrue("precondition: something to scroll horizontally", view.box().maxScrollLeft() > 0f);

        wheel(20, 20, 1f);          // no shift held
        settle();

        assertTrue("a plain wheel must pan a horizontal-only view",
                view.scrollLeft() > 0f);
    }

    /** ...but a view that CAN scroll vertically still treats the plain wheel as vertical. */
    @Test
    public void aPlainWheelStaysVerticalWhenThereIsAVerticalAxis() {
        setUp(2f);
        wheel(20, 20, 1f);
        settle();

        assertTrue(view.scrollTop() > 0f);
        assertEquals("the horizontal axis must not move", 0f, view.scrollLeft(), 0.5f);
    }

    // ── Hiding the bars without disabling scrolling ─────────────────────────

    /**
     * {@code setScrollbarsVisible(false)} hides the chrome but leaves the view scrollable — which
     * {@code overflow: hidden} does not, and which CSS cannot express because the bars' display is
     * written at IMPORTANT origin. TabView's strip relies on it: the bars are absolutely positioned,
     * so on a strip barely taller than one tab the horizontal bar sits on top of the tabs.
     */
    @Test
    public void hiddenScrollbarsStillScroll() {
        setUp(2f);
        view.setScrollbarsVisible(false);
        frame();
        view.refreshScrollers();
        frame();

        assertNull("the bar must be gone", view.verticalScroller().box());

        wheel(20, 20, 1f);
        settle();

        assertTrue("hiding the bars must not disable scrolling", view.scrollTop() > 0f);
    }
}
