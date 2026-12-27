package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.scroll.OverflowAnchor;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * CSS scroll anchoring (css-scroll-anchoring-1): a scroll container scrolled away from its top keeps the first thing
 * in view where it is when content before it changes size, by scrolling the same amount.
 *
 * <p>The anchor is chosen before a layout, from the positions on screen, and compared after it. A change to the size,
 * margin, padding, inset or transform of the anchor or anything between it and the container is left alone, as the
 * spec's suppression triggers say. A virtualised view, one that states its own scroll extent, is never adjusted.</p>
 */
final class ScrollAnchoring {

    private ScrollAnchoring() {
    }

    private static final List<StyleProperty<?>> SUPPRESSING = List.of(
            LayoutProperties.LEFT, LayoutProperties.TOP, LayoutProperties.RIGHT, LayoutProperties.BOTTOM,
            LayoutProperties.MARGIN_LEFT, LayoutProperties.MARGIN_TOP, LayoutProperties.MARGIN_RIGHT,
            LayoutProperties.MARGIN_BOTTOM, LayoutProperties.PADDING_LEFT, LayoutProperties.PADDING_TOP,
            LayoutProperties.PADDING_RIGHT, LayoutProperties.PADDING_BOTTOM, LayoutProperties.WIDTH,
            LayoutProperties.HEIGHT, LayoutProperties.MIN_WIDTH, LayoutProperties.MIN_HEIGHT,
            LayoutProperties.MAX_WIDTH, LayoutProperties.MAX_HEIGHT, LayoutProperties.POSITION,
            StylePropertyRegistry.TRANSFORM);

    /** Chooses an anchor for {@code scroller}, if it has scrolled since it last had one. */
    static void select(Box scroller) {
        UIElement node = scroller.node;
        float left = node.scrollLeft(), top = node.scrollTop();
        if (top <= 0f && left <= 0f
                || node.computedStyle().get(StylePropertyRegistry.OVERFLOW_ANCHOR) == OverflowAnchor.NONE
                || node.scrollExtent(false) >= 0f || node.scrollExtent(true) >= 0f) {
            if (node.scrolled()) node.scrollState().anchor = null;
            return;
        }
        ScrollState state = node.scrollState();
        if (state.anchor != null && state.anchor.box() != null && state.anchorScrollLeft == left
                && state.anchorScrollTop == top) {
            return;
        }
        state.anchor = priority(scroller);
        if (state.anchor == null) {
            for (UIElement child : node.composedChildren()) {
                state.anchor = examine(scroller, child, 0f, 0f);
                if (state.anchor != null) break;
            }
        }
        if (state.anchor != null) record(scroller, state, state.anchor.box());
    }

    /** After a layout: scrolls by however far the anchor moved within the content. */
    static void hold(Box scroller) {
        UIElement node = scroller.node;
        if (!node.scrolled()) return;
        ScrollState state = node.scrollState();
        UIElement anchor = state.anchor;
        if (anchor == null) return;
        Box box = anchor.box();
        if (box == null) {
            state.anchor = null;
            return;
        }
        float dx = offset(scroller, box, true) - state.anchorX, dy = offset(scroller, box, false) - state.anchorY;
        if ((Math.abs(dx) > 0.01f || Math.abs(dy) > 0.01f) && !suppressed(scroller, state, box)) {
            float left = node.scrollLeft(), top = node.scrollTop();
            scroller.setScroll(left + dx / scroller.zoom(), top + dy / scroller.zoom());
            state.shift(node.scrollLeft() - left, node.scrollTop() - top);
        }
        record(scroller, state, box);
    }

    private static void record(Box scroller, ScrollState state, Box anchor) {
        state.anchorX = offset(scroller, anchor, true);
        state.anchorY = offset(scroller, anchor, false);
        state.anchorScrollLeft = scroller.node.scrollLeft();
        state.anchorScrollTop = scroller.node.scrollTop();
        state.anchorPath.clear();
        for (Box at = anchor; at != null && at != scroller; at = at.host()) {
            state.anchorPath.add(at.node.computedStyle());
        }
    }

    private static boolean suppressed(Box scroller, ScrollState state, Box anchor) {
        int i = 0;
        for (Box at = anchor; at != null && at != scroller; at = at.host(), i++) {
            if (i >= state.anchorPath.size()) return true;
            ComputedStyle was = state.anchorPath.get(i), now = at.node.computedStyle();
            if (was == now) continue;
            for (StyleProperty<?> property : SUPPRESSING) {
                if (!Objects.equals(was.get(property), now.get(property))) return true;
            }
        }
        return i != state.anchorPath.size();
    }

    /** The focused element, when it is in view: a field being typed in is what the player is looking at. */
    private static @Nullable UIElement priority(Box scroller) {
        UIDocument document = scroller.node.document();
        UIElement focused = document == null ? null : document.focus().focused();
        if (focused == null || focused.box() == null || focused == scroller.node) return null;
        for (Box at = focused.box().host(); at != null; at = at.host()) {
            if (at == scroller) return visibility(scroller, focused.box()) > 0 ? focused : null;
            if (at.node.computedStyle().get(StylePropertyRegistry.OVERFLOW_ANCHOR) == OverflowAnchor.NONE) return null;
        }
        return null;
    }

    /** {@code hostX} and {@code hostY}: where its host is, as {@link #offset} has it, less what the host scrolled. */
    private static @Nullable UIElement examine(Box scroller, UIElement node, float hostX, float hostY) {
        Box box = node.box();
        // Most of a long page is above the view or below it, which asks nothing of anybody's style
        boolean along = box != null && box.host() == box.naturalHost;
        float x = along ? hostX + box.x : 0f, y = along ? hostY + box.y : 0f;
        if (along && (y + box.height <= scroller.node.scrollTop() * scroller.zoom()
                || y >= scroller.node.scrollTop() * scroller.zoom() + scroller.height)) return null;
        if (box == null || box.fixedIn != null || node.isScrollExempt()
                || node.computedStyle().get(StylePropertyRegistry.OVERFLOW_ANCHOR) == OverflowAnchor.NONE) {
            return null;
        }
        int seen = visibility(scroller, box);
        if (seen == 0) return null;
        if (seen == 1) {
            if (!along) {
                x = offset(scroller, box, true);
                y = offset(scroller, box, false);
            }
            if (box.isScrollContainer()) {
                x -= node.scrollLeft() * box.zoom();
                y -= node.scrollTop() * box.zoom();
            }
            for (UIElement child : node.composedChildren()) {
                UIElement found = examine(scroller, child, x, y);
                if (found != null) return found;
            }
        }
        return node;
    }

    /** 0 outside the view, 1 partly in it, 2 wholly in it. */
    private static int visibility(Box scroller, Box box) {
        float zoom = scroller.zoom();
        float x0 = offset(scroller, box, true) - scroller.node.scrollLeft() * zoom;
        float y0 = offset(scroller, box, false) - scroller.node.scrollTop() * zoom;
        float left = scroller.border.left + ScrollSnap.padding(scroller, true, false) * zoom;
        float top = scroller.border.top + ScrollSnap.padding(scroller, false, false) * zoom;
        float right = left + ScrollSnap.viewWidth(scroller) * zoom, bottom = top + ScrollSnap.viewHeight(scroller) * zoom;
        float x1 = x0 + box.width, y1 = y0 + box.height;
        if (x1 <= left || y1 <= top || x0 >= right || y0 >= bottom) return 0;
        return x0 >= left && y0 >= top && x1 <= right && y1 <= bottom ? 2 : 1;
    }

    /** Where {@code box} is in the scroller's content, from the layout alone, in device pixels. */
    private static float offset(Box scroller, Box box, boolean across) {
        float at = 0f;
        for (Box each = box; each != null && each != scroller; each = each.host()) {
            at += across ? each.x : each.y;
            if (each != box && each.isScrollContainer()) {
                at -= (across ? each.node.scrollLeft() : each.node.scrollTop()) * each.zoom();
            }
        }
        return at;
    }
}
