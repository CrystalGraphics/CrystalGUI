package com.crystalgui.style.transition;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.List;
import java.util.function.Predicate;

/**
 * One of {@code transition-property}, {@code -duration}, {@code -timing-function} and {@code -delay}: a comma list
 * that overrides that part of {@code transition}. Empty, written {@code initial}, leaves the shorthand's.
 *
 * <pre>{@code
 * .card { transition: opacity 200ms; }
 * .card.slow { transition-duration: 1s; }          // still opacity, over a second
 * }</pre>
 */
public final class TransitionLonghand extends StyleValue<List<String>> {

    private final Predicate<String> accepts;

    public TransitionLonghand(String raw, Predicate<String> accepts) {
        super(raw);
        this.accepts = accepts;
    }

    @Override
    @Nullable
    protected List<String> doCompute(String raw) {
        if (raw.trim().equalsIgnoreCase("initial")) return List.of();
        // The keywords compute to lower case, a property's name keeps its own
        List<String> out = CssParsingUtil.splitTopLevelCommas(raw).stream().map(String::trim)
                .map(item -> item.equalsIgnoreCase("all") || item.equalsIgnoreCase("none")
                        ? item.toLowerCase(Locale.ROOT) : item)
                .map(item -> accepts.test(item) ? TransitionSpec.computedText(item) : item).toList();
        // `none` stands alone, in whichever list it is
        if (out.size() > 1 && out.stream().anyMatch(item -> item.equalsIgnoreCase("none"))) return null;
        return out.isEmpty() || !out.stream().allMatch(accepts) ? null : out;
    }

    public static String write(List<String> items) {
        return items.isEmpty() ? "initial" : String.join(", ", items);
    }

    public static boolean isName(String item) {
        return !item.isEmpty() && item.indexOf(' ') < 0 && !Character.isDigit(item.charAt(0))
                && !item.equalsIgnoreCase("default");
    }

    public static boolean isBehavior(String item) {
        return item.equalsIgnoreCase("normal") || item.equalsIgnoreCase("allow-discrete");
    }

    public static boolean isDuration(String item) {
        return isTime(item) && !item.startsWith("-");
    }

    public static boolean isTime(String item) {
        try {
            TransitionSpec.parseTime(item, item);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isTimingFunction(String item) {
        try {
            TransitionSpec.parseTimingFunction(item);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
