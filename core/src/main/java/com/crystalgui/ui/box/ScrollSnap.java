package com.crystalgui.ui.box;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.scroll.ScrollSnapAlign;
import com.crystalgui.style.property.visual.scroll.ScrollSnapStop;
import com.crystalgui.style.property.visual.scroll.ScrollSnapType;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.geometry.FloatRect;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import org.joml.Vector2f;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS scroll snapping (css-scroll-snap-1): where a scroll that aims at one offset should end, and keeping a snapped
 * container on the same elements when the layout moves them.
 *
 * <pre>
 * float[] target = {left, top};
 * ScrollSnap.snap(scroller.box(), scroller.scrollLeft(), scroller.scrollTop(), target, false);
 * </pre>
 *
 * <p>A {@code relative} scroll, a wheel notch or a page, only stops on points the way it goes, so a notch shorter than a
 * card still moves a card, and it cannot pass a {@code scroll-snap-stop: always}. Any other goes to the nearest point.
 * It does nothing for a container without {@code scroll-snap-type}.</p>
 */
public final class ScrollSnap {

    private ScrollSnap() {
    }

    /** One element's points: an offset each way, NaN where it has none, and the offsets it covers when it is larger. */
    private record Area(UIElement node, float x, float y, float coverX0, float coverX1, float coverY0, float coverY1,
                        boolean always) {

        float point(boolean across) {
            return across ? x : y;
        }

        boolean covers(boolean across, float offset) {
            return across ? offset >= coverX0 && offset <= coverX1 : offset >= coverY0 && offset <= coverY1;
        }
    }

    /** Moves {@code target}, {@code {left, top}}, onto a snap point; {@code from} is where the scroll starts. */
    public static void snap(Box scroller, float fromLeft, float fromTop, float[] target, boolean relative) {
        ScrollSnapType type = scroller.node().computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_TYPE);
        if (!type.x() && !type.y()) return;
        List<Area> areas = areas(scroller);
        float[] aimed = {clamp(target[0], scroller.minScrollLeft(), scroller.maxScrollLeft()), clamp(target[1], 0f, scroller.maxScrollTop())};
        float viewX = viewWidth(scroller), viewY = viewHeight(scroller);
        Area across = null, down = null;
        if (type.pair()) {
            Area both = pair(areas, fromLeft, fromTop, aimed, relative, type.mandatory(), viewX, viewY);
            if (both != null) {
                across = down = both;
                if (!Float.isNaN(both.x)) target[0] = both.x;
                if (!Float.isNaN(both.y)) target[1] = both.y;
            }
        } else {
            if (type.x()) {
                across = choose(areas, true, fromLeft, aimed[0], relative, type.mandatory(), viewX);
                if (across != null) target[0] = across.covers(true, aimed[0]) ? aimed[0] : across.x;
            }
            if (type.y()) {
                down = choose(areas, false, fromTop, aimed[1], relative, type.mandatory(), viewY);
                if (down != null) target[1] = down.covers(false, aimed[1]) ? aimed[1] : down.y;
            }
        }
        rest(scroller, across, down, clamp(target[0], scroller.minScrollLeft(), scroller.maxScrollLeft()), clamp(target[1], 0f, scroller.maxScrollTop()));
    }

    /**
     * After a layout: back onto the elements it rested on, wherever they are now, and for a {@code mandatory} container
     * that rested on none, onto the nearest point.
     */
    static void resnap(Box scroller) {
        UIElement node = scroller.node();
        ScrollSnapType type = node.computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_TYPE);
        if (!type.x() && !type.y()) return;
        ScrollState state = node.scrollState();
        if (state.held || state.moving()) return;
        List<Area> areas = areas(scroller);
        float left = node.scrollLeft(), top = node.scrollTop();
        // Anything else that moved it since, a drag or a reveal, is not undone
        boolean rested = Math.abs(left - state.snappedLeft) < 0.5f && Math.abs(top - state.snappedTop) < 0.5f;
        Area across = !type.x() ? null : again(areas, true, rested ? state.snappedAcross : null, left,
                type.mandatory(), viewWidth(scroller));
        Area down = !type.y() ? null : again(areas, false, rested ? state.snappedDown : null, top,
                type.mandatory(), viewHeight(scroller));
        float newLeft = across == null || across.covers(true, left) ? left : across.x;
        float newTop = down == null || down.covers(false, top) ? top : down.y;
        // Following the same element is instant; going to another one is a scroll like any other
        boolean another = rested && (other(state.snappedAcross, across) || other(state.snappedDown, down));
        if (another && (newLeft != left || newTop != top)) {
            state.move(scroller, newLeft, newTop);
            rest(scroller, across, down, state.aimLeft(), state.aimTop());
            return;
        }
        if (newLeft != left || newTop != top) scroller.setScroll(newLeft, newTop);
        rest(scroller, across, down, node.scrollLeft(), node.scrollTop());
    }

    private static boolean other(@Nullable UIElement was, @Nullable Area now) {
        return was != null && now != null && now.node != was;
    }

    private static void rest(Box scroller, @Nullable Area across, @Nullable Area down, float left, float top) {
        ScrollState state = scroller.node().scrollState();
        state.snappedAcross = across == null ? null : across.node;
        state.snappedDown = down == null ? null : down.node;
        state.snappedLeft = left;
        state.snappedTop = top;
    }

    private static @Nullable Area again(List<Area> areas, boolean across, @Nullable UIElement was, float offset,
                                        boolean mandatory, float view) {
        if (was != null) {
            for (Area area : areas) {
                if (area.node == was && !Float.isNaN(area.point(across))) return area;
            }
        }
        return mandatory ? choose(areas, across, offset, offset, false, true, view) : null;
    }

    private static @Nullable Area choose(List<Area> areas, boolean across, float from, float aimed, boolean relative,
                                         boolean mandatory, float view) {
        float way = !relative || Math.abs(aimed - from) < 0.5f ? 0f : Math.signum(aimed - from);
        if (way != 0f) {
            Area stop = null;
            for (Area area : areas) {
                float point = area.point(across);
                if (!area.always || Float.isNaN(point) || (point - from) * way <= 0.5f || (aimed - point) * way < 0f) continue;
                if (stop == null || (stop.point(across) - point) * way > 0f) stop = area;
            }
            if (stop != null) return stop;
        }
        Area ahead = null, nearest = null;
        for (Area area : areas) {
            float point = area.point(across);
            if (Float.isNaN(point)) continue;
            // Anywhere inside an area larger than the view is a place to rest
            if (area.covers(across, aimed)) return area;
            if (nearest == null || Math.abs(point - aimed) < Math.abs(nearest.point(across) - aimed)) nearest = area;
            if (way != 0f && (point - from) * way > 0.5f
                    && (ahead == null || Math.abs(point - aimed) < Math.abs(ahead.point(across) - aimed))) {
                ahead = area;
            }
        }
        Area found = ahead != null ? ahead : nearest;
        // Proximity lets go of a scroll that lands more than a third of the view from every point
        return found == null || mandatory || Math.abs(found.point(across) - aimed) <= view / 3f ? found : null;
    }

    /** {@code pair}: both ways at once, onto one element. */
    private static @Nullable Area pair(List<Area> areas, float fromLeft, float fromTop, float[] aimed, boolean relative,
                                       boolean mandatory, float viewX, float viewY) {
        float dx = relative ? aimed[0] - fromLeft : 0f, dy = relative ? aimed[1] - fromTop : 0f;
        Area ahead = null, nearest = null;
        float aheadAway = Float.MAX_VALUE, nearestAway = Float.MAX_VALUE;
        for (Area area : areas) {
            float x = Float.isNaN(area.x) ? aimed[0] : area.x, y = Float.isNaN(area.y) ? aimed[1] : area.y;
            float away = (x - aimed[0]) * (x - aimed[0]) + (y - aimed[1]) * (y - aimed[1]);
            if (away < nearestAway) {
                nearest = area;
                nearestAway = away;
            }
            if ((x - fromLeft) * dx + (y - fromTop) * dy > 0.5f && away < aheadAway) {
                ahead = area;
                aheadAway = away;
            }
        }
        Area found = ahead != null ? ahead : nearest;
        if (found == null || mandatory) return found;
        return (Float.isNaN(found.x) || Math.abs(found.x - aimed[0]) <= viewX / 3f)
                && (Float.isNaN(found.y) || Math.abs(found.y - aimed[1]) <= viewY / 3f) ? found : null;
    }

    private static List<Area> areas(Box scroller) {
        scroller.tree().composeIfDirty();
        List<Area> areas = new ArrayList<>();
        for (UIElement child : scroller.node().composedChildren()) collect(scroller, child, areas);
        return areas;
    }

    private static void collect(Box scroller, UIElement node, List<Area> out) {
        Box box = node.box();
        if (box == null || box.fixedIn != null) return;
        ScrollSnapAlign align = node.computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_ALIGN);
        if (align.block() != ScrollSnapAlign.Edge.NONE || align.inline() != ScrollSnapAlign.Edge.NONE) {
            out.add(area(scroller, box, align));
        }
        // A scroller inside has its own points
        if (!box.isScrollContainer()) {
            for (UIElement child : node.composedChildren()) collect(scroller, child, out);
        }
    }

    private static Area area(Box scroller, Box box, ScrollSnapAlign align) {
        float[] across = span(scroller, box, true), down = span(scroller, box, false);
        float viewX = viewWidth(scroller), viewY = viewHeight(scroller);
        float maxX = scroller.maxScrollLeft(), maxY = scroller.maxScrollTop();
        boolean wide = across[1] - across[0] > viewX, tall = down[1] - down[0] > viewY;
        return new Area(box.node(),
                align.inline() == ScrollSnapAlign.Edge.NONE ? Float.NaN : clamp(at(align.inline(), across, viewX), scroller.minScrollLeft(), maxX),
                align.block() == ScrollSnapAlign.Edge.NONE ? Float.NaN : clamp(at(align.block(), down, viewY), 0f, maxY),
                wide ? across[0] : Float.NaN, wide ? across[1] - viewX : Float.NaN,
                tall ? down[0] : Float.NaN, tall ? down[1] - viewY : Float.NaN,
                box.node().computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_STOP) == ScrollSnapStop.ALWAYS);
    }

    /** The offset that brings {@code target} into {@code scroller}'s view as its {@code scroll-snap-align} says. */
    public static float[] offsetOf(Box scroller, Box target) {
        scroller.tree().composeIfDirty();
        ScrollSnapAlign align = target.node().computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_ALIGN);
        ScrollSnapAlign.Edge across = align.inline() == ScrollSnapAlign.Edge.NONE ? ScrollSnapAlign.Edge.START : align.inline();
        ScrollSnapAlign.Edge down = align.block() == ScrollSnapAlign.Edge.NONE ? ScrollSnapAlign.Edge.START : align.block();
        return new float[] {
                clamp(at(across, span(scroller, target, true), viewWidth(scroller)), scroller.minScrollLeft(), scroller.maxScrollLeft()),
                clamp(at(down, span(scroller, target, false), viewHeight(scroller)), 0f, scroller.maxScrollTop())};
    }

    private static float at(ScrollSnapAlign.Edge edge, float[] span, float view) {
        return edge == ScrollSnapAlign.Edge.START ? span[0]
                : edge == ScrollSnapAlign.Edge.END ? span[1] - view : (span[0] + span[1] - view) / 2f;
    }

    /**
     * The offsets that put {@code box}'s start and the view's start together, and likewise its end past the view's
     * start: its {@code scroll-margin} outset, in a view inset by the scroller's {@code scroll-padding}.
     */
    static float[] span(Box scroller, Box box, boolean across) {
        Vector2f at = Box.originIn(box, scroller);
        FloatRect border = scroller.border();
        float start = across ? at.x + scroller.node().scrollLeft() - border.left
                : at.y + scroller.node().scrollTop() - border.top;
        float size = (across ? box.width : box.height) / scroller.zoom();
        float padding = padding(scroller, across, false);
        return new float[] {
                start - margin(box, across, false) - padding,
                start + size + margin(box, across, true) - padding};
    }

    /** The snapport's size: the padding box less {@code scroll-padding}. */
    static float viewWidth(Box scroller) {
        return Math.max(0f, innerSize(scroller, true) - padding(scroller, true, false) - padding(scroller, true, true));
    }

    /** @see #viewWidth */
    static float viewHeight(Box scroller) {
        return Math.max(0f, innerSize(scroller, false) - padding(scroller, false, false) - padding(scroller, false, true));
    }

    private static float innerSize(Box scroller, boolean across) {
        FloatRect border = scroller.border();
        return across ? scroller.width() - border.left - border.right : scroller.height() - border.top - border.bottom;
    }

    /** One side of {@code scroll-padding}, in pixels; {@code end} is the right or bottom. */
    static float padding(Box scroller, boolean across, boolean end) {
        StyleProperty<LengthPercentageAuto> side = across
                ? end ? StylePropertyRegistry.SCROLL_PADDING_RIGHT : StylePropertyRegistry.SCROLL_PADDING_LEFT
                : end ? StylePropertyRegistry.SCROLL_PADDING_BOTTOM : StylePropertyRegistry.SCROLL_PADDING_TOP;
        LengthPercentageAuto value = scroller.node().computedStyle().get(side);
        return value.isAuto() ? 0f : value.resolveOrZero(innerSize(scroller, across));
    }

    /** One side of {@code scroll-margin}, in pixels. */
    static float margin(Box box, boolean across, boolean end) {
        return box.node().computedStyle().get(across
                ? end ? StylePropertyRegistry.SCROLL_MARGIN_RIGHT : StylePropertyRegistry.SCROLL_MARGIN_LEFT
                : end ? StylePropertyRegistry.SCROLL_MARGIN_BOTTOM : StylePropertyRegistry.SCROLL_MARGIN_TOP)
                .resolveOrZero(0f);
    }

    private static float clamp(float value, float least, float most) {
        return Math.max(least, Math.min(most, value));
    }
}
