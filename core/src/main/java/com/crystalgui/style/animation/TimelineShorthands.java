package com.crystalgui.style.animation;

import java.util.Locale;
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
                String[] edges = edges(AnimationList.split(one, ' '), "normal");
                if (edges == null) return false;
                starts.add(edges[0]);
                ends.add(edges[1]);
            }
            return add(out, important, longhands(), starts.toString(), ends.toString());
        }
    };

    /** A range's two ends from its words, the second {@code initial} where it is not written; null for no words. */
    private static String[] edges(List<String> words, String initial) {
        if (words.isEmpty()) return null;
        // The start is a phase with its offset, or either alone; what follows is the end
        AnimationRange.Phase phase = AnimationRange.named(words.get(0).toLowerCase(Locale.ROOT));
        int split = words.size() > 1 && phase != null && phase != AnimationRange.Phase.NORMAL && AnimationRange.named(words.get(1).toLowerCase(Locale.ROOT)) == null
                ? 2 : 1;
        String start = String.join(" ", words.subList(0, split));
        String end = String.join(" ", words.subList(split, words.size()));
        // A named start, offset or not, ends where that range does
        if (end.isEmpty()) end = phase != null && phase != AnimationRange.Phase.NORMAL ? words.get(0) : initial;
        return new String[] {bare(start, "0%"), bare(end, "100%")};
    }

    /** A named edge without the offset that is its own, as CSS writes it: {@code entry 0%} is {@code entry}. */
    private static String bare(String edge, String own) {
        int space = edge.indexOf(' ');
        return space > 0 && !edge.startsWith("normal ") && edge.substring(space + 1).equals(own) ? edge.substring(0, space) : edge;
    }

    public static final Shorthand ACTIVATION_RANGE = range("timeline-trigger-activation-range",
            StylePropertyRegistry.ACTIVATION_RANGE_START, StylePropertyRegistry.ACTIVATION_RANGE_END, "normal");

    public static final Shorthand ACTIVE_RANGE = range("timeline-trigger-active-range",
            StylePropertyRegistry.ACTIVE_RANGE_START, StylePropertyRegistry.ACTIVE_RANGE_END, "auto");

    private static Shorthand range(String name, StyleProperty<?> from, StyleProperty<?> to, String initial) {
        return new Shorthand() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public List<StyleProperty<?>> longhands() {
                return List.of(from, to);
            }

            @Override
            public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
                StringJoiner starts = new StringJoiner(", "), ends = new StringJoiner(", ");
                for (String one : AnimationList.split(value, ',')) {
                    String[] edges = edges(AnimationList.split(one, ' '), initial);
                    if (edges == null) return false;
                    starts.add(edges[0]);
                    ends.add(edges[1]);
                }
                return add(out, important, longhands(), starts.toString(), ends.toString());
            }
        };
    }

    /** {@code timeline-trigger: --seen view() contain / cover}: name, source, activation range, then the active one. */
    public static final Shorthand TRIGGER = new Shorthand() {
        @Override
        public String name() {
            return "timeline-trigger";
        }

        @Override
        public List<StyleProperty<?>> longhands() {
            return List.of(StylePropertyRegistry.TIMELINE_TRIGGER_NAME, StylePropertyRegistry.TIMELINE_TRIGGER_SOURCE,
                    StylePropertyRegistry.ACTIVATION_RANGE_START, StylePropertyRegistry.ACTIVATION_RANGE_END,
                    StylePropertyRegistry.ACTIVE_RANGE_START, StylePropertyRegistry.ACTIVE_RANGE_END);
        }

        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            StringJoiner[] columns = new StringJoiner[6];
            for (int i = 0; i < 6; i++) columns[i] = new StringJoiner(", ");
            for (String one : AnimationList.split(value, ',')) {
                List<String> halves = AnimationList.split(one, '/');
                if (halves.size() > 2) return false;
                List<String> words = AnimationList.split(halves.get(0), ' ');
                if (words.isEmpty()) return false;
                boolean sourced = words.size() > 1 && AnimationTimeline.parse(words.get(1)) != null;
                columns[0].add(words.get(0));
                columns[1].add(sourced ? words.get(1) : "auto");
                List<String> rest = words.subList(sourced ? 2 : 1, words.size());
                String[] in = rest.isEmpty() ? new String[] {"normal", "normal"} : edges(rest, "normal");
                String[] held = halves.size() == 2 ? edges(AnimationList.split(halves.get(1), ' '), "auto")
                        : new String[] {"auto", "auto"};
                if (in == null || held == null) return false;
                columns[2].add(in[0]);
                columns[3].add(in[1]);
                columns[4].add(held[0]);
                columns[5].add(held[1]);
            }
            String[] values = new String[6];
            for (int i = 0; i < 6; i++) values[i] = columns[i].toString();
            return add(out, important, longhands(), values);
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
