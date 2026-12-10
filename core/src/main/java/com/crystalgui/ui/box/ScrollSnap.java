package com.crystalgui.ui.box;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ScrollSnapAlign;
import com.crystalgui.style.property.visual.ScrollSnapType;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.property.visual.Overflow;
import org.joml.Vector2f;

/**
 * CSS scroll snapping: where a scroll that aims at one offset should end.
 *
 * <pre>
 * float[] target = {left, top};
 * ScrollSnap.snap(scroller.box(), scroller.scrollLeft(), scroller.scrollTop(), target);
 * </pre>
 *
 * <p>A scroll one way only stops on points that way, so a wheel notch shorter than a page still moves a page. It does
 * nothing for a container without {@code scroll-snap-type}.</p>
 */
public final class ScrollSnap {

    private ScrollSnap() {
    }

    /** Moves {@code target}, {@code {left, top}}, onto a snap point; {@code from} is where the scroll starts. */
    public static void snap(Box scroller, float fromLeft, float fromTop, float[] target) {
        ScrollSnapType type = scroller.node().computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_TYPE);
        if (!type.x() && !type.y()) return;
        scroller.tree().composeIfDirty();
        if (type.x()) target[0] = along(scroller, true, fromLeft, target[0], type.mandatory());
        if (type.y()) target[1] = along(scroller, false, fromTop, target[1], type.mandatory());
    }

    private static float along(Box scroller, boolean across, float from, float target, boolean mandatory) {
        float most = across ? scroller.maxScrollLeft() : scroller.maxScrollTop();
        float aimed = Math.max(0f, Math.min(most, target));
        float[] found = {Float.NaN, Float.NaN};     // the nearest point ahead, and the nearest of all
        for (UIElement child : scroller.node().composedChildren()) visit(scroller, child, across, from, aimed, most, found);
        float point = Float.isNaN(found[0]) ? found[1] : found[0];
        if (Float.isNaN(point)) return target;
        // Proximity lets go of a scroll that lands more than a third of the view from every point
        float view = across ? scroller.width() : scroller.height();
        return !mandatory && Math.abs(point - aimed) > view / 3f ? target : point;
    }

    private static void visit(Box scroller, UIElement node, boolean across, float from, float aimed, float most,
                              float[] found) {
        Box box = node.box();
        if (box == null) return;
        ScrollSnapAlign align = node.computedStyle().get(StylePropertyRegistry.SCROLL_SNAP_ALIGN);
        ScrollSnapAlign.Edge edge = across ? align.inline() : align.block();
        if (edge != ScrollSnapAlign.Edge.NONE) {
            Vector2f at = Box.originIn(box, scroller);
            float start = across ? at.x + scroller.node().scrollLeft() - scroller.border().left
                    : at.y + scroller.node().scrollTop() - scroller.border().top;
            float size = across ? box.width() : box.height();
            float view = across ? scroller.width() - scroller.border().left - scroller.border().right
                    : scroller.height() - scroller.border().top - scroller.border().bottom;
            float point = edge == ScrollSnapAlign.Edge.START ? start
                    : edge == ScrollSnapAlign.Edge.END ? start + size - view : start + (size - view) / 2f;
            point = Math.max(0f, Math.min(most, point));
            if (Float.isNaN(found[1]) || Math.abs(point - aimed) < Math.abs(found[1] - aimed)) found[1] = point;
            boolean ahead = aimed > from ? point > from + 0.5f : aimed < from ? point < from - 0.5f : false;
            if (ahead && (Float.isNaN(found[0]) || Math.abs(point - aimed) < Math.abs(found[0] - aimed))) found[0] = point;
        }
        // A scroller inside has its own points
        if (node.computedStyle().get(across ? StylePropertyRegistry.OVERFLOW_X : StylePropertyRegistry.OVERFLOW_Y)
                == Overflow.VISIBLE) {
            for (UIElement child : node.composedChildren()) visit(scroller, child, across, from, aimed, most, found);
        }
    }
}
