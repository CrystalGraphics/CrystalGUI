package com.crystalgui.ui.box;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ScrollBehavior;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What one element's scrolling remembers between frames: where a smooth scroll is heading, and the snap areas it rests
 * on. A smooth scroll eases in and out, and one sent on before it arrives keeps its speed, as Chromium's does across
 * wheel notches. An element makes one the first time it scrolls; callers use {@link UIElement#scrollTo} and
 * {@link UIElement#scrollBy}.
 */
public final class ScrollState {

    private final UIElement of;

    private @Nullable AnimatedValue motion;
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
        return moving() ? motion.target(0) : of.scrollLeft();
    }

    /** @see #aimLeft */
    public float aimTop() {
        return moving() ? motion.target(1) : of.scrollTop();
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
        move(box, to[0], to[1], relative);
    }

    /** To an offset already decided, as the style's {@code scroll-behavior} says. */
    void move(Box box, float left, float top) {
        move(box, left, top, false);
    }

    /**
     * How long a notch takes when it leaves {@code left} and {@code top} still to go: the further behind the wheel, the
     * quicker, to half the time, and never longer than its speed needs, or it would overshoot and come back.
     * Chromium's {@code ScrollOffsetAnimationCurve}, {@code kInverseDelta} (BSD-3-Clause, {@code THIRD-PARTY.md}).
     */
    private float notchDuration(float full, float left, float top) {
        boolean across = Math.abs(left) > Math.abs(top);
        float far = across ? left : top;
        float behind = Math.max(0f, Math.min(1f, (Math.abs(far) - 120f) / 360f));
        float duration = full * (1f - 0.5f * behind);
        float speed = moving() ? motion.velocity(across ? 0 : 1) : 0f;
        return speed * far > 0f ? Math.min(duration, far / speed * 2.5f) : duration;
    }

    private void move(Box box, float left, float top, boolean notch) {
        left = Math.max(box.minScrollLeft(), Math.min(box.maxScrollLeft(), left));
        top = Math.max(0f, Math.min(box.maxScrollTop(), top));
        if (moving() && left == aimLeft() && top == aimTop()) return;
        UIDocument document = of.document();
        if (document == null || of.computedStyle().get(StylePropertyRegistry.SCROLL_BEHAVIOR) != ScrollBehavior.SMOOTH) {
            stop();
            box.setScroll(left, top);
            return;
        }
        if (!moving()) {
            if (left == of.scrollLeft() && top == of.scrollTop()) return;
            wroteLeft = of.scrollLeft();
            wroteTop = of.scrollTop();
            motion = new AnimatedValue(of, this::step, wroteLeft, wroteTop).threshold(0.5f);
        }
        float duration = Math.max(0.01f, of.computedStyle().get(StylePropertyRegistry.SCROLL_DURATION));
        if (notch) duration = notchDuration(duration, left - of.scrollLeft(), top - of.scrollTop());
        motion.animateTo(duration, CgEasings.EASE_IN_OUT, left, top);
    }

    /** The content moved under a running scroll, which carries on over the same distance. */
    void shift(float left, float top) {
        if (motion != null) motion.shift(left, top);
        wroteLeft += left;
        wroteTop += top;
    }

    private void step(AnimatedValue at) {
        Box box = of.box();
        if (box == null) return;
        // Something else moved it: that takes over
        if (of.scrollLeft() != wroteLeft || of.scrollTop() != wroteTop) {
            at.stop();
            return;
        }
        box.setScroll(at.value(0), at.value(1));
        wroteLeft = of.scrollLeft();
        wroteTop = of.scrollTop();
    }

    private void stop() {
        if (motion != null) motion.stop();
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
