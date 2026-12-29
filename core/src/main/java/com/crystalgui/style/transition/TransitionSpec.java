package com.crystalgui.style.transition;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.PropertyAliases;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgraphics.easing.CgCubicBezier;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.visual.image.ImageValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.math.BigDecimal;
import java.util.AbstractList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

/**
 * One {@code <property-name|all> <duration>[ms|s] [<delay>[ms|s]] [timing-function] [material(<id>)]} entry, parsed
 * from a {@code transition} shorthand value. {@code timing-function} is any CSS easing function: a keyword,
 * {@code cubic-bezier()}, {@code steps()}, {@code linear()} or {@code spring()}.
 *
 * <pre>{@code
 * transition: background-image 0.6s ease material(mymod:burn, _Edge 2), opacity 0.2s;
 * }</pre>
 *
 * <p>The material, ours, drives a change of {@code background-image}, {@code overlay}, {@code outline-image-source} or
 * {@code mask}: see {@link CgUiImage.Change}. Any other property ignores it.</p>
 *
 * @param material what drives an image's change; null for the ordinary transition
 * @param allowDiscrete {@code allow-discrete}: a property that cannot be blended, such as {@code display}, transitions too
 */
public record TransitionSpec(String propertyNameOrAll, long durationNanos, long delayNanos, CgEasing easing,
                             @Nullable CgUiImage.Material material, boolean allowDiscrete) {

    public static final String ALL = "all";

    private static final Pattern TIME = Pattern.compile("(?i)^([-+]?(?:\\d+(?:\\.\\d+)?|\\.\\d+))(ms|s)$");
    private static final Pattern CUBIC_BEZIER = Pattern.compile(
            "(?i)^cubic-bezier\\(\\s*([-+\\d.eE]+)\\s*,\\s*([-+\\d.eE]+)\\s*,\\s*([-+\\d.eE]+)\\s*,\\s*([-+\\d.eE]+)\\s*\\)$");

    /**
     * Parses the full {@code transition} value: comma-separated entries. Comma-splitting is
     * paren-aware, so commas inside {@code cubic-bezier(...)} don't split entries.
     */
    public static List<TransitionSpec> parse(String raw) {
        List<TransitionSpec> specs = new ArrayList<>();
        // `none` IS THE WHOLE VALUE, and it is what makes an entry animation possible at all.
        //
        // CSS's `transition-property: none`. Every animation that enters from somewhere has to SNAP to
        // where it comes from and then ease to rest — and without a suppression, applying the start
        // state is itself a change, so the engine eases TOWARDS it and the thing animates backwards.
        // The web's recipe is exactly this: a class that carries `transition: none` plus the start
        // values, removed a frame later so the resting rule and its transition take over.
        //
        // An empty list rather than a flag, because that is already the shape everything downstream
        // reads: `tryStart` looks for a spec naming the property and declines when there is none.
        if ("none".equalsIgnoreCase(raw.trim())) return specs;
        for (String entry : CssParsingUtil.splitTopLevelCommas(raw)) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) continue;
            specs.add(parseEntry(trimmed));
        }
        return specs;
    }

    // One instance per keyword, so a written list says the keyword again
    private static final CgEasing EASE = CgEasings.cubicBezier(0.25, 0.1, 0.25, 1.0),
            EASE_IN = CgEasings.cubicBezier(0.42, 0.0, 1.0, 1.0),
            EASE_OUT = CgEasings.cubicBezier(0.0, 0.0, 0.58, 1.0),
            EASE_IN_OUT = CgEasings.cubicBezier(0.42, 0.0, 0.58, 1.0);

    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /** CSS takes any name, and one that animates nothing is a typo nobody sees: say so, once a name. */
    private static void warnIfUnknown(String name) {
        if (name.equals(ALL) || name.equals("none") || name.startsWith("--")) return;
        for (StyleProperty<?> property : StylePropertyRegistry.all()) {
            if (property.name.equals(name) || Shorthands.covers(name, property)) return;
        }
        if (WARNED.add(name)) CrystalGuiCore.LOGGER.warn("transition names '{}', which no property is: nothing will animate", name);
    }

    private static TransitionSpec parseEntry(String entry) {
        // Shared with `transform`'s function-list parsing — a cubic-bezier(...) call and a
        // translate(...) call tokenise by the same rule.
        List<String> tokens = new ArrayList<>(CssParsingUtil.splitFunctionList(entry));
        boolean discrete = tokens.stream().anyMatch(token -> token.equalsIgnoreCase("allow-discrete"));
        tokens.removeIf(token -> token.equalsIgnoreCase("allow-discrete") || token.equalsIgnoreCase("normal"));
        CgUiImage.Material material = null;
        if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).toLowerCase(Locale.ROOT).startsWith("material(")) {
            String last = tokens.remove(tokens.size() - 1);
            if (!(ImageValue.parse(last) instanceof CgUiImage.Material read)) {
                throw new IllegalArgumentException("Unreadable " + last + " in transition entry '" + entry + "'");
            }
            material = read;
        }

        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("Empty transition entry");
        }
        // CSS's parts come in any order and each may be left out; of two times the first is the duration
        String propertyName = null;
        Long duration = null, delay = null;
        CgEasing easing = null;
        for (String token : tokens) {
            if (TIME.matcher(token).matches()) {
                if (duration == null) duration = parseTime(token, entry);
                else if (delay == null) delay = parseTime(token, entry);
                else throw new IllegalArgumentException("Transition entry '" + entry + "' has three times");
                continue;
            }
            CgEasing read = easing == null ? timingFunctionOrNull(token) : null;
            if (read != null) {
                easing = read;
            } else if (propertyName == null && TransitionLonghand.isName(token) && token.indexOf('(') < 0
                    && !token.matches("(?i)initial|inherit|unset|revert|revert-layer")) {
                propertyName = PropertyAliases.canonical(token);
            } else {
                throw new IllegalArgumentException("Unexpected '" + token + "' in transition entry '" + entry + "'");
            }
        }
        // A delay may be negative, a duration may not
        if (duration != null && duration < 0) {
            throw new IllegalArgumentException("Transition entry '" + entry + "' has a negative duration");
        }
        if (propertyName == null) propertyName = ALL;
        warnIfUnknown(propertyName);
        if (duration == null) duration = 0L;
        if (delay == null) delay = 0L;
        if (easing == null) easing = parseTimingFunction("ease"); // CSS default transition-timing-function

        return new TransitionSpec(propertyName, duration, delay, easing, material, discrete);
    }

    /**
     * The entries {@code transition} gives, with each non-empty longhand list laid over them: one entry per name,
     * every list repeating to reach it, as CSS pairs them.
     */
    public static List<TransitionSpec> overlay(@Nullable List<TransitionSpec> shorthand, @Nullable List<String> names,
                                               @Nullable List<String> durations, @Nullable List<String> easings,
                                               @Nullable List<String> delays) {
        return overlay(shorthand, names, durations, easings, delays, null);
    }

    /** As the five-list form, with {@code transition-behavior}'s list laid over {@code allow-discrete}. */
    public static List<TransitionSpec> overlay(@Nullable List<TransitionSpec> shorthand, @Nullable List<String> names,
                                               @Nullable List<String> durations, @Nullable List<String> easings,
                                               @Nullable List<String> delays, @Nullable List<String> behaviors) {
        // Null is a property nothing declares
        if (shorthand == null) shorthand = List.of();
        if (names == null) names = List.of();
        if (durations == null) durations = List.of();
        if (easings == null) easings = List.of();
        if (delays == null) delays = List.of();
        if (behaviors == null) behaviors = List.of();
        // What a shorthand implies says nothing `shorthand` does not, and may be another rule's than it
        if (names instanceof Implied) names = List.of();
        if (durations instanceof Implied) durations = List.of();
        if (easings instanceof Implied) easings = List.of();
        if (delays instanceof Implied) delays = List.of();
        if (behaviors instanceof Implied) behaviors = List.of();
        if (names.isEmpty() && durations.isEmpty() && easings.isEmpty() && delays.isEmpty() && behaviors.isEmpty()) {
            return shorthand;
        }
        int count = !names.isEmpty() ? names.size() : Math.max(1, shorthand.size());
        List<TransitionSpec> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            TransitionSpec base = shorthand.isEmpty() ? null : shorthand.get(i % shorthand.size());
            String name = names.isEmpty() ? base == null ? ALL : base.propertyNameOrAll()
                    : PropertyAliases.canonical(names.get(i));
            if (name.equals("none")) continue;
            out.add(new TransitionSpec(name,
                    !durations.isEmpty() ? parseTime(durations.get(i % durations.size()), name)
                            : base == null ? 0L : base.durationNanos(),
                    !delays.isEmpty() ? parseTime(delays.get(i % delays.size()), name)
                            : base == null ? 0L : base.delayNanos(),
                    !easings.isEmpty() ? parseTimingFunction(easings.get(i % easings.size()))
                            : base == null ? parseTimingFunction("ease") : base.easing(),
                    base == null ? null : base.material(),
                    !behaviors.isEmpty() ? behaviors.get(i % behaviors.size()).equalsIgnoreCase("allow-discrete")
                            : base != null && base.allowDiscrete()));
        }
        return out;
    }

    /**
     * What the {@code transition} shorthand of {@code specs} puts in each longhand: property, duration,
     * timing function, delay and behaviour, in that order.
     *
     * <pre>{@code
     * TransitionSpec.implied(TransitionSpec.parse("width 1s, height 2s 1s")).get(1);   // [1s, 2s]
     * }</pre>
     *
     * <p>{@link #overlay} passes over these lists, so only a longhand written by name is laid over the shorthand.</p>
     */
    public static List<List<String>> implied(List<TransitionSpec> specs) {
        // `none` is no entry, and its longhands are those of one that names none
        List<TransitionSpec> from = specs.isEmpty()
                ? List.of(new TransitionSpec("none", 0L, 0L, parseTimingFunction("ease"), null, false)) : specs;
        List<String> names = new ArrayList<>(), durations = new ArrayList<>(), easings = new ArrayList<>(),
                delays = new ArrayList<>(), behaviors = new ArrayList<>();
        for (TransitionSpec spec : from) {
            names.add(spec.propertyNameOrAll());
            durations.add(seconds(spec.durationNanos()));
            easings.add(timingFunction(spec.easing()));
            delays.add(seconds(spec.delayNanos()));
            behaviors.add(spec.allowDiscrete() ? "allow-discrete" : "normal");
        }
        return List.of(new Implied(names), new Implied(durations), new Implied(easings), new Implied(delays),
                new Implied(behaviors));
    }

    private static final class Implied extends AbstractList<String> {
        private final List<String> items;

        Implied(List<String> items) {
            this.items = items;
        }

        @Override
        public String get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    /** A time or an easing function as its computed value writes it: {@code 10ms} is {@code 0.01s}. */
    static String computedText(String item) {
        if (TransitionLonghand.isTime(item)) return seconds(parseTime(item, item));
        if (item.startsWith("linear(") && CssTimingFunction.parse(item) instanceof CssTimingFunction line) return line.css();
        return item;
    }

    private static String seconds(long nanos) {
        return BigDecimal.valueOf(nanos, 9).stripTrailingZeros().toPlainString() + "s";
    }

    /** {@code 200ms} or {@code 0.3s} in nanoseconds; {@code entry} is what a complaint quotes. */
    public static long parseTime(String token, String entry) {
        Matcher m = TIME.matcher(token);
        if (!m.matches()) {
            throw new IllegalArgumentException(
                    "Expected a duration like '200ms' or '0.3s' in transition entry '" + entry + "', got '" + token + "'");
        }
        double value = Double.parseDouble(m.group(1));
        boolean seconds = m.group(2).equalsIgnoreCase("s");
        double millis = seconds ? value * 1000.0 : value;
        return Math.round(millis * 1_000_000.0);
    }

    @Nullable
    private static CgEasing timingFunctionOrNull(String token) {
        try {
            return parseTimingFunction(token);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Any CSS easing function: {@code ease} and its kin, {@code cubic-bezier()}, {@code steps()} and
     * {@code linear()}; throws for anything else.
     */
    public static CgEasing parseTimingFunction(String token) {
        // A string from Java still has its comments and escapes; a sheet's has had them read
        if (token.indexOf('/') >= 0) token = token.replaceAll("(?s)/\\*.*?\\*/", " ").trim();
        token = CssParsingUtil.unescape(token);
        Matcher bezier = CUBIC_BEZIER.matcher(token);
        if (bezier.matches()) {
            double x1 = Double.parseDouble(bezier.group(1)), x2 = Double.parseDouble(bezier.group(3));
            // Time runs one way only: a control point may overshoot up and down, never across
            if (x1 < 0 || x1 > 1 || x2 < 0 || x2 > 1) {
                throw new IllegalArgumentException("cubic-bezier() x values are 0 to 1: " + token);
            }
            return CgEasings.cubicBezier(x1, Double.parseDouble(bezier.group(2)),
                    x2, Double.parseDouble(bezier.group(4)));
        }
        CssTimingFunction other = CssTimingFunction.parse(token);
        if (other != null) return other;
        return switch (token.toLowerCase(Locale.ROOT)) {
            case "linear" -> CgEasings.LINEAR;
            case "ease" -> EASE;
            case "ease-in" -> EASE_IN;
            case "ease-out" -> EASE_OUT;
            case "ease-in-out" -> EASE_IN_OUT;
            default -> throw new IllegalArgumentException("Unknown transition-timing-function '" + token + "'");
        };
    }

    /**
     * A transition list as the CSS its own {@link #parse} reads back.
     *
     * <pre>{@code
     * "opacity 240ms ease, display 240ms ease"
     * }</pre>
     *
     * <p>Beside the parser, so the two spellings of one grammar cannot drift apart — the same reason
     * {@link com.crystalgui.style.property.StyleProperty#write} sits beside its {@code ValueParser}.</p>
     */
    public static String write(List<TransitionSpec> specs) {
        // `none` IS the empty list, and the parser reads it back as one. An empty string would too, but
        // nothing should write an empty declaration into a sheet or onto a clipboard.
        if (specs.isEmpty()) return "none";
        StringBuilder out = new StringBuilder();
        for (TransitionSpec spec : specs) {
            if (out.length() > 0) out.append(", ");
            out.append(spec.propertyNameOrAll())
                    .append(' ').append(millis(spec.durationNanos()));
            // ONLY WHEN THERE IS ONE: a bare `0ms` delay in the middle would be read as the delay it is,
            // which is the same value -- but it is noise in something a person reads.
            if (spec.delayNanos() != 0L) out.append(' ').append(millis(spec.delayNanos()));
            out.append(' ').append(timingFunction(spec.easing()));
            if (spec.material() != null) out.append(' ').append(spec.material().css());
            if (spec.allowDiscrete()) out.append(" allow-discrete");
        }
        return out.toString();
    }

    private static String millis(long nanos) {
        return (nanos / 1_000_000L) + "ms";
    }

    /** The CSS that {@code parseTimingFunction} would answer {@code easing} for. */
    private static String timingFunction(CgEasing easing) {
        if (easing == CgEasings.LINEAR) return "linear";
        if (easing == EASE) return "ease";
        if (easing == EASE_IN) return "ease-in";
        if (easing == EASE_OUT) return "ease-out";
        if (easing == EASE_IN_OUT) return "ease-in-out";
        if (easing instanceof CssTimingFunction written) return written.css();
        if (easing instanceof CgCubicBezier bezier) {
            return "cubic-bezier(" + bezier.getX1() + ", " + bezier.getY1() + ", "
                    + bezier.getX2() + ", " + bezier.getY2() + ")";
        }
        throw new IllegalStateException("No CSS spelling for easing " + easing.getClass().getSimpleName()
                + " — transition-timing-function can only write the keywords and cubic-bezier().");
    }
}
