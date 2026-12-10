package com.crystalgui.style.animation;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/**
 * CSS {@code animation-range}, {@code scroll-timeline} and {@code view-timeline}.
 *
 * <pre>{@code
 * scroll-timeline: --list y;
 * view-timeline: --card block 20px;
 * animation-range: entry 0% cover 50%;
 * }</pre>
 */
public final class TimelineShorthands {

    private TimelineShorthands() {
    }

    public static final Shorthand RANGE = new Shorthand() {
        @Override
        public String name() {
            return "animation-range";
        }

        @Override
        public List<StyleProperty<?>> longhands() {
            return List.of(StylePropertyRegistry.ANIMATION_RANGE_START, StylePropertyRegistry.ANIMATION_RANGE_END);
        }

        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            StringJoiner starts = new StringJoiner(", "), ends = new StringJoiner(", ");
            for (String one : AnimationList.split(value, ',')) {
                List<String> words = AnimationList.split(one, ' ');
                // The start is a phase with its offset, or either alone; what follows is the end
                int split = words.size() > 1 && AnimationRange.named(words.get(0).toLowerCase()) != null
                        && AnimationRange.named(words.get(1).toLowerCase()) == null ? 2 : 1;
                if (words.isEmpty() || split > words.size()) return false;
                String start = String.join(" ", words.subList(0, split));
                String end = String.join(" ", words.subList(split, words.size()));
                if (end.isEmpty()) {
                    // A lone phase names both ends of itself
                    AnimationRange.Phase phase = AnimationRange.named(words.get(0).toLowerCase());
                    end = phase != null && split == 1 ? start : "normal";
                }
                starts.add(start);
                ends.add(end);
            }
            return add(out, important, longhands(), starts.toString(), ends.toString());
        }
    };

    public static final Shorthand SCROLL = timeline("scroll-timeline",
            List.of(StylePropertyRegistry.SCROLL_TIMELINE_NAME, StylePropertyRegistry.SCROLL_TIMELINE_AXIS), false);

    public static final Shorthand VIEW = timeline("view-timeline", List.of(StylePropertyRegistry.VIEW_TIMELINE_NAME,
            StylePropertyRegistry.VIEW_TIMELINE_AXIS, StylePropertyRegistry.VIEW_TIMELINE_INSET), true);

    private static Shorthand timeline(String name, List<StyleProperty<?>> longhands, boolean insets) {
        return new Shorthand() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public List<StyleProperty<?>> longhands() {
                return longhands;
            }

            @Override
            public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
                StringJoiner names = new StringJoiner(", "), axes = new StringJoiner(", "), inset = new StringJoiner(", ");
                for (String one : AnimationList.split(value, ',')) {
                    List<String> words = AnimationList.split(one, ' ');
                    if (words.isEmpty()) return false;
                    String axis = null;
                    List<String> rest = new ArrayList<>();
                    for (String word : words.subList(1, words.size())) {
                        if (axis == null && AnimationTimeline.Axis.of(word) != null) axis = word;
                        else rest.add(word);
                    }
                    if (!insets && !rest.isEmpty()) return false;
                    names.add(words.get(0));
                    axes.add(axis == null ? "block" : axis);
                    inset.add(rest.isEmpty() ? "auto" : String.join(" ", rest));
                }
                return insets ? add(out, important, longhands, names.toString(), axes.toString(), inset.toString())
                        : add(out, important, longhands, names.toString(), axes.toString());
            }
        };
    }

    private static boolean add(List<StyleRule.Declaration> out, boolean important, List<StyleProperty<?>> longhands,
                               String... values) {
        List<StyleRule.Declaration> made = new ArrayList<>(values.length);
        for (int i = 0; i < values.length; i++) {
            StyleRule.Declaration one = Shorthand.declaration(longhands.get(i), values[i], important);
            if (one.value().compute() == null) return false;
            made.add(one);
        }
        out.addAll(made);
        return true;
    }
}
