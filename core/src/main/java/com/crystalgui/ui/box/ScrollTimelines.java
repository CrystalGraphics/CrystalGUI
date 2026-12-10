package com.crystalgui.ui.box;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * CSS scroll-driven animations: how far along a scroll or view timeline an element's animation is, from the last
 * layout and the scroll offsets now.
 *
 * <pre>{@code
 * double p = ScrollTimelines.progress(card, AnimationTimeline.parse("view()"), AnimationRange.NORMAL);
 * }</pre>
 */
public final class ScrollTimelines {

    private ScrollTimelines() {
    }

    /** 0 at the range's start, 1 at its end, outside that before or after; NaN where there is no timeline. */
    public static double progress(UIElement element, AnimationTimeline timeline, AnimationRange range) {
        UIElement source = element;
        boolean view = timeline.kind() == AnimationTimeline.Kind.VIEW;
        boolean horizontal = timeline.axis().horizontal();
        CssLength insetStart = timeline.insetStart(), insetEnd = timeline.insetEnd();
        if (timeline.kind() == AnimationTimeline.Kind.NAMED) {
            source = declarer(element, timeline.name());
            if (source == null) return Double.NaN;
            int at = source.computedStyle().get(StylePropertyRegistry.SCROLL_TIMELINE_NAME).indexOf(timeline.name());
            view = at < 0;
            List<String> axes = source.computedStyle().get(view
                    ? StylePropertyRegistry.VIEW_TIMELINE_AXIS : StylePropertyRegistry.SCROLL_TIMELINE_AXIS);
            if (view) at = source.computedStyle().get(StylePropertyRegistry.VIEW_TIMELINE_NAME).indexOf(timeline.name());
            AnimationTimeline.Axis axis = AnimationTimeline.Axis.of(axes.get(at % axes.size()));
            horizontal = axis != null && axis.horizontal();
            if (view) {
                List<String> insets = source.computedStyle().get(StylePropertyRegistry.VIEW_TIMELINE_INSET);
                AnimationTimeline parsed = AnimationTimeline.parse("view(" + insets.get(at % insets.size()) + ")");
                insetStart = parsed == null ? null : parsed.insetStart();
                insetEnd = parsed == null ? null : parsed.insetEnd();
            }
        }
        Box box = source.box();
        if (box == null) return Double.NaN;

        Box scroller;
        if (view) {
            scroller = scrollerAbove(box, horizontal);
        } else if (timeline.kind() == AnimationTimeline.Kind.NAMED || timeline.scroller() == AnimationTimeline.Scroller.SELF) {
            scroller = box;
        } else if (timeline.scroller() == AnimationTimeline.Scroller.ROOT) {
            UIDocument document = source.document();
            scroller = document == null ? null : document.box();
        } else {
            scroller = scrollerAbove(box, horizontal);
        }
        if (scroller == null) return Double.NaN;
        float offset = horizontal ? scroller.scrollLeft() : scroller.scrollTop();
        float max = horizontal ? scroller.maxScrollLeft() : scroller.maxScrollTop();
        if (!view) {
            if (!(max > 0f)) return Double.NaN;
            double start = edge(range.start(), 0, 0, max, null), end = edge(range.end(), max, 0, max, null);
            return end > start ? (offset - start) / (end - start) : offset >= end ? 2 : -1;
        }

        // The subject's place in the scroller's content, in CSS pixels
        float at = 0f;
        for (Box each = box; each != null && each != scroller; each = each.host()) {
            at += horizontal ? each.x() : each.y();
        }
        at -= horizontal ? scroller.border().left : scroller.border().top;
        float size = horizontal ? box.width() : box.height();
        float port = horizontal ? scroller.clientWidth() : scroller.clientHeight();
        float before = inset(insetStart, port), after = inset(insetEnd, port);
        View in = new View(at - (port - after), at + size - before, size, port - before - after);
        double start = edge(range.start(), in.coverStart(), 0, 0, in);
        double end = edge(range.end(), in.coverEnd(), 1, 0, in);
        return end > start ? (offset - start) / (end - start) : offset >= end ? 2 : -1;
    }

    /** A view timeline's two ends in scroll offsets, with the subject's size and the scrollport's. */
    private record View(float coverStart, float coverEnd, float size, float port) {
        /** The offset at which {@code phase} starts or ends. */
        float at(AnimationRange.Phase phase, boolean end) {
            float full = coverStart + Math.min(size, port), gone = coverEnd - Math.min(size, port);
            return switch (phase) {
                case NORMAL, COVER -> end ? coverEnd : coverStart;
                case CONTAIN -> end ? Math.max(full, gone) : Math.min(full, gone);
                case ENTRY -> end ? Math.min(full, gone) : coverStart;
                case EXIT -> end ? coverEnd : Math.max(full, gone);
                case ENTRY_CROSSING -> end ? coverStart + size : coverStart;
                case EXIT_CROSSING -> end ? coverEnd : coverEnd - size;
            };
        }
    }

    /** Where one end of a range falls, in scroll offsets. */
    private static double edge(AnimationRange.Edge edge, double normal, int which, double max, @Nullable View view) {
        if (view == null) {
            // A scroll timeline has no phases: a length or a share of the whole scroll
            CssLength offset = edge.offset();
            return offset == null ? normal : pixels(offset, max);
        }
        AnimationRange.Phase phase = edge.phase();
        if (edge.offset() == null) return view.at(phase, which == 1);
        double from = view.at(phase, false);
        return from + pixels(edge.offset(), view.at(phase, true) - from);
    }

    private static double pixels(CssLength length, double of) {
        return length.unit() == CssLength.Unit.PERCENT ? of * length.value() / 100d : length.value();
    }

    private static float inset(@Nullable CssLength length, float port) {
        return length == null ? 0f : (float) pixels(length, port);
    }

    @Nullable
    private static Box scrollerAbove(Box box, boolean horizontal) {
        for (Box at = box.host(); at != null; at = at.host()) {
            if (at.isScrollContainer()) return at;
        }
        return null;
    }

    /**
     * The element whose {@code scroll-timeline-name} or {@code view-timeline-name} is {@code name}: itself or one
     * above it, or below one whose {@code timeline-scope} lets the name out.
     */
    @Nullable
    private static UIElement declarer(UIElement element, String name) {
        for (UIElement at = element; at != null; at = at.parentElement()) {
            if (declares(at, name)) return at;
            List<String> scope = at.computedStyle().get(StylePropertyRegistry.TIMELINE_SCOPE);
            if (scope.contains(name) || scope.contains("all")) {
                UIElement found = below(at, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Nullable
    private static UIElement below(UIElement at, String name) {
        for (Object child : at.children()) {
            if (!(child instanceof UIElement element)) continue;
            if (declares(element, name)) return element;
            UIElement found = below(element, name);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean declares(UIElement element, String name) {
        return element.computedStyle().get(StylePropertyRegistry.SCROLL_TIMELINE_NAME).contains(name)
                || element.computedStyle().get(StylePropertyRegistry.VIEW_TIMELINE_NAME).contains(name);
    }
}
