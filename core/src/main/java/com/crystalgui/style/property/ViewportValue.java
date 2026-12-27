package com.crystalgui.style.property;

import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A sheet's value written in a unit measured against something outside it: {@code vw}, {@code vh}, {@code vmin},
 * {@code vmax}, {@code vi}, {@code vb} and their {@code s}, {@code l} and {@code d} forms (the document), {@code rem}
 * and {@code rlh} (the root element's font size, and a normal line of it), with {@code rex}, {@code rch}, {@code rcap}
 * and {@code ric} the same measured in the root's x-height, digit width, cap height and ideograph, or {@code cqw}, {@code cqh}, {@code cqi},
 * {@code cqb}, {@code cqmin}, {@code cqmax} (the nearest {@code container-type} element above, else the document),
 * and {@code sibling-index()} and {@code sibling-count()} (the element's place among its parent's elements, from 1,
 * and how many there are), and {@code random()}. Parsed again, with each turned into a number, each time the style
 * engine resolves it.
 *
 * <pre>{@code
 * .panel { width: 50vw; padding: 1rem; height: calc(100vh - 20px); }
 * .row { animation-delay: calc(sibling-index() * 60ms); }          // a stagger: each row 60 ms after the one before
 * .spark { left: random(0px, 100px); }                            // its own on each element, and each property
 * .spark { width: random(--size, 4px, 12px, 2px); height: random(--size, 4px, 12px, 2px); }   // one, shared by all
 * }</pre>
 *
 * Not read in an inline style, a {@code var()}'s value or a {@code @keyframes} frame.
 */
public final class ViewportValue<T> extends StyleValue<T> {

    private static final Pattern UNIT =
            Pattern.compile("(?i)(?<![\\w.#-])([+-]?(?:\\d+\\.?\\d*|\\.\\d+))([sld]?v(?:w|h|i|b|min|max)|rem|rlh|rex|rch|rcap|ric|cqw|cqh|cqi|cqb|cqmin|cqmax)(?![\\w-])");
    private static final Pattern SIBLING = Pattern.compile("(?i)(?<![\\w-])sibling-(index|count)\\(\\s*\\)");
    private static final Pattern RANDOM = Pattern.compile("(?i)(?<![\\w-])random\\(");
    private static final Pattern MATH = Pattern.compile("(?i)(?<![\\w-])(?:calc|min|max|clamp)\\(");
    private static final Pattern FRACTION = Pattern.compile("(?<![\\w.])-?\\d*\\.\\d+(?![\\w.%])");
    private static final Pattern NEGATIVE = Pattern.compile("(?<![\\w.-])-\\d*\\.?\\d+");
    private static final Pattern ZERO = Pattern.compile("(?<![\\w.-])-?0(?![\\w.%])");
    private static final Pattern ONE = Pattern.compile("(?<![\\w.-])1(?![\\w.%])");
    private static final Pattern NUMBER_WITH_UNIT = Pattern.compile("(-?[\\d.]+)([a-zA-Z%]*)");
    /**
     * The place read with no element: Chromium parses a tree-counting function as an integer it does not know yet, so
     * 2 stands for it, the least every integer bound here takes ({@code steps(n, jump-none)} needs 2).
     */
    public static final int REFERENCE_SIBLINGS = 2;

    private final StyleProperty<T> property;
    /** The shorthand the value was written for, whose expansion this is one longhand of, or null. */
    @Nullable
    private final Shorthand shorthand;
    private float width = -1f, height = -1f, rem = -1f, across = -1f, down = -1f;
    private int index = -1, count = -1;
    /** Whether a container's size is part of the answer, which makes it each element's own. */
    private final boolean ofContainer;
    /** Whether the element's place among its siblings is, or the element itself for {@code random()}, which does too. */
    private final boolean ofSiblings;
    private final boolean ofScreen;
    @Nullable
    private StyleValue<T> parsed;

    public ViewportValue(StyleProperty<T> property, @Nullable Shorthand shorthand, String raw) {
        super(raw);
        this.property = property;
        this.shorthand = shorthand;
        this.ofContainer = raw.toLowerCase(Locale.ROOT).contains("cq");
        this.ofSiblings = SIBLING.matcher(raw).find() || RANDOM.matcher(raw).find();
        this.ofScreen = !ofSiblings || UNIT.matcher(raw).find();
    }

    /** Whether a unit is part of the answer, so the value is worked out again when the document or a container resizes. */
    public boolean ofScreen() {
        return ofScreen;
    }

    public boolean ofContainer() {
        return ofContainer;
    }

    public boolean ofSiblings() {
        return ofSiblings;
    }

    /** Whether {@code value} is written with one of these units or functions. */
    public static boolean uses(String value) {
        if (SIBLING.matcher(value).find() || RANDOM.matcher(value).find()) return true;
        // `v`, `m`, `q` or `h` is in every one of them
        for (int i = 0; i < value.length(); i++) {
            char c = Character.toLowerCase(value.charAt(i));
            if (c == 'v' || c == 'm' || c == 'q' || c == 'h') return UNIT.matcher(value).find();
        }
        return false;
    }

    /** {@code value} with each unit as pixels of a document {@code width} by {@code height}, its root {@code rem}. */
    public static String inPixels(String value, float width, float height, float rem) {
        return inPixels(value, width, height, rem, width, height);
    }

    /** As {@link #inPixels(String, float, float, float)}, inside a container {@code across} by {@code down}. */
    public static String inPixels(String value, float width, float height, float rem, float across, float down) {
        return inPixels(value, width, height, rem, across, down, REFERENCE_SIBLINGS, REFERENCE_SIBLINGS);
    }

    /** As {@link #inPixels(String, float, float, float, float, float)}, for the {@code index}th of {@code count} siblings. */
    public static String inPixels(String value, float width, float height, float rem, float across, float down,
                                  int index, int count) {
        return inPixels(value, width, height, rem, across, down, index, count, "");
    }

    private static String inPixels(String value, float width, float height, float rem, float across, float down,
                                   int index, int count, String property) {
        // Where no sibling function is written, `index` is the element's own number (StyleEngine)
        if (RANDOM.matcher(value).find()) {
            value = randomised(value, property, ((long) index << 32) | count, new int[1]);
        }
        Matcher sibling = SIBLING.matcher(value);
        if (sibling.find()) {
            StringBuilder counted = new StringBuilder();
            do {
                sibling.appendReplacement(counted, sibling.group(1).equalsIgnoreCase("index") ? Integer.toString(index)
                        : Integer.toString(count));
            } while (sibling.find());
            sibling.appendTail(counted);
            value = counted.toString();
        }
        Matcher found = UNIT.matcher(value);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            String unit = found.group(2).toLowerCase(Locale.ROOT);
            // A game window has no bars that come and go, so the small, large and dynamic viewports are the one
            if (unit.length() > 2 && unit.charAt(1) == 'v') unit = unit.substring(1);
            float of = switch (unit) {
                case "vw", "vi" -> width;
                case "vh", "vb" -> height;
                case "rlh" -> rem * 120f;
                // the root font's x-height and digit width as CssLength reads them, half an em; its cap height 0.7, ic 1
                case "rex", "rch" -> rem * 50f;
                case "rcap" -> rem * 70f;
                case "vmin" -> Math.min(width, height);
                case "vmax" -> Math.max(width, height);
                case "cqw", "cqi" -> across;
                case "cqh", "cqb" -> down;
                case "cqmin" -> Math.min(across, down);
                case "cqmax" -> Math.max(across, down);
                default -> rem * 100f;
            };
            found.appendReplacement(out, Float.parseFloat(found.group(1)) * of / 100f + "px");
        }
        found.appendTail(out);
        return CssMath.fold(out.toString());
    }

    /**
     * {@code value} with each {@code random()} as the {@code calc()} of what it comes to. One written wrongly is left
     * as it is, for the property to refuse.
     */
    private static String randomised(String value, String property, long element, int[] nth) {
        Matcher random = RANDOM.matcher(value);
        StringBuilder out = new StringBuilder();
        int copied = 0;
        while (random.find(copied)) {
            int end = random.end(), depth = 1;
            for (; end < value.length() && depth > 0; end++) {
                depth += value.charAt(end) == '(' ? 1 : value.charAt(end) == ')' ? -1 : 0;
            }
            if (depth > 0) break;
            String math = asMath(value.substring(random.end(), end - 1), property, element, nth);
            out.append(value, copied, random.start()).append(math == null ? value.substring(random.start(), end) : math);
            copied = end;
        }
        return out.append(value.substring(copied)).toString();
    }

    /**
     * MurmurHash3's finalizer. Two keys' string hashes differ by the same amount for every element, so a plain
     * multiplication would pick {@code left} and {@code top} that move together: a scatter drawn as a line.
     */
    private static int mixed(int hash) {
        hash = (hash ^ hash >>> 16) * 0x85EBCA6B;
        hash = (hash ^ hash >>> 13) * 0xC2B2AE35;
        return hash ^ hash >>> 16;
    }

    /** What is inside {@code random()}'s brackets as math, or null where CSS refuses it. */
    @Nullable
    private static String asMath(String args, String property, long element, int[] nth) {
        List<String> parts = new ArrayList<>(CssParsingUtil.splitTopLevelCommas(args));
        if (parts.isEmpty() || args.trim().endsWith(",")) return null;
        int at = nth[0]++;
        String head = parts.get(0).trim();
        String first = head.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        String name = "";
        boolean own = false, ofProperty = false, ofIndex = false;
        float fraction = Float.NaN;
        if (first.equals("fixed")) {
            Matcher number = NUMBER_WITH_UNIT.matcher(CssMath.fold(head.substring(5).trim()));
            if (!number.matches() || !number.group(2).isEmpty()) return null;
            fraction = Float.parseFloat(number.group(1));
            if (fraction < 0 || fraction > 1) return null;
            parts.remove(0);
        } else if (first.equals("auto") || first.endsWith("-scoped") || first.startsWith("--") || first.startsWith("ua-")) {
            String[] words = head.equalsIgnoreCase("auto") ? new String[0] : head.split("\\s+");
            boolean ua = false;
            for (String word : words) {
                String keyword = word.toLowerCase(Locale.ROOT);
                if (word.startsWith("--") && name.isEmpty()) name = word;
                else if (keyword.startsWith("ua-") && !ua) ua = true;
                else if (keyword.equals("element-scoped") && !own) own = true;
                else if (keyword.equals("property-scoped") && !ofProperty && !ofIndex) ofProperty = true;
                else if (keyword.equals("property-index-scoped") && !ofProperty && !ofIndex) ofIndex = true;
                else return null;
            }
            if (ua && (ofProperty || ofIndex)) return null;
            if (words.length == 0) own = ofIndex = true;
            parts.remove(0);
        } else {
            own = ofIndex = true;
        }
        if (parts.size() < 2 || parts.size() > 3) return null;
        for (int i = 0; i < parts.size(); i++) {
            String part = randomised(parts.get(i).trim(), property, element, nth);
            if (part.isEmpty()) return null;
            parts.set(i, "(" + part + ")");
        }
        if (Float.isNaN(fraction)) {
            String key = name + '|' + (ofProperty || ofIndex ? property : "") + '|' + (ofIndex ? at : "") + '|'
                    + (own ? element : "");
            fraction = (mixed(key.hashCode()) >>> 8) / (float) (1 << 24);
        }
        String min = parts.get(0), max = parts.get(1);
        String from = CssMath.fold("calc" + min), to = CssMath.fold("calc" + max);
        Matcher low = NUMBER_WITH_UNIT.matcher(from), high = NUMBER_WITH_UNIT.matcher(to);
        // A range written backwards is its minimum
        if (low.matches() && high.matches() && low.group(2).equals(high.group(2))
                && Float.parseFloat(high.group(1)) < Float.parseFloat(low.group(1))) {
            max = min;
        }
        String share = Float.toString(fraction);
        if (parts.size() == 2) return "calc(" + min + " + " + share + " * (" + max + " - " + min + "))";
        String step = parts.get(2), range = "(" + max + " - " + min + ")";
        return "calc(" + min + " + min(round(down, " + share + " * (" + range + " + " + step + "), " + step + "), "
                + "round(down, " + range + ", " + step + ")))";
    }

    /** The value in a document {@code width} by {@code height} CSS pixels, or null if the property can't take it. */
    @Nullable
    @SuppressWarnings("unchecked")
    public synchronized StyleValue<T> at(float width, float height, float rem) {
        return at(width, height, rem, width, height);
    }

    /** As {@link #at(float, float, float)}, inside a container {@code across} by {@code down}. */
    @Nullable
    public StyleValue<T> at(float width, float height, float rem, float across, float down) {
        return at(width, height, rem, across, down, REFERENCE_SIBLINGS, REFERENCE_SIBLINGS);
    }

    /** As {@link #at(float, float, float, float, float)}, for the {@code index}th, from 1, of {@code count} siblings. */
    @Nullable
    @SuppressWarnings("unchecked")
    public synchronized StyleValue<T> at(float width, float height, float rem, float across, float down, int index,
                                         int count) {
        if (width != this.width || height != this.height || rem != this.rem || across != this.across
                || down != this.down || index != this.index || count != this.count) {
            this.across = across;
            this.down = down;
            this.width = width;
            this.height = height;
            this.rem = rem;
            this.index = index;
            this.count = count;
            String pixels = inPixels(rawValue, width, height, rem, across, down, index, count, property.name);
            if (shorthand == null) {
                boolean random = RANDOM.matcher(rawValue).find();
                // A whole number is rounded to before it is read, which would otherwise warn
                parsed = property.valueParser.parse(random && wholeNumbers() ? rounded(pixels) : pixels);
                if (parsed.compute() == null && (random || MATH.matcher(rawValue).find() || SIBLING.matcher(rawValue).find())) {
                    parsed = inRange(pixels);
                }
            } else {
                parsed = null;
                // As any declaration is read, so math and `em` in a longhand are held as they would be
                for (StyleRule.Declaration each : DeclarationParser.parseBlock(shorthand.name() + ": " + pixels)) {
                    if (each.property() == property) parsed = (StyleValue<T>) each.value();
                }
            }
        }
        return parsed;
    }

    /** As CSS takes math out of range: rounded where a whole number is asked for, and held at 0 where none below is. */
    private StyleValue<T> inRange(String pixels) {
        StyleValue<T> rounded = property.valueParser.parse(rounded(pixels));
        if (rounded.compute() != null) return rounded;
        StyleValue<T> held = property.valueParser.parse(NEGATIVE.matcher(pixels).replaceAll("0"));
        if (held.compute() != null) return held;
        // A grid line's `span` is at least 1, and `steps()` that jumps at neither end at least 2
        String raised = ZERO.matcher(CssMath.fold(NEGATIVE.matcher(pixels).replaceAll("0"))).replaceAll("1");
        StyleValue<T> one = property.valueParser.parse(raised);
        if (one.compute() != null) return one;
        StyleValue<T> two = property.valueParser.parse(ONE.matcher(raised).replaceAll("2"));
        if (two.compute() != null || property != StylePropertyRegistry.FONT_WEIGHT) return two;
        // A weight is 1 to 1000
        return property.valueParser.parse(pixels.startsWith("-") ? "1" : "1000");
    }

    private boolean wholeNumbers() {
        return property.type == Integer.class || property == StylePropertyRegistry.Z_INDEX;
    }

    private static String rounded(String pixels) {
        return FRACTION.matcher(pixels)
                .replaceAll(found -> Integer.toString(Math.round(Float.parseFloat(found.group()))));
    }

    /** Over a reference size, for whoever reads it with no document. */
    @Override
    @Nullable
    protected T doCompute(String raw) {
        StyleValue<T> at = at(800f, 600f, FontRelative.REFERENCE_FONT_SIZE);
        return at == null ? null : at.compute();
    }
}
