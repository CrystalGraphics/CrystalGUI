package com.crystalgui.style.animation;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code animation-timeline}: what an animation's progress follows instead of the clock.
 *
 * <pre>{@code
 * .bar   { animation: grow linear; animation-timeline: scroll(); }      // the nearest scroller's position
 * .card  { animation: fade linear; animation-timeline: view(); animation-range: entry; }
 * .meter { animation-timeline: --list; }                                // a scroll-timeline or view-timeline by name
 * }</pre>
 */
public record AnimationTimeline(Kind kind, String name, Scroller scroller, Axis axis, @Nullable CssLength insetStart,
                                @Nullable CssLength insetEnd, @Nullable Styleable source) {

    /** One a stylesheet reads: no element named, so the animation's own is the reference. */
    public AnimationTimeline(Kind kind, String name, Scroller scroller, Axis axis, @Nullable CssLength insetStart,
                             @Nullable CssLength insetEnd) {
        this(kind, name, scroller, axis, insetStart, insetEnd, null);
    }

    /** {@code AUTO} is the document's clock. {@code SCROLL} and {@code VIEW} with a {@link #source} follow that element;
     * {@code DRIVEN} is the {@link DrivenTimeline} its {@link #source} publishes as {@link #name}. */
    public enum Kind { AUTO, NONE, NAMED, SCROLL, VIEW, DRIVEN }

    /** Which scroller {@code scroll()} follows. */
    public enum Scroller { NEAREST, ROOT, SELF }

    /** Layout is left to right and top to bottom, so {@code block} is down and {@code inline} across. */
    public enum Axis {
        BLOCK, INLINE, X, Y;

        public boolean horizontal() {
            return this == INLINE || this == X;
        }

        @Nullable
        public static Axis of(String word) {
            return switch (word.toLowerCase(Locale.ROOT)) {
                case "block" -> BLOCK;
                case "inline" -> INLINE;
                case "x" -> X;
                case "y" -> Y;
                default -> null;
            };
        }
    }

    public static final AnimationTimeline AUTO = new AnimationTimeline(Kind.AUTO, "", Scroller.NEAREST, Axis.BLOCK, null, null);
    /** No timeline, as the web's {@code animation.timeline = null}: the animation shows nothing until given one. */
    public static final AnimationTimeline NONE = new AnimationTimeline(Kind.NONE, "", Scroller.NEAREST, Axis.BLOCK, null, null);

    /** What each item read before came to: a trigger asks every frame. */
    private static final Map<String, AnimationTimeline> READ = new ConcurrentHashMap<>();

    /** One {@code animation-timeline} item, or null where it is none. */
    @Nullable
    public static AnimationTimeline parse(String item) {
        AnimationTimeline had = READ.get(item);
        if (had != null) return had;
        AnimationTimeline read = read(item);
        if (read != null) READ.put(item, read);
        return read;
    }

    @Nullable
    private static AnimationTimeline read(String item) {
        String text = item.trim();
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.equals("auto")) return AUTO;
        if (lower.equals("none")) return NONE;
        if (text.startsWith("--") && text.length() > 2 && text.indexOf(' ') < 0 && text.indexOf('(') < 0) {
            return new AnimationTimeline(Kind.NAMED, text, Scroller.NEAREST, Axis.BLOCK, null, null);
        }
        if (!lower.endsWith(")")) return null;
        boolean view = lower.startsWith("view(");
        if (!view && !lower.startsWith("scroll(")) return null;
        List<String> words = AnimationList.split(lower.substring(lower.indexOf('(') + 1, lower.length() - 1), ' ');
        Scroller scroller = null;
        Axis axis = null;
        CssLength start = null, end = null;
        int insets = 0;
        for (String word : words) {
            Axis along = Axis.of(word);
            if (along != null) {
                if (axis != null) return null;
                axis = along;
            } else if (!view && (word.equals("nearest") || word.equals("root") || word.equals("self"))) {
                if (scroller != null) return null;
                scroller = Scroller.valueOf(word.toUpperCase(Locale.ROOT));
            } else if (view && insets < 2) {
                CssLength inset = word.equals("auto") ? null : CssLength.parse(word);
                if (inset == null && !word.equals("auto")) return null;
                if (insets++ == 0) start = end = inset;
                else end = inset;
            } else {
                return null;
            }
        }
        return new AnimationTimeline(view ? Kind.VIEW : Kind.SCROLL, "", scroller == null ? Scroller.NEAREST : scroller,
                axis == null ? Axis.BLOCK : axis, start, end);
    }
}
