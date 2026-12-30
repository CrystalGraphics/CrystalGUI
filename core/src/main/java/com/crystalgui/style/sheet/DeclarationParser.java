package com.crystalgui.style.sheet;

import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.FontUnits;
import com.crystalgui.style.property.FontRelativeValue;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.layout.WritingFlow;
import com.crystalgui.style.AnchorExpression;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.PropertyAliases;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.LegacyBoxProperties;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.VarText;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.function.BinaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns declarations into the properties they set: {@code name: value;} pairs, {@code !important}, shorthands and
 * {@code var()}, with no notion of selectors, rules or files.
 *
 * <pre>{@code
 * List<StyleRule.Declaration> declared = DeclarationParser.parseBlock("width: 80px; padding: 4px");   // five
 * }</pre>
 *
 * <ul>
 *   <li>A value that names a {@code var()} is a {@link DeferredValue}, as no element has been asked for its
 *       variables; its {@code compute()} is what its fallbacks come to.</li>
 *   <li>Custom properties, {@code --name}, are not with them: a rule keeps them apart, and {@link #parseVariables} reads a
 *       block's.</li>
 *   <li>{@code initial}, {@code inherit}, {@code unset} and {@code revert} go to every property, each of a shorthand's,
 *       and with {@code all} to every one there is ({@link CssWide}).</li>
 *   <li>A declaration that cannot be used is skipped, with a warning.</li>
 * </ul>
 *
 * <p>Apart from {@link StyleSheet}, which reads the user-agent sheet when its class loads and needs CrystalGraphics:
 * this is what a dedicated server parses an inline style with.</p>
 */
public final class DeclarationParser {

    private DeclarationParser() {
    }

    /** Parses a bare declaration block, no braces and no selector: an element's inline {@code style} text. */
    public static List<StyleRule.Declaration> parseBlock(String declarations) {
        List<StyleRule.Declaration> out = new ArrayList<>();
        for (CssSyntax.Declaration each : CssSyntax.declarations(declarations)) {
            if (!each.isCustom()) parse(out, each, SourcePlace.INLINE);
        }
        return out;
    }

    /**
     * As {@link #parseBlock}, for what is declared on an element through {@link ElementDeclarations}: a viewport unit
     * stays one, and is worked out with the element's rules.
     *
     * <pre>{@code
     * ElementDeclarations.hint(rect, DeclarationParser.parseAttribute("width: 50vw"));
     * }</pre>
     */
    public static List<StyleRule.Declaration> parseAttribute(String declarations) {
        List<StyleRule.Declaration> out = new ArrayList<>();
        for (CssSyntax.Declaration each : CssSyntax.declarations(declarations)) {
            if (!each.isCustom()) parse(out, each, SourcePlace.ATTRIBUTE);
        }
        return out;
    }

    /** The custom properties of a bare declaration block, {@code --name: value}, the last of a name winning. */
    public static Map<String, String> parseVariables(String declarations) {
        Map<String, String> out = new LinkedHashMap<>();
        if (!declarations.contains("--")) return out;
        for (CssSyntax.Declaration each : CssSyntax.declarations(declarations)) if (each.isCustom()) out.put(each.name(), each.value());
        return out;
    }

    /** Adds what an ordinary {@code declared} sets to {@code out}: nothing, one property, or a shorthand's. */
    static void parse(List<StyleRule.Declaration> out, CssSyntax.Declaration declared, SourcePlace place) {
        int from = out.size();
        parseNamed(out, declared, place);
        // An inline style has no cascade to turn it in, and reads as horizontal
        if (place == SourcePlace.INLINE || !WritingFlow.isLogical(PropertyAliases.canonical(declared.name().toLowerCase(Locale.ROOT)))) {
            return;
        }
        for (int i = from; i < out.size(); i++) out.set(i, out.get(i).asLogical());
    }

    /**
     * {@code env()} read where it is written: a safe-area inset is 0, as nothing here covers a window's edge, and any
     * other name is its fallback, or {@code unset} where it has none.
     */
    private static String environment(String value) {
        for (int at = value.toLowerCase(Locale.ROOT).indexOf("env("); at >= 0; at = value.toLowerCase(Locale.ROOT).indexOf("env(")) {
            int depth = 0, comma = -1, end = at + 3;
            for (; end < value.length(); end++) {
                char c = value.charAt(end);
                if (c == '(') depth++;
                else if (c == ')' && --depth == 0) break;
                else if (c == ',' && depth == 1 && comma < 0) comma = end;
            }
            if (end == value.length()) return value;
            String name = value.substring(at + 4, comma < 0 ? end : comma).trim();
            // Anything else stays as written, and is refused
            if (!name.matches("[-_a-zA-Z][-_a-zA-Z0-9]*(\\s+\\d+)*")) return value;
            String read;
            if (name.matches("(?i)safe-area(-max)?-inset-(top|right|bottom|left)")) read = "0px";
            else if (comma >= 0) read = value.substring(comma + 1, end).trim();
            else return "unset";
            value = value.substring(0, at) + read + value.substring(end + 1);
        }
        return value;
    }

    /** A function's name with escapes in it, as {@code r\gb(} is, read: the value parsers match it as written. */
    private static String functionNames(String value) {
        if (value.indexOf('\\') < 0 || value.indexOf('"') >= 0 || value.indexOf('\'') >= 0) return value;
        return ESCAPED_FUNCTION.matcher(value)
                .replaceAll(found -> Matcher.quoteReplacement(CssParsingUtil.unescape(found.group())));
    }

    private static final Pattern ESCAPED_FUNCTION = Pattern.compile(
            "(?:[\\w-]|\\\\(?:[0-9a-fA-F]{1,6}\\s?|[^0-9a-fA-F\\s]))*\\\\(?:[0-9a-fA-F]{1,6}\\s?|[^0-9a-fA-F\\s])[\\w-]*(?=\\()");

    private static void parseNamed(List<StyleRule.Declaration> out, CssSyntax.Declaration declared, SourcePlace place) {
        // A custom property never comes here: every other name ignores case
        String name = declared.name().toLowerCase(Locale.ROOT);
        String value = functionNames(closed(declared.value()));
        boolean important = declared.important();

        if (value.toLowerCase(Locale.ROOT).contains("env(")) value = environment(value);
        // Math that comes to one unit is that literal to everything that reads it
        // Math in `ex`, `ch` or `lh` is worked out once the element's font is known, not at their fallbacks here
        value = PropertyAliases.value(name, FontUnits.measured(value) ? value : CssMath.fold(value));
        CssWide keyword = CssWide.of(value);
        // On `color` itself, the current colour is the parent's
        if (keyword == null && name.equals("color") && value.equalsIgnoreCase("currentcolor")) keyword = CssWide.INHERIT;
        if (name.equals("all")) {
            if (keyword == null) {
                CrystalGuiCore.LOGGER.warn("{} takes initial, inherit, unset or revert, not '{}' — skipping declaration",
                        place.of(name), value);
                return;
            }
            for (StyleProperty<?> each : StylePropertyRegistry.all()) out.add(wide(each, keyword, important));
            return;
        }
        if (keyword != null) {
            Shorthand all = Shorthands.byName(name);
            StyleProperty<?> one = all == null ? StylePropertyRegistry.byName(name) : null;
            if (all != null) {
                for (StyleProperty<?> each : all.longhands()) out.add(wide(each, keyword, important));
                return;
            }
            if (one != null && (one.getAuthoredThrough() == null || PropertyAliases.target(name) != null)) {
                out.add(wide(one, keyword, important));
                return;
            }
        }

        if (keyword == null && mixesWide(value)) {
            CrystalGuiCore.LOGGER.warn("{} mixes a keyword such as inherit into '{}' — skipping declaration",
                    place.of(name), value);
            return;
        }

        // The old flexible box is a flex row; its axis is LegacyBoxProperties'
        if (name.equals("display") && value.matches("(?i)-webkit-(inline-)?box")) {
            out.add(declaration(LayoutProperties.DISPLAY, "flex", null, important, place));
            out.add(declaration(LegacyBoxProperties.WEBKIT_BOX_ORIENT, "horizontal", null, important, place));
            return;
        }

        if (brokenString(value)) {
            CrystalGuiCore.LOGGER.warn("{} has a string left open — skipping declaration",
                    place.of(name));
            return;
        }

        // The value types that read the functions serve properties that take neither
        if (name.equals("flex-basis") && AnchorExpression.mentions(value)
                || name.startsWith("margin") && value.toLowerCase(Locale.ROOT).contains("anchor(")) {
            CrystalGuiCore.LOGGER.warn("{} takes no anchor function: '{}' — skipping declaration", place.of(name), value);
            return;
        }

        VarText text = null;
        if (VarText.mayReference(value)) {
            text = VarText.parse(value);
            if (text == null) {
                CrystalGuiCore.LOGGER.warn("{} has a malformed var() in '{}' — skipping declaration", place.of(name), value);
                return;
            }
            if (!text.hasReferences()) text = null;
            else if (hasBadToken(value)) {
                CrystalGuiCore.LOGGER.warn("{} has a broken string or url() in '{}' — skipping declaration", place.of(name), value);
                return;
            }
        }

        if (text == null && MATH.matcher(declared.value()).find() && mathWhereItsTypeCannotGo(name, declared.value())) {
            CrystalGuiCore.LOGGER.warn("{} takes no such type where '{}' has one — skipping declaration",
                    place.of(name), declared.value());
            return;
        }

        // A shorthand expands here, at parse time, into longhands that share this declaration's origin,
        // specificity and order -- so the cascade decides ties exactly as a browser's expansion does.
        Shorthand shorthand = Shorthands.byName(name);
        // A viewport unit waits for the document's size; an inline style has no pass that would give it one
        boolean viewport = text == null && place != SourcePlace.INLINE && ViewportValue.uses(value);
        // A random() the property refuses reads as any other value it refuses
        if (viewport && shorthand == null && value.contains("random(")) {
            StyleProperty<?> randomised = StylePropertyRegistry.byName(name);
            viewport = randomised != null && takesRandom(randomised, value);
        }
        if (shorthand != null) {
            if (viewport) {
                if (!shorthand.expand(new ArrayList<>(), inReferenceFont(ViewportValue.inPixels(value, 800f, 600f, 20f)),
                        important)) {
                    CrystalGuiCore.LOGGER.warn("{} is '{}', which the shorthand does not take — skipping declaration",
                            place.of(name), value);
                    return;
                }
                for (StyleProperty<?> longhand : shorthand.longhands()) {
                    out.add(inViewport(longhand, shorthand, value, important));
                }
            } else if (text != null && shorthand.refuses(value)) {
                CrystalGuiCore.LOGGER.warn("{} is '{}', which the shorthand does not take — skipping declaration",
                        place.of(name), value);
            } else if (text != null) {
                out.addAll(DeferredValue.expand(shorthand, text, important, place));
            } else if (MATH.matcher(declared.value()).find() && !declared.value().contains("%")
                    && expandInFont(shorthand, out, declared.value(), important)) {
                // Math in em comes out of range only once the font size is known, as heldInRange has it
                return;
            } else if (!expands(shorthand, out, value, MATH.matcher(declared.value()).find(), important)
                    && !expandClamped(shorthand, out, declared.value(), important)
                    && !expandInFont(shorthand, out, declared.value(), important)) {
                CrystalGuiCore.LOGGER.warn("{} is '{}', which the shorthand does not take — skipping declaration",
                        place.of(name), value);
            }
            return;
        }

        StyleProperty<?> property = StylePropertyRegistry.byName(name);
        if (property == null) {
            CrystalGuiCore.LOGGER.warn("{} is no style property — skipping declaration", place.of(name));
            return;
        }
        // A property a shorthand owns stays resolvable by name — it still cascades, inherits and
        // serialises under it — but a sheet may not write it, so there is one spelling to learn.
        // (a legacy longhand such as `-webkit-transform-origin-x` is written by name, as the web does)
        if (property.getAuthoredThrough() != null && PropertyAliases.target(name) == null) {
            CrystalGuiCore.LOGGER.warn("{} is not written directly — use the '{}' shorthand", place.of(name),
                    property.getAuthoredThrough());
            return;
        }
        if (text == null && !viewport && MATH.matcher(declared.value()).find()) value = clamped(property, declared.value(), value);
        StyleRule.Declaration read = viewport ? inViewport(property, null, value, important)
                : declaration(property, value, text, important, place);
        if (!viewport && text == null && MATH.matcher(declared.value()).find() && read.value() instanceof FontRelative<?> em
                && em.isFontRelative() && (!value.contains("%") || value.startsWith("circle(") || value.startsWith("ellipse("))
                && FontRelative.mentionsEm(value)) {
            read = heldInRange(property, value, important);
        } else if (!viewport && text == null && (FontRelative.mentionsEm(value) || FontUnits.measured(value))
                && !(read.value() instanceof FontRelative<?>)
                && (property == WebCompat.SHAPE_MARGIN || property == WebCompat.SHAPE_OUTSIDE
                || property == WebCompat.COLUMN_HEIGHT)
                && readsInFont(property, declared.value())) {
            // Kept as text, and computed to pixels as CSS computes them
            read = heldInRange(property, value, important);
        } else if (!viewport && text == null && FontRelative.mentionsEm(value) && read.value().compute() == null
                && readsInFont(property, declared.value())) {
            // em the parser cannot read itself, such as math that mixes it with pixels
            read = heldInRange(property, value, important);
        }
        out.add(read);
    }

    /*
     * CSS takes math that comes out of range and clamps it, so `calc(-10)` is 0 where a literal -10 is refused. The
     * ranges are the parsers', so a value they refused is read again with what its math came to held at 0, then 1.
     */
    private static final int[] FLOORS = {0, 1};

    private static final Pattern MATH = Pattern.compile("(?i)(?<![\\w-])(?:calc|min|max|clamp)\\(");

    private static final Pattern STEPS = Pattern.compile("(?<=steps\\()(?:-\\d+|0)(?=[,)])");

    /** Math a range is held for: {@link #MATH}, and {@code sign()}. */
    private static final Pattern COMPUTES = Pattern.compile("(?i)(?<![\\w-])(?:calc|min|max|clamp|sign)\\(");

    private static final Pattern LITERAL = Pattern.compile("(-?[\\d.]+(?:e[+-]?\\d+)?)([a-zA-Z%]*)");

    private static String clamped(StyleProperty<?> property, String written, String folded) {
        if (property.valueParser.parse(folded).compute() != null) return folded;
        String within = within(written);
        if (!within.equals(folded) && property.valueParser.parse(within).compute() != null) return within;
        String whole = whole(written);
        if (!whole.equals(folded) && property.valueParser.parse(whole).compute() != null) return whole;
        for (int floor : FLOORS) {
            String held = atLeast(written, floor);
            if (!held.equals(folded) && property.valueParser.parse(held).compute() != null) return held;
        }
        return folded;
    }

    /**
     * Whether math in {@code written} has a type its place refuses, which folding hides: {@code max(0)} reads as the
     * {@code 0} a length may be written as, and {@code sign(50%)} as a number wherever it is. Asked with a literal of
     * that type in the math's place: a 1, which only a place for numbers takes, or a {@code 1%}.
     */
    private static boolean mathWhereItsTypeCannotGo(String name, String written) {
        String numbers = replaced(written, (math, result) -> NUMBER.matcher(result).matches() ? "1" : result);
        String percents = replaced(written, (math, result) ->
                math.contains("sign(") && math.contains("%") && !result.endsWith("%") ? "1%" : result);
        return refusedAs(name, written, numbers) || refusedAs(name, written, percents);
    }

    private static boolean refusedAs(String name, String written, String asked) {
        String probe = CssMath.fold(asked), folded = CssMath.fold(written);
        if (probe.equals(folded)) return false;
        Shorthand shorthand = Shorthands.byName(name);
        if (shorthand != null) {
            return !shorthand.expand(new ArrayList<>(), probe, false)
                    && shorthand.expand(new ArrayList<>(), folded, false);
        }
        StyleProperty<?> property = StylePropertyRegistry.byName(name);
        return property != null && property.valueParser.parse(probe).compute() == null
                && property.valueParser.parse(folded).compute() != null;
    }

    private static final Pattern NUMBER = Pattern.compile("-?[\\d.]+(?:e[+-]?\\d+)?");

    private static boolean expandClamped(Shorthand shorthand, List<StyleRule.Declaration> out, String written,
                                         boolean important) {
        if (!MATH.matcher(written).find()) return false;
        if (expands(shorthand, out, within(written), true, important)) return true;
        if (expands(shorthand, out, whole(written), true, important)) return true;
        for (int floor : FLOORS) {
            if (expands(shorthand, out, atLeast(written, floor), true, important)) return true;
        }
        return false;
    }

    /** {@code value} folded, a number its math came to rounded: CSS rounds math where a whole number is wanted. */
    private static String whole(String value) {
        return replaced(value, (math, result) -> {
            Matcher literal = LITERAL.matcher(result);
            if (!literal.matches() || !literal.group(2).isEmpty()) return result;
            return Integer.toString(Math.round(Float.parseFloat(literal.group(1))));
        });
    }

    /**
     * {@code value} folded, its math held to the two ranges with a top: an oblique angle's, 90 degrees either way, and
     * a font weight's 1000.
     */
    private static String within(String value) {
        return replaced(value, (math, result) -> {
            Matcher literal = LITERAL.matcher(result);
            if (!literal.matches()) return result;
            float number = Float.parseFloat(literal.group(1));
            if (literal.group(2).equals("deg") && Math.abs(number) > 90) return number < 0 ? "-90deg" : "90deg";
            return literal.group(2).isEmpty() && number > 1000 ? "1000" : result;
        });
    }

    /** {@code value} folded, a math function that came to less than {@code floor} written as {@code floor}. */
    private static String atLeast(String value, int floor) {
        return replaced(value, (math, result) -> {
            Matcher literal = LITERAL.matcher(result);
            return literal.matches() && Float.parseFloat(literal.group(1)) < floor ? floor + literal.group(2) : result;
        });
    }

    /** {@code value}, each math function in it replaced by what {@code with} makes of it and what it folds to. */
    private static String replaced(String value, BinaryOperator<String> with) {
        StringBuilder out = new StringBuilder();
        Matcher found = MATH.matcher(value);
        int copied = 0;
        while (copied < value.length() && found.find(copied)) {
            int end = found.end();
            for (int depth = 1; end < value.length() && depth > 0; end++) {
                char c = value.charAt(end);
                depth += c == '(' ? 1 : c == ')' ? -1 : 0;
            }
            String math = value.substring(found.start(), end);
            out.append(value, copied, found.start()).append(with.apply(math, CssMath.fold(math)));
            copied = end;
        }
        return out.append(value.substring(copied)).toString();
    }

    private static final Pattern WIDE = Pattern.compile("(?i)initial|inherit|unset|revert|revert-layer|revert-rule");

    /** A {@link CssWide} keyword is a whole value, never one item or word of it. */
    private static boolean mixesWide(String value) {
        if (!WIDE.matcher(value).find()) return false;
        List<String> items = CssParsingUtil.splitTopLevelCommas(value);
        for (String item : items) {
            List<String> words = CssParsingUtil.splitTopLevelSpaces(item);
            if (items.size() == 1 && words.size() == 1) return false;
            for (String word : words) {
                if (WIDE.matcher(word).matches()) return true;
            }
        }
        return false;
    }

    /** A string left open voids its declaration, as CSS voids one its line ended: the sheet's split drops the break. */
    private static boolean brokenString(String value) {
        char quote = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') i++;
            else if (quote == 0 && (c == '"' || c == '\'')) quote = c;
            else if (c == quote) quote = 0;
        }
        return quote != 0;
    }

    private static <T> boolean takesRandom(StyleProperty<T> property, String value) {
        return new ViewportValue<>(property, null, value).compute() != null;
    }

    private static <T> StyleRule.Declaration inViewport(StyleProperty<T> property, @Nullable Shorthand shorthand,
                                                        String value, boolean important) {
        return new StyleRule.Declaration(property, new ViewportValue<>(property, shorthand, value), important);
    }

    /** Math in {@code em} comes out of range only once the font size is known, and is clamped there. */
    private static <T> StyleRule.Declaration heldInRange(StyleProperty<T> property, String value, boolean important) {
        return new StyleRule.Declaration(property,
                new FontRelativeValue<>(value, pixels -> held(property, pixels)), important);
    }

    /** Whether {@code written} is a value once its em are pixels. Only math is held to the property's range. */
    private static <T> boolean readsInFont(StyleProperty<T> property, String written) {
        String pixels = FontRelative.inPixels(written, FontRelative.REFERENCE_FONT_SIZE);
        return COMPUTES.matcher(written).find() ? held(property, pixels) != null
                : property.valueParser.parse(pixels).compute() != null;
    }

    /** What {@code pixels} comes to, its math held to the property's range where that takes it, or null. */
    @Nullable
    private static <T> T held(StyleProperty<T> property, String pixels) {
        T computed = property.valueParser.parse(CssMath.fold(pixels)).compute();
        // One alone first: a gradient's radius is held without moving a centre left of its box
        for (Matcher negative = NEGATIVE.matcher(pixels); computed == null && negative.find(); ) {
            computed = property.valueParser.parse(pixels.substring(0, negative.start()) + "0"
                    + pixels.substring(negative.end())).compute();
        }
        // The last first: a shadow's blur follows its offsets, which may be negative
        for (String zeroed = atZero(pixels); computed == null && zeroed != null; zeroed = atZero(zeroed)) {
            computed = property.valueParser.parse(zeroed).compute();
        }
        if (computed == null && MATH.matcher(pixels).find()) {
            computed = property.valueParser.parse(clamped(property, pixels, CssMath.fold(pixels))).compute();
            // `steps()` that jumps at neither end takes at least 2
            if (computed == null) computed = property.valueParser.parse(atLeast(pixels, 2)).compute();
        }
        // `em` math arrives folded, so a step count below its floor is only a number by now
        for (int floor = 1; computed == null && floor <= 2; floor++) {
            computed = property.valueParser.parse(STEPS.matcher(pixels).replaceAll(String.valueOf(floor))).compute();
        }
        return computed;
    }

    private static boolean waitsForTheFont(String value) {
        return value.indexOf('(') >= 0 && FontRelative.mentionsEm(value);
    }

    private static String inReferenceFont(String value) {
        return waitsForTheFont(value) ? CssMath.fold(FontRelative.inPixels(value, FontRelative.REFERENCE_FONT_SIZE)) : value;
    }

    /** As {@link Shorthand#expand}, but false too where math left a longhand with nothing, so it is read another way. */
    private static boolean expands(Shorthand shorthand, List<StyleRule.Declaration> out, String value, boolean math,
                                   boolean important) {
        List<StyleRule.Declaration> made = new ArrayList<>();
        if (!shorthand.expand(made, value, important)) return false;
        if (math || waitsForTheFont(value)) {
            for (StyleRule.Declaration each : made) {
                if (!(each.value() instanceof CssWideValue<?>) && each.value().compute() == null) return false;
            }
        }
        out.addAll(made);
        return true;
    }

    /** A shorthand whose math mixes em and pixels, expanded again against each element's font size. */
    private static boolean expandInFont(Shorthand shorthand, List<StyleRule.Declaration> out, String written,
                                        boolean important) {
        if (!FontRelative.mentionsEm(written)) return false;
        float size = FontRelative.REFERENCE_FONT_SIZE;
        boolean reads = COMPUTES.matcher(written).find()
                ? expandAt(shorthand, new ArrayList<>(), written, size, important)
                : expands(shorthand, new ArrayList<>(), FontRelative.inPixels(written, size), true, important);
        if (!reads) {
            return false;
        }
        for (StyleProperty<?> longhand : shorthand.longhands()) out.add(atFont(longhand, shorthand, written, important));
        return true;
    }

    private static boolean expandAt(Shorthand shorthand, List<StyleRule.Declaration> out, String written, float fontSize,
                                    boolean important) {
        String pixels = FontRelative.inPixels(written, fontSize);
        if (expands(shorthand, out, CssMath.fold(pixels), true, important)
                || expandClamped(shorthand, out, pixels, important)) {
            return true;
        }
        for (String held = atZero(CssMath.fold(pixels)); held != null; held = atZero(held)) {
            if (expands(shorthand, out, held, true, important)) return true;
        }
        return false;
    }

    /** {@code pixels} with its last negative length at 0, or null with none: the last first, as a shadow's blur is. */
    @Nullable
    private static String atZero(String pixels) {
        Matcher negative = NEGATIVE.matcher(pixels);
        int at = -1, end = -1;
        while (negative.find()) {
            at = negative.start();
            end = negative.end();
        }
        return at < 0 ? null : pixels.substring(0, at) + "0" + pixels.substring(end);
    }

    @SuppressWarnings("unchecked")
    private static <T> StyleRule.Declaration atFont(StyleProperty<T> property, Shorthand shorthand, String written,
                                                    boolean important) {
        return new StyleRule.Declaration(property, new FontRelativeValue<>(written, pixels -> {
            List<StyleRule.Declaration> made = new ArrayList<>();
            // Already in pixels, so the size given changes nothing
            if (!expandAt(shorthand, made, pixels, FontRelative.REFERENCE_FONT_SIZE, important)) return null;
            for (StyleRule.Declaration each : made) {
                if (each.property() == property) return (T) each.value().compute();
            }
            return null;
        }), important);
    }

    private static final Pattern NEGATIVE = Pattern.compile("(?<![\\w.])-[\\d.]+(?=px|%)");

    private static <T> StyleRule.Declaration wide(StyleProperty<T> property, CssWide keyword, boolean important) {
        return new StyleRule.Declaration(property, new CssWideValue<>(keyword), important);
    }

    private static <T> StyleRule.Declaration declaration(StyleProperty<T> property, String value, @Nullable VarText text,
                                                         boolean important, SourcePlace place) {
        return new StyleRule.Declaration(property,
                text == null ? property.valueParser.parse(value) : DeferredValue.of(property, text, place), important);
    }

    /** The variable a custom {@code declared} defines, or null when a {@code var()} in it is malformed. */
    @Nullable
    static StyleRule.Variable variable(CssSyntax.Declaration declared, SourcePlace place) {
        VarText text = VarText.parse(declared.value());
        if (text != null) return new StyleRule.Variable(declared.name(), text, declared.important());
        CrystalGuiCore.LOGGER.warn("{} has a malformed var() in '{}' — skipping declaration",
                place.of(declared.name()), declared.value());
        return null;
    }
    /** CSS closes what a sheet or a style attribute leaves open at its end, as {@code paint(mypaint}. */
    private static String closed(String value) {
        int open = 0;
        CssTokenizer tokens = new CssTokenizer(value, false);
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type() == CssToken.FUNCTION || tokens.type() == CssToken.LEFT_PARENTHESIS) open++;
            else if (tokens.type() == CssToken.RIGHT_PARENTHESIS) open--;
            // A stray brace is an error, which no closing mends
            else if (tokens.type() == CssToken.LEFT_BRACE || tokens.type() == CssToken.RIGHT_BRACE) return value;
        }
        return open > 0 ? value + ")".repeat(open) : value;
    }

    private static boolean hasBadToken(String value) {
        CssTokenizer tokens = new CssTokenizer(value, false);
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type() == CssToken.BAD_URL || tokens.type() == CssToken.BAD_STRING) return true;
        }
        return false;
    }
}
