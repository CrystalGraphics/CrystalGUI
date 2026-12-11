package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.layout.LayoutProperties;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;

/**
 * CSS {@code position: sticky}: how far a box is moved from where layout put it so that it stays inside its scroll
 * container's view, never past the end of the element that holds it. Worked out as matrices are composed, so a scroll
 * needs no layout. Behaves as Chromium's {@code StickyPositionScrollingConstraints}.
 */
final class Sticky {

    private Sticky() {
    }

    /** Writes {@code box.stickyX} and {@code stickyY}, in device pixels. */
    static void place(Box box) {
        box.stickyX = box.stickyY = 0f;
        Box holder = box.host();
        Box scroller = holder;
        while (scroller != null && !scroller.isScrollContainer()) scroller = scroller.placedIn();
        if (scroller == null) return;
        ComputedStyle style = box.node.computedStyle();
        box.stickyX = along(box, holder, scroller, true,
                style.get(LayoutProperties.LEFT), style.get(LayoutProperties.RIGHT));
        box.stickyY = along(box, holder, scroller, false,
                style.get(LayoutProperties.TOP), style.get(LayoutProperties.BOTTOM));
    }

    private static float along(Box box, Box holder, Box scroller, boolean across, LengthPercentageAuto start,
                               LengthPercentageAuto end) {
        if (start.isAuto() && end.isAuto()) return 0f;
        float held = 0f;     // the holder's place in the scroller's content
        for (Box at = holder; at != scroller; at = at.placedIn()) held += across ? at.x + at.stickyX : at.y + at.stickyY;
        float position = held + (across ? box.x : box.y), size = across ? box.width : box.height;

        float before = across ? holder.border.left + holder.padding.left : holder.border.top + holder.padding.top;
        float after = across ? holder.border.right + holder.padding.right : holder.border.bottom + holder.padding.bottom;
        float extent = across ? holder.width : holder.height;
        // A scroller's own content runs to the end of what it scrolls, not of its view
        if (holder == scroller) extent = Math.max(extent, across ? holder.contentWidth : holder.contentHeight);
        float low = held + before + (across ? box.margin.left : box.margin.top);
        float high = held + extent - after - (across ? box.margin.right : box.margin.bottom);

        float borderStart = across ? scroller.border.left : scroller.border.top;
        float borderEnd = across ? scroller.border.right : scroller.border.bottom;
        float outer = across ? scroller.width : scroller.height;
        float inner = outer - borderStart - borderEnd;
        float scrolled = (across ? scroller.node.scrollLeft() : scroller.node.scrollTop()) * scroller.zoom();
        float zoom = box.zoom();

        float offset = 0f;
        if (!end.isAuto()) {
            float view = scrolled + outer - borderEnd - inset(end, inner, zoom);
            offset = Math.max(Math.min(0f, view - (position + size)), Math.min(0f, low - position));
        }
        // The start edge wins where both cannot hold
        if (!start.isAuto()) {
            float view = scrolled + borderStart + inset(start, inner, zoom);
            if (view > position + offset) offset = Math.min(view - position, Math.max(0f, high - (position + size)));
        }
        return offset;
    }

    private static float inset(LengthPercentageAuto value, float against, float zoom) {
        return value.isPercent() ? value.getValue() * against : value.resolveOrZero(against / zoom) * zoom;
    }
}
