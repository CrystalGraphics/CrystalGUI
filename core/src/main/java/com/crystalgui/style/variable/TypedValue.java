package com.crystalgui.style.variable;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.transform.Transform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgui.style.CssLength;

/**
 * Whether a value's text is of a CSS syntax definition, as {@code @function}'s parameter and return types and
 * {@code @property}'s {@code syntax} write it.
 *
 * <pre>{@code
 * TypedValue.matches("<length>", "12px");                         // true
 * TypedValue.matches("<length> | <percentage>", "50%");           // true
 * TypedValue.matches("auto | <number>+", "1 2 3");                // true
 * TypedValue.matches("*", "anything at all");                     // true
 * }</pre>
 *
 * <ul>
 *   <li>Data types: {@code <length>}, {@code <number>}, {@code <integer>}, {@code <percentage>},
 *       {@code <length-percentage>}, {@code <color>}, {@code <angle>}, {@code <time>}, {@code <string>},
 *       {@code <custom-ident>}, {@code <url>}, {@code <image>}, {@code <transform-function>}. Any other word is a
 *       keyword that must be the text.</li>
 *   <li>{@code |} chooses, a trailing {@code +} takes a space-separated list and {@code #} a comma-separated one.</li>
 *   <li>A data type it does not know is not refused: it matches, as a registered property's syntax is not checked.</li>
 * </ul>
 */
public final class TypedValue {

    private static final String NUMBER = "[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?";
    private static final Pattern NUMBER_ONLY = Pattern.compile(NUMBER);
    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d+");
    private static final Pattern PERCENTAGE = Pattern.compile(NUMBER + "%");
    private static final Pattern ANGLE = Pattern.compile(NUMBER + "(deg|rad|grad|turn)");
    private static final Pattern TIME = Pattern.compile(NUMBER + "(s|ms)");
    private static final Pattern RESOLUTION = Pattern.compile(NUMBER + "(dppx|dpi|dpcm|x)");
    private static final Pattern IDENT = Pattern.compile("-?[A-Za-z_][\\w-]*");

    private TypedValue() {
    }

    /** Whether {@code text} is a value of {@code syntax}; {@code *} and an empty syntax take anything. */
    public static boolean matches(String syntax, String text) {
        String s = syntax.trim();
        if (s.isEmpty() || s.equals("*")) return true;
        for (String alternative : s.split("\\|")) {
            if (alternativeMatches(alternative.trim(), text.trim())) return true;
        }
        return false;
    }

    private static boolean alternativeMatches(String alternative, String text) {
        if (alternative.endsWith("+") || alternative.endsWith("#")) {
            boolean commas = alternative.endsWith("#");
            String one = alternative.substring(0, alternative.length() - 1).trim();
            List<String> items = values(text, commas);
            if (items == null) return false;
            if (text.isEmpty()) return false;
            for (String item : items) {
                if (!single(one, item)) return false;
            }
            return true;
        }
        return single(alternative, text);
    }

    private static boolean single(String type, String t) {
        if (t.isEmpty()) return false;
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "<number>" -> NUMBER_ONLY.matcher(t).matches();
            case "<integer>" -> INTEGER.matcher(t).matches();
            case "<percentage>" -> PERCENTAGE.matcher(t).matches();
            case "<length>" -> t.equals("0") || isLength(t);
            case "<length-percentage>" -> t.equals("0") || isLength(t) || PERCENTAGE.matcher(t).matches();
            case "<color>" -> CgCssColors.parse(t) != null;
            case "<angle>" -> ANGLE.matcher(t).matches() || t.equals("0");
            case "<time>" -> TIME.matcher(t).matches();
            case "<string>" -> t.length() >= 2 && (t.startsWith("\"") && t.endsWith("\"") || t.startsWith("'") && t.endsWith("'"));
            case "<custom-ident>" -> IDENT.matcher(t).matches();
            case "<url>" -> t.regionMatches(true, 0, "url(", 0, 4) && t.endsWith(")");
            case "<image>" -> t.regionMatches(true, 0, "url(", 0, 4) || t.contains("gradient(") || t.contains("image(")
                    || t.regionMatches(true, 0, "material(", 0, 9) || CgCssColors.parse(t) != null;
            case "<transform-function>" -> isFunction(t);
            case "<transform-list>" -> alternativeMatches("<transform-function>+", t);
            case "<resolution>" -> RESOLUTION.matcher(t).matches();
            default -> type.startsWith("<") && type.endsWith(">") || type.equalsIgnoreCase(t);
        };
    }

    /**
     * {@code text} as the computed value of {@code syntax}, or null where it is not one: a {@code calc()} of absolute
     * units folded, lengths in pixels, angles in degrees, times in seconds, a number without trailing zeros. A relative
     * length ({@code em}, {@code rem}, {@code vw}) stays as written, since it is worked out where it is used.
     *
     * <pre>{@code
     * TypedValue.compute("<length>", "calc(100px + 1px)");      // "101px"
     * TypedValue.compute("<angle>", "1turn");                   // "360deg"
     * TypedValue.compute("<time>", "1000ms");                   // "1s"
     * TypedValue.compute("<length> | auto", "auto");            // "auto"
     * TypedValue.compute("<length>", "red");                    // null
     * }</pre>
     */
    @javax.annotation.Nullable
    public static String compute(String syntax, String text) {
        String s = syntax.trim();
        String t = text.trim();
        if (s.isEmpty() || s.equals("*")) return t;
        for (String alternative : s.split("\\|")) {
            String got = alternativeComputes(alternative.trim(), t);
            if (got != null) return got;
        }
        return null;
    }

    @javax.annotation.Nullable
    private static String alternativeComputes(String alternative, String text) {
        if (alternative.endsWith("+") || alternative.endsWith("#")) {
            boolean commas = alternative.endsWith("#");
            String one = alternative.substring(0, alternative.length() - 1).trim();
            if (text.isEmpty()) return null;
            List<String> items = values(text, commas);
            if (items == null) return null;
            StringBuilder out = new StringBuilder();
            for (String item : items) {
                String got = singleComputes(one, item);
                if (got == null) return null;
                if (out.length() > 0) out.append(commas ? ", " : " ");
                out.append(got);
            }
            return out.toString();
        }
        return singleComputes(alternative, text);
    }

    @javax.annotation.Nullable
    private static String singleComputes(String type, String t) {
        String folded = com.crystalgui.style.CssMath.fold(t);
        if (!single(type, folded) && !single(type, t)) return null;
        java.util.regex.Matcher m = QUANTITY.matcher(folded);
        if (!m.matches()) return t;
        double value = Double.parseDouble(m.group(1));
        String unit = m.group(2).toLowerCase(Locale.ROOT);
        String lower = type.toLowerCase(Locale.ROOT);
        switch (lower) {
            case "<length>", "<length-percentage>" -> {
                double px = switch (unit) {
                    case "px" -> value;
                    case "in" -> value * 96;
                    case "cm" -> value * 96 / 2.54;
                    case "mm" -> value * 96 / 25.4;
                    case "q" -> value * 96 / 101.6;
                    case "pt" -> value * 96 / 72;
                    case "pc" -> value * 16;
                    case "" -> value == 0 ? 0 : Double.NaN;
                    default -> Double.NaN;
                };
                if (!Double.isNaN(px)) return number(px) + "px";
            }
            case "<angle>" -> {
                double deg = switch (unit) {
                    case "deg" -> value;
                    case "grad" -> value * 0.9;
                    case "rad" -> Math.toDegrees(value);
                    case "turn" -> value * 360;
                    case "" -> value == 0 ? 0 : Double.NaN;
                    default -> Double.NaN;
                };
                if (!Double.isNaN(deg)) return number(deg) + "deg";
            }
            case "<time>" -> {
                double seconds = switch (unit) {
                    case "s" -> value;
                    case "ms" -> value / 1000;
                    default -> Double.NaN;
                };
                if (!Double.isNaN(seconds)) return number(seconds) + "s";
            }
            case "<resolution>" -> {
                double dppx = switch (unit) {
                    case "dppx", "x" -> value;
                    case "dpi" -> value / 96;
                    case "dpcm" -> value * 2.54 / 96;
                    default -> Double.NaN;
                };
                if (!Double.isNaN(dppx)) return number(dppx) + "dppx";
            }
            case "<number>", "<integer>" -> {
                if (unit.isEmpty()) return number(value);
            }
            default -> {
            }
        }
        return folded;
    }

    /**
     * {@code t} of the way from one value of {@code syntax} to another, past either end too, or null where the two
     * do not blend: an untyped value, words, two functions of other names. A number of {@code <integer>} keeps its
     * fraction here; {@link #settle} rounds it where it is shown.
     *
     * <pre>{@code
     * TypedValue.mix("<number>", "0", "10", 0.25f);                                  // "2.5"
     * TypedValue.mix("<color>", "#000000", "white", 0.5f);                           // "#808080"
     * TypedValue.mix("<length>", "10px", "2em", 0.5f);                               // "calc(5px + 1em)"
     * TypedValue.mix("<transform-function>", "rotate(0deg)", "rotate(90deg)", 0.5f); // "rotate(45deg)"
     * }</pre>
     */
    @javax.annotation.Nullable
    public static String mix(String syntax, String from, String to, float t) {
        for (String alternative : syntax.split("\\|")) {
            String type = alternative.trim();
            String a = valueOf(type, from), b = valueOf(type, to);
            if (a == null && b == null) continue;
            // Each is of the first type it matches, and two of different types do not blend
            return a == null || b == null ? null : combine(type, a, b, How.MIX, t);
        }
        return null;
    }

    /**
     * {@code over} added to {@code under}, as {@code animation-composition: add} has it: numbers, lengths and colours sum,
     * and a transform list goes after the other. Null where they are not of one type.
     */
    @javax.annotation.Nullable
    public static String add(String syntax, String under, String over) {
        return onto(syntax, under, over, How.ADD);
    }

    /** As {@link #add}, but two transform lists sum function by function: {@code scale(3)} on {@code scale(2)} is {@code scale(4)}. */
    @javax.annotation.Nullable
    public static String accumulate(String syntax, String under, String over) {
        return onto(syntax, under, over, How.ACCUMULATE);
    }

    private enum How { MIX, ADD, ACCUMULATE }

    /** By the type {@code over} is of, which {@code under} has to be of too. */
    @javax.annotation.Nullable
    private static String onto(String syntax, String under, String over, How how) {
        for (String alternative : syntax.split("\\|")) {
            String type = alternative.trim();
            String b = valueOf(type, over);
            if (b == null) continue;
            String a = valueOf(type, under);
            return a == null ? null : combine(type, a, b, how, 1);
        }
        return null;
    }

    /** {@code text} computed as {@code type}; a {@code calc()} that waits for a font size or a window stays as written. */
    @javax.annotation.Nullable
    private static String valueOf(String type, String text) {
        if (type.isEmpty() || type.equals("*")) return null;
        String t = text.trim();
        String got = alternativeComputes(type, t);
        return got != null ? got : type.startsWith("<length") && t.contains("calc(") ? t : null;
    }

    /** As it is shown: {@code <integer>}s whole, halves up as CSS rounds them. */
    public static String settle(String syntax, String text) {
        if (!syntax.contains("<integer>") || syntax.contains("<number>")) return text;
        java.util.regex.Matcher m = QUANTITY.matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String whole = m.group(2).isEmpty() ? number(Math.floor(Double.parseDouble(m.group(1)) + 0.5)) : m.group();
            m.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(whole));
        }
        return m.appendTail(out).toString();
    }

    @javax.annotation.Nullable
    private static String combine(String type, String a, String b, How how, double t) {
        boolean list = type.equals("<transform-list>") || type.equals("<transform-function>+");
        if (list && how == How.ADD) return a + " " + b;
        String both = combineItems(type, a, b, how, t, list);
        if (both != null || !type.contains("<transform-") || type.endsWith("#")) return both;
        // Two whose functions do not pair: the engine's own, over what they come to
        Transform x = transform(a), y = transform(b);
        if (x == null || y == null || how != How.MIX) return null;
        return StylePropertyRegistry.TRANSFORM.getInterpolator().interpolate(x, y, (float) t).toString();
    }

    @javax.annotation.Nullable
    private static Transform transform(String text) {
        StyleValue<Transform> value = StylePropertyRegistry.TRANSFORM.valueParser.parse(text);
        return value == null ? null : value.compute();
    }

    /** Value by value where both have as many, joined by the same separators; a shorter list of functions is filled out. */
    @javax.annotation.Nullable
    private static String combineItems(String type, String a, String b, How how, double t, boolean fills) {
        List<String> x = items(a), y = items(b);
        if (x.size() != y.size() && !fills) return null;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.max(x.size(), y.size()); i++) {
            String p = i < x.size() ? x.get(i) : null, q = i < y.size() ? y.get(i) : null;
            // Every second one is what is between two values
            if (i % 2 == 1) {
                if (p != null && q != null && !p.trim().equals(q.trim())) return null;
                out.append(p != null ? p : q);
                continue;
            }
            String both = combineOne(type, p != null ? p : nothing(q), q != null ? q : nothing(p), how, t);
            if (both == null) return null;
            out.append(both);
        }
        return out.toString();
    }

    /** {@code function} doing nothing: {@code scale(1)}, {@code translateY(0px)}. */
    private static String nothing(String function) {
        String to = isScale(function) ? "1" : "0";
        int open = function.indexOf('(');
        return function.substring(0, open + 1) + QUANTITY.matcher(function.substring(open + 1)).replaceAll(to + "$2");
    }

    private static boolean isScale(String function) {
        return function.regionMatches(true, 0, "scale", 0, 5);
    }

    private static boolean isFunction(String text) {
        int open = text.indexOf('(');
        if (open <= 0 || !IDENT.matcher(text.substring(0, open)).matches()) return false;
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            if (text.charAt(i) == '(') depth++;
            else if (text.charAt(i) == ')' && --depth == 0) return i == text.length() - 1;
        }
        return false;
    }

    @javax.annotation.Nullable
    private static String combineOne(String type, String a, String b, How how, double t) {
        double wa = how == How.MIX ? 1 - t : 1, wb = how == How.MIX ? t : 1;
        java.util.regex.Matcher m = QUANTITY.matcher(a), n = QUANTITY.matcher(b);
        boolean quantities = m.matches() && n.matches();
        if (quantities) {
            String unit = m.group(2), other = n.group(2);
            double p = Double.parseDouble(m.group(1)), q = Double.parseDouble(n.group(1));
            // A bare 0 takes the other's unit
            if (unit.isEmpty() && p == 0) unit = other;
            if (other.isEmpty() && q == 0) other = unit;
            if (unit.equalsIgnoreCase(other)) return number(p * wa + q * wb) + unit;
        }
        if (type.contains("<color>")) {
            Integer p = CgCssColors.parse(a), q = CgCssColors.parse(b);
            if (p == null || q == null) return null;
            return CgColor.toHex(how == How.MIX ? CgColor.lerpArgbPremultiplied(p, q, (float) t) : sum(p, q));
        }
        boolean calc = a.regionMatches(true, 0, "calc(", 0, 5) || b.regionMatches(true, 0, "calc(", 0, 5);
        // Inside a transform's function, a length or a share of its own size
        if ((quantities || calc) && (type.contains("<length") || type.contains("<transform-"))) {
            Map<String, Double> sum = new LinkedHashMap<>();
            if (terms(a, wa, sum) && terms(b, wb, sum)) return written(sum);
            return "calc(" + a + " * " + number(wa) + " + " + b + " * " + number(wb) + ")";
        }
        int open = a.indexOf('(');
        if (open > 0 && open == b.indexOf('(') && a.regionMatches(true, 0, b, 0, open) && isFunction(a) && isFunction(b)) {
            String inA = a.substring(open + 1, a.length() - 1), inB = b.substring(open + 1, b.length() - 1);
            String inside = combineItems(type, inA, inB, how, t, false);
            // Two scales that do nothing still do nothing
            if (inside != null && how != How.MIX && isScale(a)) inside = combineItems(type, inside, lessOne(inside), How.ADD, 1, false);
            return inside == null ? null : a.substring(0, open + 1) + inside + ")";
        }
        return a.equals(b) && how == How.MIX ? a : null;
    }

    /** Adds {@code text}'s terms to {@code sum} by unit, {@code weight} times each: {@code calc(50px + 10%)} has two. False for any other maths. */
    private static boolean terms(String text, double weight, Map<String, Double> sum) {
        String inside = text.regionMatches(true, 0, "calc(", 0, 5) ? text.substring(5, text.length() - 1) : text;
        for (String term : inside.split(" \\+ ")) {
            java.util.regex.Matcher m = QUANTITY.matcher(term.trim());
            if (!m.matches()) return false;
            sum.merge(m.group(2).toLowerCase(Locale.ROOT), Double.parseDouble(m.group(1)) * weight, Double::sum);
        }
        return true;
    }

    private static String written(Map<String, Double> sum) {
        // Nothing of one unit adds nothing to another
        if (sum.size() > 1) sum.values().removeIf(value -> value == 0);
        if (sum.isEmpty()) return "0px";
        StringBuilder out = new StringBuilder();
        sum.forEach((unit, value) -> out.append(out.length() == 0 ? "" : " + ").append(number(value)).append(unit));
        return sum.size() == 1 ? out.toString() : "calc(" + out + ")";
    }

    private static String lessOne(String scales) {
        return QUANTITY.matcher(scales).replaceAll("-1$2");
    }

    private static int sum(int a, int b) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) out |= Math.min(255, (a >>> shift & 0xFF) + (b >>> shift & 0xFF)) << shift;
        return out;
    }

    /** The values of a list, or null where it is not one of that kind: a comma in one that has none, or none where it has. */
    @javax.annotation.Nullable
    private static List<String> values(String text, boolean commas) {
        List<String> all = items(text), out = new ArrayList<>(all.size() / 2 + 1);
        for (int i = 0; i < all.size(); i++) {
            if (i % 2 == 0) out.add(all.get(i));
            else if (all.get(i).trim().equals(",") != commas) return null;
        }
        return out;
    }

    /** {@code text}'s items and what is between them, in turn: {@code 1px, 2px} is {@code [1px][, ][2px]}. */
    private static List<String> items(String text) {
        List<String> out = new ArrayList<>();
        int depth = 0, start = 0;
        boolean between = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean separates = depth == 0 && (c == ',' || Character.isWhitespace(c));
            if (separates != between) {
                out.add(text.substring(start, i));
                start = i;
                between = separates;
            }
            if (c == '(') depth++;
            else if (c == ')') depth--;
        }
        out.add(text.substring(start));
        return out;
    }

    private static final Pattern QUANTITY = Pattern.compile("([+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?)([a-zA-Z%]*)");

    private static final long[] TENS = {1, 10, 100, 1_000, 10_000, 100_000, 1_000_000, 10_000_000, 100_000_000, 1_000_000_000};

    /** To seven significant digits, never as an exponent. */
    private static String number(double value) {
        double size = Math.abs(value);
        if (size < 1e7 && value == Math.rint(value)) return Integer.toString((int) value);
        if (size >= 1e-3 && size < 1e6) {
            int places = 6 - (int) Math.floor(Math.log10(size));
            long digits = Math.round(size * TENS[places]);
            while (digits % 10 == 0 && places > 0) {
                digits /= 10;
                places--;
            }
            StringBuilder out = new StringBuilder(12);
            if (value < 0) out.append('-');
            out.append(digits / TENS[places]);
            if (places > 0) {
                out.append('.');
                String after = Long.toString(digits % TENS[places]);
                for (int i = after.length(); i < places; i++) out.append('0');
                out.append(after);
            }
            return out.toString();
        }
        java.math.BigDecimal exact = new java.math.BigDecimal(value).round(new java.math.MathContext(7));
        String out = exact.stripTrailingZeros().toPlainString();
        return out.equals("-0") ? "0" : out;
    }

    private static boolean isLength(String t) {
        CssLength length = CssLength.parse(t);
        return length != null && length.unit() != CssLength.Unit.PERCENT;
    }
}
