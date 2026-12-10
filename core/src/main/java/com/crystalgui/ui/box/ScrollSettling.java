package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.scroll.ScrollInitialTarget;
import com.crystalgui.style.property.visual.scroll.ScrollSnapAlign;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What scroll containers do about a layout: choose what to hold still before it, and after it keep that still, stay
 * on their snap points and start at their {@code scroll-initial-target}. Free in a document with no scroll container.
 */
final class ScrollSettling {

    private final Set<Box> containers = new LinkedHashSet<>();
    private final Set<Box> targets = new LinkedHashSet<>();

    /** Notes what {@code box}'s style asks, as it is applied. */
    void styled(Box box, ComputedStyle style) {
        if (style.get(StylePropertyRegistry.OVERFLOW_X).isScrollContainer()
                || style.get(StylePropertyRegistry.OVERFLOW_Y).isScrollContainer()) {
            containers.add(box);
        } else {
            containers.remove(box);
        }
        if (style.get(StylePropertyRegistry.SCROLL_INITIAL_TARGET) == ScrollInitialTarget.NEAREST) targets.add(box);
        else targets.remove(box);
    }

    /** Forgets a box that is gone. */
    void removed(Box box) {
        containers.remove(box);
        targets.remove(box);
    }

    void beforeLayout() {
        for (Box box : containers) {
            if (box.node.box() == box) ScrollAnchoring.select(box);
        }
    }

    void afterLayout() {
        for (Box target : targets) {
            if (target.node.box() == target) start(target);
        }
        for (Box box : containers) {
            if (box.node.box() != box) continue;
            ScrollAnchoring.hold(box);
            // After anchoring: a snapped container follows its snap areas, whatever else moved
            ScrollSnap.resnap(box);
        }
    }

    /** Scrolls the container round {@code target} to it, once, if nothing has scrolled it. */
    private void start(Box target) {
        Box scroller = target.host();
        while (scroller != null && !scroller.isScrollContainer()) scroller = scroller.host();
        if (scroller == null) return;
        ScrollState state = scroller.node.scrollState();
        if (state.placed || scroller.node.scrollLeft() != 0f || scroller.node.scrollTop() != 0f) return;
        if (scroller.maxScrollLeft() <= 0f && scroller.maxScrollTop() <= 0f) return;
        state.placed = true;
        scroller.tree().composeIfDirty();
        ScrollSnapAlign align = target.node.computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_ALIGN);
        float[] across = ScrollSnap.span(scroller, target, true), down = ScrollSnap.span(scroller, target, false);
        float width = ScrollSnap.viewWidth(scroller), height = ScrollSnap.viewHeight(scroller);
        scroller.setScroll(place(align.inline(), across, width), place(align.block(), down, height));
    }

    private static float place(ScrollSnapAlign.Edge edge, float[] span, float view) {
        return edge == ScrollSnapAlign.Edge.CENTER ? (span[0] + span[1] - view) / 2f
                : edge == ScrollSnapAlign.Edge.END ? span[1] - view : span[0];
    }
}
