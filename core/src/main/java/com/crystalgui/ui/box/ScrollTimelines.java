package com.crystalgui.ui.box;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.style.property.StyleProperty;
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

    @SuppressWarnings("unchecked")
    private static final StyleProperty<List<String>>[] TIMELINES = new StyleProperty[] {
            StylePropertyRegistry.SCROLL_TIMELINE_NAME, StylePropertyRegistry.VIEW_TIMELINE_NAME};
    @SuppressWarnings("unchecked")
    private static final StyleProperty<List<String>>[] TRIGGERS =
            new StyleProperty[] {StylePropertyRegistry.TIMELINE_TRIGGER_NAME};

    private ScrollTimelines() {
    }

    /** 0 at the range's start, 1 at its end, outside that before or after; NaN where there is no timeline. */
    public static double progress(UIElement element, AnimationTimeline timeline, AnimationRange range) {
        return resolve(element, timeline, range, null);
    }

    /**
     * Where {@code edge} falls in {@code range}: 0 at its start, 1 at its end, outside them before or after. This is
     * what a keyframe such as {@code entry 25%} is placed by; NaN without a view timeline.
     */
    public static double edgeProgress(UIElement element, AnimationTimeline timeline, AnimationRange range,
                                      AnimationRange.Edge edge) {
        return resolve(element, timeline, range, edge);
    }

    /**
     * The scroll offsets, in CSS pixels, that a view timeline's cover range starts and ends at; null where there is no
     * box or scroller. What {@code ViewTimeline.startOffset} and {@code endOffset} answer.
     */
    @Nullable
    public static double[] viewOffsets(UIElement subject, AnimationTimeline timeline) {
        double[] out = new double[2];
        resolve(subject, timeline, AnimationRange.NORMAL, null, out);
        return out[1] > out[0] || out[0] != 0 ? out : null;
    }

    private static double resolve(UIElement element, AnimationTimeline timeline, AnimationRange range,
                                  @Nullable AnimationRange.Edge probe) {
        return resolve(element, timeline, range, probe, null);
    }

    private static double resolve(UIElement element, AnimationTimeline timeline, AnimationRange range,
                                  @Nullable AnimationRange.Edge probe, @Nullable double[] offsets) {
        // A timeline made from Java names the element it follows
        if (timeline.source() instanceof UIElement named) element = named;
        if (timeline.kind() == AnimationTimeline.Kind.DRIVEN) {
            return probe != null ? Double.NaN : driven(DrivenTimeline.published(element, timeline.name()), range);
        }
        UIElement source = element;
        boolean view = timeline.kind() == AnimationTimeline.Kind.VIEW;
        boolean horizontal = timeline.axis().horizontal();
        CssLength insetStart = timeline.insetStart(), insetEnd = timeline.insetEnd();
        if (timeline.kind() == AnimationTimeline.Kind.NAMED) {
            source = declarer(element, timeline.name(), StylePropertyRegistry.TIMELINE_SCOPE, TIMELINES);
            if (source == null) return Double.NaN;
            DrivenTimeline driven = DrivenTimeline.published(source, timeline.name());
            if (driven != null) return probe != null ? Double.NaN : driven(driven, range);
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
        } else if (timeline.kind() == AnimationTimeline.Kind.NAMED || timeline.scroller() == AnimationTimeline.Scroller.SELF
                || timeline.source() != null) {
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
        // Progress runs from where scrolling starts, which is the right edge when offsets go negative
        if (horizontal && scroller.minScrollLeft() < 0f) {
            offset = -offset;
            max = -scroller.minScrollLeft();
        }
        if (!view) {
            if (probe != null || !(max > 0f)) return Double.NaN;
            double start = edge(range.start(), 0, 0, max, null), end = edge(range.end(), max, 0, max, null);
            return end > start ? (offset - start) / (end - start) : offset >= end ? 2 : -1;
        }

        // The subject's place in the scroller's content, in CSS pixels
        float at = 0f;
        for (Box each = box; each != null && each != scroller; each = each.host()) {
            at += horizontal ? each.x() : each.y();
        }
        // The fields, as `border()` answers a scaled copy and this runs every frame
        at -= (horizontal ? scroller.border.left : scroller.border.top) / scroller.zoom();
        float size = horizontal ? box.width() : box.height();
        float port = horizontal ? scroller.clientWidth() : scroller.clientHeight();
        float before = inset(insetStart, port), after = inset(insetEnd, port);
        View in = new View(at - (port - after), at + size - before, size, port - before - after);
        double start = edge(range.start(), in.coverStart(), 0, 0, in);
        double end = edge(range.end(), in.coverEnd(), 1, 0, in);
        if (offsets != null) {
            offsets[0] = start;
            offsets[1] = end;
            return 0;
        }
        if (probe != null) return end > start ? (edge(probe, in.coverStart(), 0, 0, in) - start) / (end - start) : Double.NaN;
        return end > start ? (offset - start) / (end - start) : offset >= end ? 2 : -1;
    }

    /**
     * Whether the {@code timeline-trigger} {@code name} reaching {@code element} is active: in its activation range, or,
     * once it was, still in its active range. -1 where there is no such trigger.
     */
    public static int trigger(UIElement element, String name, boolean wasActive) {
        UIElement source = declarer(element, name, StylePropertyRegistry.TRIGGER_SCOPE, TRIGGERS);
        if (source == null) return -1;
        int at = source.computedStyle().get(StylePropertyRegistry.TIMELINE_TRIGGER_NAME).indexOf(name);
        AnimationTimeline timeline = AnimationTimeline.parse(
                item(source, StylePropertyRegistry.TIMELINE_TRIGGER_SOURCE, at));
        // The document's clock has no ranges: always in it
        if (timeline == null || timeline.kind() == AnimationTimeline.Kind.AUTO) return 1;
        String from = item(source, wasActive ? StylePropertyRegistry.ACTIVE_RANGE_START
                : StylePropertyRegistry.ACTIVATION_RANGE_START, at);
        String to = item(source, wasActive ? StylePropertyRegistry.ACTIVE_RANGE_END
                : StylePropertyRegistry.ACTIVATION_RANGE_END, at);
        if (from.equalsIgnoreCase("auto")) from = item(source, StylePropertyRegistry.ACTIVATION_RANGE_START, at);
        if (to.equalsIgnoreCase("auto")) to = item(source, StylePropertyRegistry.ACTIVATION_RANGE_END, at);
        AnimationRange.Edge start = AnimationRange.Edge.parse(from), end = AnimationRange.Edge.parse(to);
        if (start == null || end == null) return -1;
        double progress = progress(source, timeline, new AnimationRange(start, end));
        return Double.isNaN(progress) ? -1 : progress >= 0 && progress <= 1 ? 1 : 0;
    }

    private static String item(UIElement element, StyleProperty<List<String>> property, int at) {
        List<String> list = element.computedStyle().get(property);
        return list.get(at % list.size());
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
    /** A driven timeline's progress through {@code range}, which cuts it as it cuts a scroll of length 1. */
    private static double driven(@Nullable DrivenTimeline timeline, AnimationRange range) {
        if (timeline == null) return Double.NaN;
        double at = timeline.at();
        double start = edge(range.start(), 0, 0, 1, null), end = edge(range.end(), 1, 0, 1, null);
        return end > start ? (at - start) / (end - start) : at >= end ? 2 : -1;
    }

    private static double edge(AnimationRange.Edge edge, double normal, int which, double max, @Nullable View view) {
        if (view == null) {
            // A scroll timeline has no phases: a length or a share of the whole scroll
            return edge.hasOffset() ? edge.offsetPixels(max) : normal;
        }
        AnimationRange.Phase phase = edge.phase();
        if (!edge.hasOffset()) return view.at(phase, which == 1);
        double from = view.at(phase, false);
        return from + edge.offsetPixels(view.at(phase, true) - from);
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
     * The element one of whose {@code names} properties holds {@code name}: itself or one above it, or below one whose
     * {@code scope} lets the name out.
     */
    @Nullable
    private static UIElement declarer(UIElement element, String name, StyleProperty<List<String>> scope,
                                      StyleProperty<List<String>>[] names) {
        for (UIElement at = element; at != null; at = at.parentElement()) {
            if (declares(at, name, names)) return at;
            List<String> let = at.computedStyle().get(scope);
            if (let.contains(name) || let.contains("all")) {
                UIElement found = below(at, name, names);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Nullable
    private static UIElement below(UIElement at, String name, StyleProperty<List<String>>[] names) {
        for (Object child : at.children()) {
            if (!(child instanceof UIElement element)) continue;
            if (declares(element, name, names)) return element;
            UIElement found = below(element, name, names);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean declares(UIElement element, String name, StyleProperty<List<String>>[] names) {
        // A timeline Java drives is published by name, as a stylesheet names a scroll timeline
        if (names == TIMELINES && DrivenTimeline.published(element, name) != null) return true;
        for (StyleProperty<List<String>> property : names) {
            if (element.computedStyle().get(property).contains(name)) return true;
        }
        return false;
    }
}
