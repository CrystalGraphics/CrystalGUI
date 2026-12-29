package com.crystalgui.style.property.visual.compat;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.FontRelative;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import com.crystalgui.style.property.visual.ContainerType;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.color.StyleColorProperty;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.ClipPathProperty;
import javax.annotation.Nullable;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The web's properties that a sheet may write here and that change nothing drawn: they cascade, inherit and are read back
 * with Chromium's own keywords, grammar and initial value, so a sheet written for the web loads whole, {@code @supports}
 * answers as Chromium does, and a script reads what it wrote. Each one's reason is in its group below.
 *
 * <pre>{@code
 * .tab { touch-action: manipulation; contain: layout paint; list-style: none; }   // all read, none drawn
 * }</pre>
 *
 * <p>Every value is kept as the lower-case text that was written, in one form (keywords in a multi-keyword value in
 * the order given). Nothing reads them but a script or {@code getComputedStyle}.</p>
 *
 * <ul>
 *   <li><b>No such thing here</b>: {@code orphans}, {@code widows}, {@code page},
 *       {@code box-decoration-break} (no pages; an inline box is always sliced);
 *       {@code initial-letter}, {@code math-*} (no such text or math layout);
 *       {@code object-view-box},
 *       {@code link-parameters}, {@code window-drag},
 *       {@code frame-sizing}, {@code touch-action}.</li>
 *   <li><b>Bidi on inline elements</b>: {@code unicode-bidi} reorders an inline element's words; on a block it does
 *       nothing.</li>
 *   <li><b>Paint containment</b>: {@code contain: paint}, {@code strict} and {@code content} clip what the box hosts to
 *       its border box, as {@code overflow: clip} does. It and {@code contain: layout} stop a grid being a subgrid, and
 *       lay the contents out as a formatting context of their own.</li>
 *   <li><b>Size containment</b>: {@code contain: size} and {@code inline-size} give a box the size it would have empty, or
 *       its {@code contain-intrinsic-size}. {@code contain: style} keeps what counters do inside it.</li>
 *   <li><b>A second route to what a theme sets</b>: {@code accent-color}. A checkbox, switch or slider takes its
 *       checked and fill colours from its own rules ({@code checkbox:checked::part(mark)}), which a theme already
 *       sets, so reading it would add a second way to the same colours.</li>
 *   <li><b>No effect yet</b>:
 *       {@code appearance}, {@code print-color-adjust}, {@code forced-color-adjust},
 *       {@code size},
 *       {@code image-orientation}, {@code text-rendering}, {@code text-size-adjust}, {@code text-fit},
 *       {@code text-decoration-skip-spaces}, {@code white-space-collapse}, {@code margin-trim},
 *       {@code column-height}, {@code column-wrap},
 *       {@code baseline-source}, {@code dynamic-range-limit}.</li>
 * </ul>
 */
public final class WebCompat {

    private WebCompat() {
    }

    /** Loads the class: the registry calls it, so these names register with every other property. */
    public static void register() {
    }

    // ── grammar pieces ──

    private static Predicate<String> words(String... accepted) {
        Set<String> set = new HashSet<>(Arrays.asList(accepted));
        return set::contains;
    }

    /** One or more of {@code accepted}, none twice. */
    private static Predicate<String> some(String... accepted) {
        Set<String> set = new HashSet<>(Arrays.asList(accepted));
        return v -> {
            Set<String> seen = new HashSet<>();
            List<String> tokens = CssParsingUtil.splitTopLevelSpaces(v);
            for (String t : tokens) if (!set.contains(t) || !seen.add(t)) return false;
            return !tokens.isEmpty();
        };
    }

    private static boolean length(String v, boolean percent) {
        CssLength l = CssLength.parse(v);
        return l != null && l.value() >= 0f && (percent || l.unit() != CssLength.Unit.PERCENT);
    }

    /** {@code @page}'s {@code size}: {@code auto}, one or two lengths, or a paper's name and its way up. */
    private static boolean pageSize(String v) {
        if (v.equals("auto")) return true;
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(v);
        if (parts.isEmpty() || parts.size() > 2) return false;
        if (parts.stream().allMatch(part -> length(part, false))) return true;
        Predicate<String> paper = words("a5", "a4", "a3", "b5", "b4", "jis-b5", "jis-b4", "letter", "legal", "ledger");
        Predicate<String> way = words("portrait", "landscape");
        long papers = parts.stream().filter(paper).count(), ways = parts.stream().filter(way).count();
        return papers <= 1 && ways <= 1 && papers + ways == parts.size();
    }

    private static boolean integer(String v, int least) {
        if (!v.matches("[+-]?[0-9]+")) return false;
        try {
            return Integer.parseInt(v.replace("+", "")) >= least;
        } catch (NumberFormatException tooBig) {
            return false;
        }
    }

    private static boolean number(String v) {
        return v.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)(e[+-]?\\d+)?");
    }

    private static boolean ident(String v) {
        return v.matches("-?[a-z_][a-z0-9_-]*") && !v.matches("(initial|inherit|unset|revert|revert-layer|default)");
    }

    private static boolean function(String v, String... names) {
        int open = v.indexOf('(');
        if (open <= 0 || !v.endsWith(")")) return false;
        return Arrays.asList(names).contains(v.substring(0, open));
    }

    /** {@code symbols([cyclic | numeric | alphabetic | symbolic | fixed] <string>+)}: a counting system needs its symbols. */
    private static boolean symbols(String v) {
        if (!v.startsWith("symbols(") || !v.endsWith(")")) return false;
        List<String> t = CssParsingUtil.splitTopLevelSpaces(v.substring(8, v.length() - 1).trim());
        String type = !t.isEmpty() && words("cyclic", "numeric", "alphabetic", "symbolic", "fixed").test(t.get(0)) ? t.get(0) : null;
        List<String> symbols = type == null ? t : t.subList(1, t.size());
        if (symbols.isEmpty()) return false;
        for (String symbol : symbols) {
            boolean text = symbol.length() >= 2 && (symbol.charAt(0) == '"' || symbol.charAt(0) == '\'')
                    && symbol.charAt(symbol.length() - 1) == symbol.charAt(0);
            if (!text && !(symbol.startsWith("url(") && (type == null || type.equals("cyclic") || type.equals("symbolic")))) return false;
        }
        return type == null || !(type.equals("numeric") || type.equals("alphabetic")) || symbols.size() >= 2;
    }

    private static boolean image(String v) {
        return v.startsWith("url(") && v.endsWith(")") || function(v, "image-set", "linear-gradient", "radial-gradient",
                "conic-gradient", "repeating-linear-gradient", "repeating-radial-gradient", "cross-fade", "image", "element");
    }

    /** A radial gradient with a radius below 0, which CSS refuses: math in {@code em} is held to 0 where one comes out. */
    private static boolean negativeRadius(String image) {
        if (!function(image, "radial-gradient", "repeating-radial-gradient")) return false;
        String arguments = image.substring(image.indexOf('(') + 1, image.length() - 1);
        for (String word : CssParsingUtil.splitTopLevelSpaces(CssParsingUtil.splitTopLevelCommas(arguments).get(0).trim())) {
            if (word.equals("at")) return false;
            if (word.startsWith("-")) return true;
        }
        return false;
    }

    /** One of the named basic shapes, written as {@code clip-path} takes it. */
    private static boolean basicShape(String value, String... names) {
        if (!function(value, names)) return false;
        String read = FontRelative.mentionsEm(value) ? FontRelative.inPixels(value, FontRelative.REFERENCE_FONT_SIZE) : value;
        return ClipPath.parse(read) != null;
    }

    private static final String SYNTAX_TYPE = "<(?:length|number|percentage|length-percentage|color|image|url|integer|angle"
            + "|time|resolution|transform-function|transform-list|custom-ident|string)>";
    private static final Pattern LINK_PARAMETER = Pattern.compile("(?s)(?:--[\\w-]*|[a-z][a-z-]*)"
            + "(?:\\s+(?:" + SYNTAX_TYPE + "|type\\(\\s*" + SYNTAX_TYPE + "(?:\\s*\\|\\s*" + SYNTAX_TYPE + ")*\\s*\\)))?\\s*:.*");

    /** {@code param(name [type]: value?)#} */
    private static boolean linkParameters(String value) {
        for (String item : CssParsingUtil.splitTopLevelCommas(value)) {
            String each = item.trim();
            if (!each.startsWith("param(") || !each.endsWith(")")) return false;
            String inside = each.substring("param(".length(), each.length() - 1);
            int depth = 0;
            for (int i = 0; i < inside.length(); i++) {
                if (inside.charAt(i) == '(') depth++;
                else if (inside.charAt(i) == ')' && --depth < 0) return false;
            }
            if (depth != 0 || !LINK_PARAMETER.matcher(inside.trim()).matches()) return false;
        }
        return true;
    }

    /** The three limits a mix is of, in the order Chrome writes them. */
    private static final String[] LIMITS = {"standard", "constrained", "no-limit"};

    /** How much of each of {@link #LIMITS} a value is, adding to 1; null where a percentage waits for the element. */
    @Nullable
    private static float[] limits(String value) {
        float[] out = new float[LIMITS.length];
        for (int i = 0; i < LIMITS.length; i++) {
            if (!value.equals(LIMITS[i])) continue;
            out[i] = 1f;
            return out;
        }
        if (!value.startsWith("dynamic-range-limit-mix(")) return null;
        float total = 0f;
        for (String item : CssParsingUtil.splitTopLevelCommas(
                value.substring("dynamic-range-limit-mix(".length(), value.length() - 1))) {
            List<String> t = CssParsingUtil.splitTopLevelSpaces(item);
            String percent = t.get(1);
            float[] part = limits(t.get(0));
            if (part == null || !percent.endsWith("%") || percent.startsWith("calc(")) return null;
            float share = Float.parseFloat(percent.substring(0, percent.length() - 1));
            total += share;
            for (int i = 0; i < out.length; i++) out[i] += part[i] * share;
        }
        for (int i = 0; i < out.length; i++) out[i] /= total;
        return out;
    }

    /** One limit alone as its keyword, else a mix of those there are, as CSS computes it. */
    private static String writtenLimits(float[] shares) {
        StringBuilder mix = new StringBuilder("dynamic-range-limit-mix(");
        String only = null;
        int parts = 0;
        for (int i = 0; i < shares.length; i++) {
            float percent = Math.round(shares[i] * 10000f) / 100f;
            if (percent <= 0f) continue;
            only = LIMITS[i];
            if (parts++ > 0) mix.append(", ");
            mix.append(LIMITS[i]).append(' ')
                    .append(percent == (int) percent ? String.valueOf((int) percent) : String.valueOf(percent)).append('%');
        }
        return parts == 1 ? only : mix.append(')').toString();
    }

    private static String rangeLimit(String value) {
        float[] shares = limits(value);
        return shares == null ? value : writtenLimits(shares);
    }

    private static String blendRangeLimit(String from, String to, float t) {
        float[] a = limits(from), b = limits(to);
        if (a == null || b == null) return t < 0.5f ? from : to;
        float total = 0f;
        for (int i = 0; i < a.length; i++) {
            a[i] = Math.max(0f, a[i] + (b[i] - a[i]) * t);
            total += a[i];
        }
        for (int i = 0; i < a.length; i++) a[i] /= total;
        return writtenLimits(a);
    }

    /** {@code dynamic-range-limit-mix([<limit> <percentage>]#{2,})}, the percentages not all nothing. */
    private static boolean rangeLimitMix(String value) {
        if (!function(value, "dynamic-range-limit-mix")) return false;
        List<String> items = CssParsingUtil.splitTopLevelCommas(
                value.substring("dynamic-range-limit-mix(".length(), value.length() - 1));
        if (items.size() < 2) return false;
        float total = 0f;
        for (String item : items) {
            List<String> t = CssParsingUtil.splitTopLevelSpaces(item);
            if (t.size() != 2 || !(t.get(0).equals("standard") || t.get(0).equals("no-limit")
                    || t.get(0).equals("constrained") || rangeLimitMix(t.get(0)))) return false;
            String percent = t.get(1);
            // Math that waits for the element is worked out there
            if (percent.startsWith("calc(")) total += 1f;
            else if (percent.endsWith("%") && number(percent.substring(0, percent.length() - 1))) {
                float amount = Float.parseFloat(percent.substring(0, percent.length() - 1));
                if (amount < 0f || amount > 100f) return false;
                total += amount;
            } else return false;
        }
        return total > 0f;
    }

    private static StyleProperty<String> prop(String name, String initial, boolean inherited, Predicate<String> valid) {
        return prop(name, initial, inherited, valid, UnaryOperator.identity());
    }

    private static StyleProperty<String> prop(String name, String initial, boolean inherited, Predicate<String> valid,
            UnaryOperator<String> kept) {
        StyleProperty<String> p = StylePropertyRegistry.create(name, String.class, initial, raw -> {
            String v = raw.trim();
            // Case is the keywords' alone: a quoted string or a name a sheet picked keeps its own
            String text = v.startsWith("url(") ? v : lowerOutsideStrings(v);
            return StyleValue.of(raw, valid.test(text) ? kept.apply(text) : null);
        });
        return p.setInheritable(inherited);
    }

    /** Two basic shapes as {@code clip-path} blends them; anything else swaps halfway. */
    /** Two lengths in pixels, never below 0; anything else swaps halfway. */
    private static String blendPixels(String from, String to, float t) {
        CssLength a = CssLength.parse(from), b = CssLength.parse(to);
        if (a == null || b == null || a.unit() != CssLength.Unit.PX || b.unit() != CssLength.Unit.PX) return t < 0.5f ? from : to;
        float mixed = Math.max(0f, a.value() + (b.value() - a.value()) * t);
        return (mixed == (int) mixed ? String.valueOf((int) mixed) : String.valueOf(mixed)) + "px";
    }

    /** A count of lines: a whole number, one at least. */
    private static String blendLines(String from, String to, float t) {
        int a = Integer.parseInt(from.replace("+", "")), b = Integer.parseInt(to.replace("+", ""));
        return String.valueOf(Math.max(1, Math.round(a + (b - a) * t)));
    }

    private static final Pattern NUMBER_AND_UNIT = Pattern.compile("([+-]?(?:\\d*\\.)?\\d+)([a-z%]*)");

    /** A {@code calc()} of pixels and a percentage. */
    private static boolean sum(String value) {
        LengthPercent length = value.indexOf('(') < 0 ? null : LengthPercent.parse(value);
        return length != null && length.isCalc();
    }

    private static String blendMargin(String from, String to, float t) {
        LengthPercent a = LengthPercent.parse(from), b = LengthPercent.parse(to);
        if (a == null || b == null || !a.isCalc() && !b.isCalc() && a.percent == b.percent) return blendNumbers(from, to, t);
        return LengthPercent.lerp(a, b, t).toString();
    }

    /**
     * Word by word, numbers of one unit blended and never below zero, which none of these take; a {@code 0} needs no
     * unit. Any other difference changes the whole value halfway.
     */
    private static String blendNumbers(String from, String to, float t) {
        String[] a = from.trim().split("\\s+"), b = to.trim().split("\\s+");
        String nearer = t < 0.5f ? from : to;
        if (a.length != b.length) return nearer;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) out.append(' ');
            if (a[i].equals(b[i])) {
                out.append(a[i]);
                continue;
            }
            Matcher x = NUMBER_AND_UNIT.matcher(a[i]), y = NUMBER_AND_UNIT.matcher(b[i]);
            if (!x.matches() || !y.matches()) return nearer;
            float p = Float.parseFloat(x.group(1)), q = Float.parseFloat(y.group(1));
            String unit = p == 0f && x.group(2).isEmpty() ? y.group(2) : x.group(2);
            if (!unit.equals(q == 0f && y.group(2).isEmpty() ? unit : y.group(2))) return nearer;
            float value = Math.max(0f, p + (q - p) * t);
            out.append(value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value)).append(unit);
        }
        return out.toString();
    }

    /** As {@link #blendNumbers}, held to 1: the threshold is a fraction, and an easing can overshoot it. */
    private static String blendThreshold(String from, String to, float t) {
        String mixed = blendNumbers(from, to, t);
        return !mixed.endsWith("%") && Float.parseFloat(mixed) > 1f ? "1" : mixed;
    }

    private static String blendContentVisibility(String from, String to, float t) {
        if (t <= 0f) return from;
        if (t >= 1f) return to;
        if (from.equals("hidden")) return to;
        if (to.equals("hidden")) return from;
        return t < 0.5f ? from : to;
    }

    private static String blendShape(String from, String to, float t) {
        ClipPath a = shapeOf(from), b = shapeOf(to);
        if (a != null && b != null) {
            ClipPath mixed = ClipPathProperty.interpolate(a, b, t);
            if (mixed != a && mixed != b) {
                return written(mixed);
            }
        }
        return t < 0.5f ? from : to;
    }

    /** {@code shape-outside: under} with {@code over} added to it, or {@code over} where nothing adds. */
    public static String addShape(String under, String over) {
        ClipPath a = shapeOf(under), b = shapeOf(over);
        ClipPath sum = a == null || b == null ? null : ClipPathProperty.add(a, b);
        return sum == null ? over : written(sum);
    }

    /** Partway between two integers, a half rounding up; anything else changes halfway. */
    private static String blendIntegers(String from, String to, float t) {
        if (!integer(from, Integer.MIN_VALUE) || !integer(to, Integer.MIN_VALUE)) return t < 0.5f ? from : to;
        int a = Integer.parseInt(from), b = Integer.parseInt(to);
        return String.valueOf((int) Math.floor(a + (double) (b - a) * t + 0.5));
    }

    /** Two lengths in pixels added, as {@code shape-margin} and {@code baseline-shift} compose; else {@code over}. */
    public static String addPixels(String under, String over) {
        CssLength a = CssLength.parse(under), b = CssLength.parse(over);
        if (a == null || b == null || a.unit() != CssLength.Unit.PX || b.unit() != CssLength.Unit.PX) {
            LengthPercent x = LengthPercent.parse(under), y = LengthPercent.parse(over);
            return x == null || y == null ? over : x.plus(y).toString();
        }
        float sum = a.value() + b.value();
        return (sum == (int) sum ? String.valueOf((int) sum) : String.valueOf(sum)) + "px";
    }

    /** A basic shape in the one form a blend writes, and anything else as it was. */
    /** As CSS computes it: a number from 0 to 1. */
    private static String threshold(String value) {
        float number = value.endsWith("%") ? Float.parseFloat(value.substring(0, value.length() - 1)) / 100f
                : Float.parseFloat(value);
        if (number <= 0f) return "0";
        if (number >= 1f) return "1";
        // A percentage computes to its number
        return value.endsWith("%") ? new BigDecimal(Float.toString(number)).stripTrailingZeros().toPlainString() : value;
    }

    private static String canonical(String value) {
        ClipPath read = shapeOf(value);
        return read == null ? value : written(read);
    }

    /** As CSS computes it: {@code rect()} and {@code xywh()} as the {@code inset()} they come to. */
    private static String written(ClipPath shape) {
        return shape.asInset().toString();
    }

    @Nullable
    private static ClipPath shapeOf(String value) {
        ClipPath read = ClipPath.parse(value.replace(" margin-box", ""));
        return read == null || read.isNone() || read.ownsBox() ? null : read;
    }

    /** Keywords are read in any case; what is quoted keeps its own, as a {@code path()}'s commands must. */
    private static String lowerOutsideStrings(String value) {
        StringBuilder out = new StringBuilder(value.length());
        char quote = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (quote == 0 && (c == '"' || c == '\'')) quote = c;
            else if (c == quote) quote = 0;
            out.append(quote == 0 ? Character.toLowerCase(c) : c);
        }
        return out.toString();
    }

    private static StyleProperty<String> keyword(String name, String initial, boolean inherited, String... accepted) {
        return prop(name, initial, inherited, words(accepted));
    }

    // ── boxes and floats ──

    public static final StyleProperty<String> BOX_DECORATION_BREAK = keyword("box-decoration-break", "slice", false,
            "slice", "clone");
    public static final StyleProperty<String> ORPHANS = prop("orphans", "2", true, v -> integer(v, 1))
            .setAllowTransition(true).setInterpolator(WebCompat::blendLines);
    public static final StyleProperty<String> WIDOWS = prop("widows", "2", true, v -> integer(v, 1))
            .setAllowTransition(true).setInterpolator(WebCompat::blendLines);
    public static final StyleProperty<String> PAGE = prop("page", "auto", false, v -> ident(v));
    public static final StyleProperty<String> SIZE = prop("size", "auto", false, WebCompat::pageSize);
    public static final StyleProperty<String> COLUMN_HEIGHT = prop("column-height", "auto", false,
            v -> v.equals("auto") || length(v, false))
            .setAllowTransition(true).setInterpolator(WebCompat::blendPixels);
    public static final StyleProperty<String> COLUMN_WRAP = keyword("column-wrap", "auto", false, "auto", "nowrap", "wrap");
    public static final StyleProperty<String> BASELINE_SOURCE = keyword("baseline-source", "auto", false,
            "auto", "first", "last");
    public static final StyleProperty<String> MARGIN_TRIM = prop("margin-trim", "none", false,
            v -> v.equals("none") || v.equals("block") || some("block-start", "block-end").test(v));
    public static final StyleProperty<String> FRAME_SIZING = keyword("frame-sizing", "auto", false,
            "auto", "content-width", "content-height", "content-block-size", "content-inline-size");

    // ── containment ──

    /** A length one of these holds, in CSS pixels: {@code em} by the element's own font size. */
    public static float pixels(String length, ComputedStyle style) {
        CssLength parsed = CssLength.parse(length);
        if (parsed == null) return 0f;
        return parsed.unit() == CssLength.Unit.EM ? parsed.value() * style.get(StylePropertyRegistry.FONT_SIZE) : parsed.value();
    }

    /** Whether {@code style} contains layout or paint: {@code contain} says so, or {@code content-visibility} does. */
    public static boolean containsLayoutOrPaint(ComputedStyle style) {
        return !style.get(CONTENT_VISIBILITY).equals("visible") || containsLayoutOrPaint(style.get(CONTAIN));
    }

    /**
     * Whether {@code style} contains its size along one axis, and so is as big there as if it were empty: {@code contain},
     * or on a page's element {@code container-type}. An app's containers keep the size of what is in them.
     */
    public static boolean containsSize(ComputedStyle style, boolean width) {
        if (style.webDefaults()) {
            ContainerType container = style.get(StylePropertyRegistry.CONTAINER_TYPE);
            if (width ? container.sizes() : container == ContainerType.SIZE || container == ContainerType.SIZE_SCROLL_STATE) return true;
        }
        String contain = style.get(CONTAIN);
        if (contain.equals("none")) return false;
        for (String word : contain.trim().split("\\s+")) {
            if (word.equals("size") || word.equals("strict") || width && word.equals("inline-size")) return true;
        }
        return false;
    }

    /**
     * {@code contain-intrinsic-width} or {@code -height} in CSS pixels, 0 for {@code none}. @param remembered the size it
     * had when it last showed its contents, which {@code auto} takes; NaN for one that never has
     */
    public static float intrinsicSize(ComputedStyle style, boolean width, float remembered) {
        String value = style.get(width ? CONTAIN_INTRINSIC_WIDTH : CONTAIN_INTRINSIC_HEIGHT);
        if (value.startsWith("auto ")) {
            if (!Float.isNaN(remembered)) return remembered;
            value = value.substring(5).trim();
        }
        return value.equals("none") ? 0f : pixels(value, style);
    }

    /** Whether {@code style} contains style: what counters and quotes do inside it stays there. */
    public static boolean containsStyle(ComputedStyle style) {
        if (!style.get(CONTENT_VISIBILITY).equals("visible")) return true;
        String contain = style.get(CONTAIN);
        if (contain.equals("none")) return false;
        for (String word : contain.trim().split("\\s+")) {
            if (word.equals("style") || word.equals("content") || word.equals("strict")) return true;
        }
        return false;
    }

    /** As {@link #containsLayoutOrPaint(ComputedStyle)}, for paint alone. */
    public static boolean containsPaint(ComputedStyle style) {
        return !style.get(CONTENT_VISIBILITY).equals("visible") || containsPaint(style.get(CONTAIN));
    }

    public static final StyleProperty<String> CONTAIN = prop("contain", "none", false, v ->
            v.equals("none") || v.equals("strict") || v.equals("content")
                    || some("size", "layout", "style", "paint", "inline-size").test(v)
                    && !(v.matches(".*(^| )size( |$).*") && v.contains("inline-size")));

    /** Whether a {@code contain} value contains layout or paint, which lays the contents out on their own. */
    public static boolean containsLayoutOrPaint(String contain) {
        if (contain.equals("none")) return false;
        for (String word : contain.trim().split("\\s+")) {
            if (word.equals("layout")) return true;
        }
        return containsPaint(contain);
    }

    /** Whether a {@code contain} value contains paint: {@code paint}, {@code strict} or {@code content}. */
    public static boolean containsPaint(String contain) {
        // Asked of every box on every compose
        if (contain.equals("none")) return false;
        for (String word : contain.trim().split("\\s+")) {
            if (word.equals("paint") || word.equals("strict") || word.equals("content")) return true;
        }
        return false;
    }

    public static final StyleProperty<String> CONTENT_VISIBILITY = keyword("content-visibility", "visible", false,
            "visible", "auto", "hidden")
            // The contents stay shown throughout a change to or from `hidden`; `auto` and `visible` swap halfway
            .setAllowTransition(true).setDiscrete(true).setInterpolator(WebCompat::blendContentVisibility);
    public static final StyleProperty<String> CONTAIN_INTRINSIC_WIDTH = intrinsic("contain-intrinsic-width");
    public static final StyleProperty<String> CONTAIN_INTRINSIC_HEIGHT = intrinsic("contain-intrinsic-height");

    private static StyleProperty<String> intrinsic(String name) {
        return prop(name, "none", false, v -> {
            if (v.equals("none") || length(v, false)) return true;
            if (!v.startsWith("auto ")) return false;
            String rest = v.substring(5).trim();
            return rest.equals("none") || length(rest, false);
        })
                .setAllowTransition(true).setInterpolator(WebCompat::blendNumbers);
    }

    // ── lists ──

    public static final StyleProperty<String> LIST_STYLE_TYPE = prop("list-style-type", "disc", true, v ->
            v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2 || v.startsWith("'") && v.endsWith("'") && v.length() >= 2
                    || symbols(v) || ident(v));
    public static final StyleProperty<String> LIST_STYLE_POSITION = keyword("list-style-position", "outside", true,
            "outside", "inside");
    public static final StyleProperty<String> LIST_STYLE_IMAGE = prop("list-style-image", "none", true,
            v -> v.equals("none") || image(v))
            // Chrome counts it a blend that swaps halfway, so a transition needs no `allow-discrete`
            .setAllowTransition(true).setInterpolator((from, to, at) -> at < 0.5f ? from : to);

    // ── text and writing ──

    public static final StyleProperty<String> UNICODE_BIDI = keyword("unicode-bidi", "normal", false,
            "normal", "embed", "bidi-override", "isolate", "plaintext", "isolate-override");
    /**
     * What {@code UIText} does with runs of spaces and line breaks. <b>Its initial is {@code preserve}, not CSS's
     * {@code collapse}</b>: text here has always kept its spaces and breaks as written, and a UI's strings, which
     * are not markup, rely on it. {@code collapse} and {@code preserve-breaks} turn it on.
     */
    public static final StyleProperty<String> WHITE_SPACE_COLLAPSE = keyword("white-space-collapse", "preserve", true,
            "collapse", "preserve", "preserve-breaks", "break-spaces").webInitial("collapse");
    public static final StyleProperty<String> TEXT_RENDERING = keyword("text-rendering", "auto", true,
            "auto", "optimizespeed", "optimizelegibility", "geometricprecision");
    public static final StyleProperty<String> TEXT_SIZE_ADJUST = prop("text-size-adjust", "auto", true,
            v -> v.equals("none") || v.equals("auto") || v.endsWith("%") && length(v, true) || v.startsWith("calc("))
            .setAllowTransition(true).setInterpolator(WebCompat::blendNumbers);
    public static final StyleProperty<String> TEXT_FIT = prop("text-fit", "none", true, v -> {
        if (v.equals("none")) return true;
        List<String> t = CssParsingUtil.splitTopLevelSpaces(v);
        int i = 0;
        if (t.isEmpty() || !words("grow", "shrink").test(t.get(i++))) return false;
        if (i < t.size() && words("consistent", "per-line", "per-line-all").test(t.get(i))) i++;
        if (i < t.size() && t.get(i).endsWith("%") && length(t.get(i), true)) i++;
        return i == t.size();
    });
    public static final StyleProperty<String> TEXT_DECORATION_SKIP_SPACES = prop("text-decoration-skip-spaces",
            "start end", true, v -> v.equals("none") || v.equals("all") || some("start", "end").test(v));
    public static final StyleProperty<String> INITIAL_LETTER = prop("initial-letter", "normal", false, v -> {
        if (v.equals("normal")) return true;
        List<String> t = new ArrayList<>(CssParsingUtil.splitTopLevelSpaces(v));
        // The keyword may come first
        if (t.size() == 2 && (t.get(0).equals("drop") || t.get(0).equals("raise"))) Collections.reverse(t);
        if (t.isEmpty() || t.size() > 2 || !number(t.get(0)) || Float.parseFloat(t.get(0)) < 1f) return false;
        return t.size() == 1 || integer(t.get(1), 1) || t.get(1).equals("drop") || t.get(1).equals("raise");
    });
    public static final StyleProperty<String> MATH_DEPTH = prop("math-depth", "0", true,
            v -> v.equals("auto-add") || integer(v, Integer.MIN_VALUE) || v.startsWith("add(") && v.endsWith(")")
                    && integer(v.substring(4, v.length() - 1).trim(), Integer.MIN_VALUE))
            .setAllowTransition(true).setInterpolator(WebCompat::blendIntegers);
    public static final StyleProperty<String> MATH_SHIFT = keyword("math-shift", "normal", true, "normal", "compact");
    public static final StyleProperty<String> MATH_STYLE = keyword("math-style", "normal", true, "normal", "compact");

    // ── shapes and views ──

    public static final StyleProperty<String> SHAPE_OUTSIDE = prop("shape-outside", "none", false, v -> {
        if (v.equals("none")) return true;
        boolean shape = false, box = false;
        for (String t : CssParsingUtil.splitTopLevelSpaces(v)) {
            if (words("margin-box", "border-box", "padding-box", "content-box", "half-border-box").test(t) && !box) box = true;
            else if (!shape && (basicShape(t, "inset", "circle", "ellipse", "polygon", "rect", "xywh", "path", "shape")
                    || image(t) && !negativeRadius(t))) shape = true;
            else return false;
        }
        return shape || box;
    }, WebCompat::canonical).setAllowTransition(true).setInterpolator(WebCompat::blendShape);
    public static final StyleProperty<String> SHAPE_MARGIN = prop("shape-margin", "0px", false, v -> length(v, true) || sum(v))
            .setAllowTransition(true).setInterpolator(WebCompat::blendMargin);
    public static final StyleProperty<String> SHAPE_IMAGE_THRESHOLD = prop("shape-image-threshold", "0", false,
            v -> number(v) || v.endsWith("%") && number(v.substring(0, v.length() - 1)), WebCompat::threshold)
            .setAllowTransition(true).setInterpolator(WebCompat::blendThreshold);
    public static final StyleProperty<String> OBJECT_VIEW_BOX = prop("object-view-box", "none", false,
            v -> v.equals("none") || basicShape(v, "inset", "rect", "xywh"), WebCompat::canonical)
            .setAllowTransition(true).setInterpolator(WebCompat::blendShape);
    public static final StyleProperty<String> LINK_PARAMETERS = prop("link-parameters", "none", false,
            v -> v.equals("none") || linkParameters(v));
    public static final StyleProperty<String> WINDOW_DRAG = keyword("window-drag", "none", true,
            "none", "move", "no-drag");

    // ── rendering and input ──

    public static final StyleProperty<String> APPEARANCE = keyword("appearance", "none", false,
            "auto", "none", "checkbox", "radio", "button", "listbox", "menulist", "menulist-button", "meter",
            "progress-bar", "searchfield", "textfield", "textarea", "base-select", "push-button", "slider-horizontal",
            "square-button", "menulist-textfield", "searchfield-cancel-button", "sliderthumb-horizontal");
    public static final StyleProperty<String> COLOR_SCHEME = prop("color-scheme", "normal", true, v -> {
        if (v.equals("normal")) return true;
        List<String> t = CssParsingUtil.splitTopLevelSpaces(v);
        // `only` is one end of the list, never the middle
        int from = !t.isEmpty() && t.get(0).equals("only") ? 1 : 0;
        int to = t.size() > from && t.get(t.size() - 1).equals("only") && from == 0 ? t.size() - 1 : t.size();
        if (to <= from) return false;
        for (String word : t.subList(from, to)) if (!ident(word) || word.equals("normal") || word.equals("only")) return false;
        return true;
    }, v -> v.startsWith("only ") ? v.substring(5) + " only" : v);
    /** {@code auto}: looks as {@code currentcolor} does, but nothing blends with it. */
    private static final StyleColor ACCENT_AUTO = new StyleColor(0, 0, 0, 0, 1);
    public static final StyleProperty<StyleColor> ACCENT_COLOR = StylePropertyRegistry
            .create(new StyleColorProperty("accent-color", ACCENT_AUTO)).setInheritable(true)
            .parsing(parser -> raw -> raw.trim().equalsIgnoreCase("auto")
                    ? StyleValue.of(raw, ACCENT_AUTO) : parser.parse(raw))
            .setInterpolator((from, to, amount) -> from == ACCENT_AUTO || to == ACCENT_AUTO
                    ? amount < 0.5f ? from : to : StyleColor.lerp(from, to, amount))
            .setWriter(color -> color == ACCENT_AUTO ? "auto"
                    : color.isCurrentColor() ? "currentcolor" : CgColor.toHex(color.literalArgb()));
    public static final StyleProperty<String> PRINT_COLOR_ADJUST = keyword("print-color-adjust", "economy", true,
            "economy", "exact");
    public static final StyleProperty<String> FORCED_COLOR_ADJUST = keyword("forced-color-adjust", "auto", true,
            "auto", "none", "preserve-parent-color");
    public static final StyleProperty<String> IMAGE_ORIENTATION = keyword("image-orientation", "from-image", true,
            "none", "from-image");
    public static final StyleProperty<String> DYNAMIC_RANGE_LIMIT = prop("dynamic-range-limit", "no-limit", true,
            v -> v.equals("standard") || v.equals("no-limit") || v.equals("constrained")
                    || rangeLimitMix(v), WebCompat::rangeLimit)
            .setAllowTransition(true).setInterpolator(WebCompat::blendRangeLimit);
    public static final StyleProperty<String> TOUCH_ACTION = prop("touch-action", "auto", false, v -> {
        if (v.equals("auto") || v.equals("none") || v.equals("manipulation")) return true;
        boolean x = false, y = false, pinch = false;
        for (String t : CssParsingUtil.splitTopLevelSpaces(v)) {
            switch (t) {
                case "pan-x", "pan-left", "pan-right" -> {
                    if (x) return false;
                    x = true;
                }
                case "pan-y", "pan-up", "pan-down" -> {
                    if (y) return false;
                    y = true;
                }
                case "pinch-zoom" -> {
                    if (pinch) return false;
                    pinch = true;
                }
                default -> {
                    return false;
                }
            }
        }
        return x || y || pinch;
    });

    // ── shorthands ──

    /** {@code contain-intrinsic-size: <width> [<height>]} and the logical longhands, as the horizontal-tb flow's. */
    public static final List<Shorthand> SHORTHANDS = List.of(
            new Fan("contain-intrinsic-size", List.of(CONTAIN_INTRINSIC_WIDTH, CONTAIN_INTRINSIC_HEIGHT), v -> {
                List<String> parts = splitIntrinsic(v);
                return parts == null ? null : List.of(parts.get(0), parts.get(parts.size() - 1));
            }),
            new Fan("contain-intrinsic-inline-size", List.of(CONTAIN_INTRINSIC_WIDTH), List::of),
            new Fan("contain-intrinsic-block-size", List.of(CONTAIN_INTRINSIC_HEIGHT), List::of),
            new Fan("list-style", List.of(LIST_STYLE_TYPE, LIST_STYLE_POSITION, LIST_STYLE_IMAGE), WebCompat::listStyle));

    private static List<String> splitIntrinsic(String v) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(v.trim().toLowerCase(Locale.ROOT));
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) {
            if (words.get(i).equals("auto") && i + 1 < words.size()) parts.add("auto " + words.get(++i));
            else parts.add(words.get(i));
        }
        return parts.isEmpty() || parts.size() > 2 ? null : parts;
    }

    /** {@code [<type> || <position> || <image>]}, each left out going back to its initial value; one {@code none} is both. */
    private static List<String> listStyle(String v) {
        String type = null, position = null, image = null;
        int nones = 0;
        for (String t : CssParsingUtil.splitTopLevelSpaces(v.trim())) {
            String lower = t.toLowerCase(Locale.ROOT);
            if (lower.equals("none")) {
                nones++;
            } else if ((lower.equals("inside") || lower.equals("outside")) && position == null) {
                position = lower;
            } else if (image(lower)) {
                if (image != null) return null;
                image = t;
            } else {
                if (type != null) return null;
                type = t;
            }
        }
        if (nones > 2) return null;
        if (nones >= 1 && type == null && (nones == 2 || image != null)) type = "none";
        else if (nones >= 1 && image == null && (nones == 2 || type != null)) image = "none";
        else if (nones == 1) {
            type = "none";
            image = "none";
        }
        return List.of(type == null ? "disc" : type, position == null ? "outside" : position, image == null ? "none" : image);
    }

    /** A shorthand whose value {@code map} spreads over {@code longhands} in order; null from it refuses the value. */
    private record Fan(String name, List<StyleProperty<?>> longhands, java.util.function.Function<String, List<String>> map)
            implements Shorthand {
        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            List<String> parts = map.apply(value.trim());
            if (parts == null && longhands.size() == 1) parts = List.of(value.trim());
            if (parts == null || parts.size() != longhands.size()) return false;
            List<StyleRule.Declaration> made = new ArrayList<>(parts.size());
            for (int i = 0; i < parts.size(); i++) {
                StyleRule.Declaration each = Shorthand.declaration(longhands.get(i), parts.get(i), important);
                if (each.value().compute() == null) return false;
                made.add(each);
            }
            out.addAll(made);
            return true;
        }
    }
}
