package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.transition.TransitionSpec;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One of an element's animations, read from the {@code animation-*} longhands. */
record AnimationSpec(String name, long duration, CgEasing easing, long delay, double iterations, boolean reverse,
                     boolean alternate, boolean forwards, boolean backwards, boolean paused) {

    private static final Pattern STEPS = Pattern.compile("(?i)steps\\(\\s*(\\d+)\\s*(?:,\\s*([a-z-]+)\\s*)?\\)");

    /** The animations {@code style} asks for, {@code none}s left out. */
    static List<AnimationSpec> of(ElementStyle style) {
        List<String> names = style.getComputed(StylePropertyRegistry.ANIMATION_NAME);
        if (names == null) return List.of();
        List<AnimationSpec> out = new ArrayList<>(names.size());
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            if (name.equalsIgnoreCase("none")) continue;
            Long duration = time(at(style.getComputed(StylePropertyRegistry.ANIMATION_DURATION), i, "0s"));
            Long delay = time(at(style.getComputed(StylePropertyRegistry.ANIMATION_DELAY), i, "0s"));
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
                    easing == null ? easing("ease") : easing, delay == null ? 0 : delay, Math.max(0, iterations),
                    direction.endsWith("reverse"), direction.startsWith("alternate"),
                    fill.equals("forwards") || fill.equals("both"), fill.equals("backwards") || fill.equals("both"),
                    at(style.getComputed(StylePropertyRegistry.ANIMATION_PLAY_STATE), i, "running")
                            .equalsIgnoreCase("paused")));
        }
        return out;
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
        String word = token.toLowerCase(Locale.ROOT);
        if (word.equals("step-start")) return steps(1, true);
        if (word.equals("step-end")) return steps(1, false);
        Matcher steps = STEPS.matcher(token);
        if (steps.matches()) {
            String where = steps.group(2) == null ? "end" : steps.group(2).toLowerCase(Locale.ROOT);
            return steps(Math.max(1, Integer.parseInt(steps.group(1))), where.equals("start") || where.equals("jump-start"));
        }
        try {
            return TransitionSpec.parseTimingFunction(token);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static CgEasing steps(int count, boolean fromStart) {
        return t -> Math.min(1.0, (Math.floor(t * count) + (fromStart ? 1 : 0)) / count);
    }
}
