package com.crystalgui.style.animation;

import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** What one item of each {@code animation-*} longhand may be: the web's grammar and no more. */
public final class AnimationGrammar {

    private AnimationGrammar() {
    }

    private static final Set<String> RESERVED = Set.of("initial", "inherit", "unset", "revert", "revert-layer", "default");

    public static final Predicate<String> NAME = item -> item.length() > 2 && (item.charAt(0) == '"' || item.charAt(0) == '\'')
            && item.charAt(item.length() - 1) == item.charAt(0)
            || item.matches("(?:--|-?[A-Za-z_\\u0080-\\uFFFF])[A-Za-z0-9_\\-\\u0080-\\uFFFF]*")
            && !RESERVED.contains(item.toLowerCase(Locale.ROOT));

    public static final Predicate<String> DURATION = item -> item.equalsIgnoreCase("auto") || time(item) && !item.startsWith("-");

    public static final Predicate<String> DELAY = AnimationGrammar::time;

    public static final Predicate<String> DELAY_END = item -> time(item) && !item.startsWith("-");

    public static final Predicate<String> TIMING = item -> !item.contains("()") && AnimationSpec.easing(item) != null;

    public static final Predicate<String> COUNT = item -> item.equalsIgnoreCase("infinite") || item.matches("\\+?\\d*\\.?\\d+(?:e\\d+)?");

    public static final Predicate<String> DIRECTION = oneOf("normal", "reverse", "alternate", "alternate-reverse");

    public static final Predicate<String> FILL = oneOf("none", "forwards", "backwards", "both");

    public static final Predicate<String> STATE = oneOf("running", "paused");

    public static final Predicate<String> COMPOSITION = oneOf("replace", "add", "accumulate");

    public static final Predicate<String> TIMELINE = item -> AnimationTimeline.parse(item) != null;

    public static final Predicate<String> RANGE_EDGE = item -> AnimationRange.Edge.parse(item) != null;

    public static final Predicate<String> TIMELINE_NAME = item -> item.equalsIgnoreCase("none")
            || item.startsWith("--") && item.length() > 2 && item.indexOf(' ') < 0;

    public static final Predicate<String> AXIS = item -> AnimationTimeline.Axis.of(item) != null;

    /** One or two of {@code auto} or a length. */
    public static final Predicate<String> INSET = item -> AnimationTimeline.parse("view(" + item + ")") != null
            && AnimationList.split(item, ' ').stream().allMatch(word -> AnimationTimeline.Axis.of(word) == null);

    public static final Predicate<String> TRIGGER =
            item -> item.equalsIgnoreCase("none") || AnimationTrigger.parse(item) != null;

    /** {@code timeline-trigger-active-range-*}: {@code auto} is the activation range's. */
    public static final Predicate<String> ACTIVE_EDGE = item -> item.equalsIgnoreCase("auto") || RANGE_EDGE.test(item);

    static boolean time(String item) {
        String text = item.toLowerCase(Locale.ROOT);
        return text.endsWith("s") && AnimationSpec.time(item) != null;
    }

    private static Predicate<String> oneOf(String... words) {
        Set<String> set = Set.of(words);
        return item -> set.contains(item.toLowerCase(Locale.ROOT));
    }
}
