package com.crystalgui.style.animation;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.transition.TransitionSpec;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One of an element's animations, read from the {@code animation-*} longhands. */
record AnimationSpec(String name, long duration, CgEasing easing, @Nullable CgEasing effectEasing, double iterationStart,
                     long delay, long delayEnd, double iterations, boolean reverse,
                     boolean alternate, boolean forwards, boolean backwards, boolean paused,
                     AnimationTimeline timeline, AnimationRange range, Composition.Mode composition,
                     @Nullable AnimationTrigger trigger) {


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
