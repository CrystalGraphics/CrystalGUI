package com.crystalgui.ui.box;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ScrollBehavior;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.FrameScheduler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What one element's scrolling remembers between frames: where a smooth scroll is heading, and the snap areas it rests
 * on. An element makes one the first time it scrolls; callers use {@link UIElement#scrollTo} and
 * {@link UIElement#scrollBy}.
 */
public final class ScrollState {

    private final UIElement of;

    private @Nullable FrameScheduler.Timeline motion;
    private float fromLeft, fromTop, aimLeft, aimTop;
    /** What the running scroll last wrote: a different offset means something else has taken over. */
    private float wroteLeft, wroteTop;

    /** A thumb is being dragged: nothing may pull the offset from under it. */
    boolean held;

    /** The elements this rests on, and the offset it was at when it did. @see ScrollSnap */
    @Nullable
    UIElement snappedAcross, snappedDown;
    float snappedLeft, snappedTop;

    /** What scroll anchoring holds still, where it was in the content, and the offset it was chosen at. */
    @Nullable
    UIElement anchor;
    float anchorX, anchorY, anchorScrollLeft, anchorScrollTop;
    final List<ComputedStyle> anchorPath = new ArrayList<>();

    /** Whether {@code scroll-initial-target} has had its one say, or a scroll has taken it away. */
    boolean placed;

    /** Whether the elements this scroller rests on, across and down, include {@code element}. */
    public boolean restsOnAcross(UIElement element) {
        return snappedAcross == element;
    }

    public boolean restsOnDown(UIElement element) {
        return snappedDown == element;
    }

    public ScrollState(UIElement of) {
        this.of = of;
    }

    /** Whether a smooth scroll is still running. */
    public boolean moving() {
        return motion != null && motion.isRunning();
    }

    /** Where the scroll is heading, which is where it is when nothing is easing. */
    public float aimLeft() {
        return moving() ? aimLeft : of.scrollLeft();
    }

    /** @see #aimLeft */
    public float aimTop() {
        return moving() ? aimTop : of.scrollTop();
    }

    /**
     * Scrolls to an offset, snapped and eased as the element's style asks. {@code relative} for a wheel notch, an arrow
     * or a page, which snaps onward from where it was heading and stops at a {@code scroll-snap-stop: always} on the way.
     */
    public void scroll(float left, float top, boolean relative) {
        Box box = of.box();
        if (box == null) return;
        placed = true;
        float[] to = {left, top};
        ScrollSnap.snap(box, aimLeft(), aimTop(), to, relative);
        move(box, to[0], to[1]);
    }

    /** To an offset already decided, as the style's {@code scroll-behavior} says. */
    void move(Box box, float left, float top) {
        left = Math.max(0f, Math.min(box.maxScrollLeft(), left));
        top = Math.max(0f, Math.min(box.maxScrollTop(), top));
        if (moving() && left == aimLeft && top == aimTop) return;
        stop();
        UIDocument document = of.document();
        if (document == null || of.computedStyle().get(StylePropertyRegistry.SCROLL_BEHAVIOR) != ScrollBehavior.SMOOTH) {
            box.setScroll(left, top);
            return;
        }
        fromLeft = of.scrollLeft();
        fromTop = of.scrollTop();
        if (left == fromLeft && top == fromTop) return;
        aimLeft = left;
        aimTop = top;
        wroteLeft = fromLeft;
        wroteTop = fromTop;
        float duration = Math.max(0.01f, of.computedStyle().get(StylePropertyRegistry.SCROLL_DURATION));
        motion = document.scheduler().start(duration, CgEasings.LINEAR, this::step, null);
    }

    /** The content moved under a running scroll, which carries on over the same distance. */
    void shift(float left, float top) {
        fromLeft += left;
        fromTop += top;
        aimLeft += left;
        aimTop += top;
        wroteLeft += left;
        wroteTop += top;
    }

    private void step(float t) {
        Box box = of.box();
        if (box == null) return;
        if (of.scrollLeft() != wroteLeft || of.scrollTop() != wroteTop) {
            stop();
            return;
        }
        box.setScroll(fromLeft + (aimLeft - fromLeft) * t, fromTop + (aimTop - fromTop) * t);
        wroteLeft = of.scrollLeft();
        wroteTop = of.scrollTop();
    }

    private void stop() {
        if (motion != null) motion.cancel();
        motion = null;
    }

    /** A scrollbar's thumb was taken or let go; letting go snaps from where it was left. */
    public void hold(boolean held) {
        if (this.held == held) return;
        this.held = held;
        placed = true;
        if (held) stop();
        else scroll(of.scrollLeft(), of.scrollTop(), false);
    }
}
