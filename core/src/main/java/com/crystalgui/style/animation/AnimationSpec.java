package com.crystalgui.style.animation;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.transition.TransitionSpec;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One of an element's animations, read from the {@code animation-*} longhands. */
record AnimationSpec(String name, long duration, CgEasing easing, @Nullable CgEasing effectEasing, double iterationStart,
                     long delay, long delayEnd, double iterations, boolean reverse,
                     boolean alternate, boolean forwards, boolean backwards, boolean paused,
                     AnimationTimeline timeline, AnimationRange range, Composition.Mode composition,
                     @Nullable AnimationTrigger trigger) {


    static final int DELAY = 1, END_DELAY = 2, FILL = 4, ITERATION_START = 8, ITERATIONS = 16, DURATION = 32,
            DIRECTION = 64, EASING = 128, TIMING = 255, TIMELINE = 256, RANGE = 512, TRIGGER = 1024, FRAME_EASING = 2048;

    /** The timing members in which {@code other} differs from this one. */
    int differing(AnimationSpec other) {
        return (delay != other.delay ? DELAY : 0) | (delayEnd != other.delayEnd ? END_DELAY : 0)
                | (forwards != other.forwards || backwards != other.backwards ? FILL : 0)
                | (iterationStart != other.iterationStart ? ITERATION_START : 0)
                | (iterations != other.iterations ? ITERATIONS : 0) | (duration != other.duration ? DURATION : 0)
                | (reverse != other.reverse || alternate != other.alternate ? DIRECTION : 0)
                | (!Objects.equals(effectEasing, other.effectEasing) ? EASING : 0);
    }

    /** This one, with the {@code members} of {@code held}: what a script set stays against the style. */
    AnimationSpec keeping(AnimationSpec held, int members) {
        if (members == 0) return this;
        boolean fill = (members & FILL) != 0, direction = (members & DIRECTION) != 0;
        return new AnimationSpec(name, (members & DURATION) != 0 ? held.duration : duration,
                (members & FRAME_EASING) != 0 ? held.easing : easing,
                (members & EASING) != 0 ? held.effectEasing : effectEasing,
                (members & ITERATION_START) != 0 ? held.iterationStart : iterationStart,
                (members & DELAY) != 0 ? held.delay : delay, (members & END_DELAY) != 0 ? held.delayEnd : delayEnd,
                (members & ITERATIONS) != 0 ? held.iterations : iterations,
                direction ? held.reverse : reverse, direction ? held.alternate : alternate,
                fill ? held.forwards : forwards, fill ? held.backwards : backwards, paused,
                (members & TIMELINE) != 0 ? held.timeline : timeline, (members & RANGE) != 0 ? held.range : range,
                composition, (members & TRIGGER) != 0 ? held.trigger : trigger);
    }

    AnimationSpec withEasing(CgEasing value) {
        return new AnimationSpec(name, duration, value, effectEasing, iterationStart, delay, delayEnd, iterations, reverse,
                alternate, forwards, backwards, paused, timeline, range, composition, trigger);
    }

    AnimationSpec withTimeline(AnimationTimeline value) {
        return new AnimationSpec(name, duration, easing, effectEasing, iterationStart, delay, delayEnd, iterations, reverse,
                alternate, forwards, backwards, paused, value, range, composition, trigger);
    }

    AnimationSpec withRange(AnimationRange value) {
        return new AnimationSpec(name, duration, easing, effectEasing, iterationStart, delay, delayEnd, iterations, reverse,
                alternate, forwards, backwards, paused, timeline, value, composition, trigger);
    }

    AnimationSpec withTrigger(@Nullable AnimationTrigger value) {
        return new AnimationSpec(name, duration, easing, effectEasing, iterationStart, delay, delayEnd, iterations, reverse,
                alternate, forwards, backwards, paused, timeline, range, composition, value);
    }

    /** The animations {@code style} asks for, {@code none}s left out. */
    static List<AnimationSpec> of(ElementStyle style) {
        List<String> names = style.getComputed(StylePropertyRegistry.ANIMATION_NAME);
        if (names == null) return List.of();
        List<AnimationSpec> out = new ArrayList<>(names.size());
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).equalsIgnoreCase("none")) continue;
            String name = CssParsingUtil.unescape(names.get(i));
            Long duration = time(at(style.getComputed(StylePropertyRegistry.ANIMATION_DURATION), i, "0s"));
            Long delay = time(at(style.getComputed(StylePropertyRegistry.ANIMATION_DELAY), i, "0s"));
            Long delayEnd = time(at(style.getComputed(StylePropertyRegistry.ANIMATION_DELAY_END), i, "0s"));
            CgEasing easing = easing(at(style.getComputed(StylePropertyRegistry.ANIMATION_TIMING_FUNCTION), i, "ease"));
            String count = at(style.getComputed(StylePropertyRegistry.ANIMATION_ITERATION_COUNT), i, "1");
            String direction = at(style.getComputed(StylePropertyRegistry.ANIMATION_DIRECTION), i, "normal")
                    .toLowerCase(Locale.ROOT);
            String fill = at(style.getComputed(StylePropertyRegistry.ANIMATION_FILL_MODE), i, "none").toLowerCase(Locale.ROOT);
            double iterations;
            try {
                iterations = count.equalsIgnoreCase("infinite") ? Double.POSITIVE_INFINITY : Double.parseDouble(count);
            } catch (NumberFormatException e) {
                iterations = 1;
            }
            out.add(new AnimationSpec(name, duration == null ? 0 : Math.max(0, duration),
                    easing == null ? easing("ease") : easing, null, 0d, delay == null ? 0 : delay,
                    delayEnd == null ? 0 : Math.max(0, delayEnd), Math.max(0, iterations),
                    direction.endsWith("reverse"), direction.startsWith("alternate"),
                    fill.equals("forwards") || fill.equals("both"), fill.equals("backwards") || fill.equals("both"),
                    at(style.getComputed(StylePropertyRegistry.ANIMATION_PLAY_STATE), i, "running")
                            .equalsIgnoreCase("paused"),
                    timeline(at(style.getComputed(StylePropertyRegistry.ANIMATION_TIMELINE), i, "auto")),
                    range(at(style.getComputed(StylePropertyRegistry.ANIMATION_RANGE_START), i, "normal"),
                            at(style.getComputed(StylePropertyRegistry.ANIMATION_RANGE_END), i, "normal")),
                    Composition.Mode.of(at(style.getComputed(StylePropertyRegistry.ANIMATION_COMPOSITION), i, "replace")),
                    AnimationTrigger.parse(at(style.getComputed(StylePropertyRegistry.ANIMATION_TRIGGER), i, "none"))));
        }
        return out;
    }

    private static AnimationTimeline timeline(String item) {
        AnimationTimeline timeline = AnimationTimeline.parse(item);
        return timeline == null ? AnimationTimeline.AUTO : timeline;
    }

    private static AnimationRange range(String start, String end) {
        AnimationRange.Edge from = AnimationRange.Edge.parse(start), to = AnimationRange.Edge.parse(end);
        if (from == null || to == null) return AnimationRange.NORMAL;
        return new AnimationRange(from, to);
    }

    /** A shorter list repeats, as CSS has it. */
    private static String at(@Nullable List<String> list, int index, String initial) {
        return list == null || list.isEmpty() ? initial : list.get(index % list.size());
    }

    @Nullable
    static Long time(String token) {
        try {
            return TransitionSpec.parseTime(token, token);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    static CgEasing easing(String token) {
        try {
            return TransitionSpec.parseTimingFunction(token);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
