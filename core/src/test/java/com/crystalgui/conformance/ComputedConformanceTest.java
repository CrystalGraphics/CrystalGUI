package com.crystalgui.conformance;

import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.TaffyDimension;
import com.crystalgui.style.ZoomedLengths;
import java.math.RoundingMode;
import java.io.IOException;
import java.lang.reflect.Method;
import java.math.MathContext;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.joml.Matrix4f;
import org.junit.Test;

import com.google.gson.JsonElement;

import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.layout.grid.GridTemplateValue;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgraphics.svg.parse.SvgPathData;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.transition.CssTimingFunction;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.TrackSizingFunction;

/**
 * Whether a value comes to what a browser computes it to: web-platform-tests' {@code test_computed_value} cases, from
 * the reading recording. A score of its own, never mixed with the reading one.
 *
 * <p>There is no {@code getComputedStyle}, so nothing is compared as text: {@code #target} is given the value and another
 * the answer their test expects, and the two have to compute alike. So a value we read wrong the same way as its own
 * answer passes, and how a browser writes one back isn't checked. A browser reports some values as layout used them,
 * so those are compared that way: {@code line-height} and the percentages of an origin in pixels, a grid's counted
 * {@code repeat()}s written out, and {@code rect()} and {@code xywh()} as their {@code inset()}. Where a value is kept
 * as written and two spellings mean one thing, what they mean is compared: an easing's curve, a range edge at its
 * default, a shadow's or rule's colours, a time's unit, an {@code em}, a path's commands, a named rotation axis, a
 * palette mix's omitted share, a {@code medium} rule, a polygon's default fill, the order of a font's settings, a border
 * shape's default boxes, a nested {@code calc()}, {@code pt}, a gradient's colour names. Where
 * their page accepts any of several answers, any of them passes.</p>
 */
public class ComputedConformanceTest {

    @Test
    public void computesWhatChromeDoes() throws IOException {
        ReadingConformanceTest.countWarnings();
        Score score = new Score("computed");
        Recording.open("reading").forEach((page, test) -> {
            if (!test.kind().equals("computed")) return;
            if (!test.chrome()) {
                score.leaveOut("Chrome fails it too");
                return;
            }
            if (test.all().has("pseudo")) {
                score.leaveOut("not played yet: a pseudo-element's");
                return;
            }
            String property = test.property(), value = test.value();
            score.check(page.path(), "computes " + property + ": " + value, () -> {
                if (!ReadingConformanceTest.takes(property, value)) return "refused";
                JsonElement expect = test.all().get("expect");
                List<JsonElement> answers = expect.isJsonArray() ? expect.getAsJsonArray().asList() : List.of(expect);
                // What the page's script had set by then, which the value is read under
                String above = test.text("above"), on = test.text("on"), inside = test.text("inside");
                String onTarget = (above == null ? "" : ":has(> #target):has(> #target) { " + above + " } ")
                        + (inside == null ? "" : inside.replace("%", "%%") + " ")
                        + "#target#target { " + (on == null ? "" : on.replace("%", "%%") + " ") + property + ": %s }";
                UIElement actual = ReadingConformanceTest.target(page.css(), page.body(), onTarget.formatted(value));
                String problem = null;
                for (JsonElement answer : answers) {
                    String expected = answer.getAsString();
                    String wrong = !ReadingConformanceTest.takes(property, expected) ? "refuses the answer " + expected
                            : differs(property, actual, ReadingConformanceTest.target(page.css(), page.body(), onTarget.formatted(expected)),
                            test.all().has("close"));
                    if (wrong == null) return null;
                    if (problem == null) problem = wrong;
                }
                return problem;
            });
        });
        score.hold();
    }

    private static String differs(String name, UIElement actual, UIElement expected, boolean close) {
        Shorthand shorthand = Shorthands.byName(name);
        List<StyleProperty<?>> longhands = new ArrayList<>();
        if (shorthand != null) longhands.addAll(shorthand.longhands());
        else if (StylePropertyRegistry.byName(name) != null) longhands.add(StylePropertyRegistry.byName(name));
        if (longhands.isEmpty()) return "no such property: " + name;
        for (StyleProperty<?> each : longhands) {
            String is = used(actual, each), should = used(expected, each);
            if (!is.equals(should) && !(close && near(is, should))) return each.name + " " + is + ", not " + should;
        }
        return null;
    }

    private static final Pattern HEX = Pattern.compile("#?[0-9A-Fa-f]{1,8}");

    /** Two colours a step of one of their eight bits apart or less, channel by channel. */
    private static boolean near(String is, String should) {
        if (!HEX.matcher(is).matches() || !HEX.matcher(should).matches() || is.length() != should.length()) return false;
        long a = Long.parseLong(is.substring(1), 16), b = Long.parseLong(should.substring(1), 16);
        for (int shift = 0; shift < 32; shift += 8) {
            if (Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)) > 1) return false;
        }
        return true;
    }

    private static <T> String used(UIElement element, StyleProperty<T> property) {
        T value = element.computedStyle().get(property);
        if (value instanceof List<?> items && property.name.endsWith("timing-function")) {
            return items.stream().map(item -> curve((String) item)).toList().toString();
        }
        if (value instanceof List<?> items && property.name.startsWith("animation-range-")) {
            String whole = property.name.endsWith("start") ? "0%" : "100%";
            float size = element.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            return items.stream().map(item -> edge(pixels((String) item, size), whole)).toList().toString();
        }
        if (property.name.equals("line-height")) {
            float size = element.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            float pixels = LineHeightValue.pixels((Float) value, size);
            // A browser's lengths are whole 64ths of a pixel, so two ways to one size differ in the last
            return Float.isNaN(pixels) ? "normal" : String.valueOf(Math.round(pixels * 10f) / 10f);
        }
        if (value instanceof ClipPath shape && rectangle(shape)) return edges(shape);
        if (value instanceof LengthPercent origin && property.name.contains("-origin")) {
            float of = property.name.endsWith("x") ? element.box().width() : element.box().height();
            return String.valueOf(Math.round(origin.resolve(of) * 10f) / 10f);
        }
        if (value instanceof DrawableAlign at) {
            return Math.round((at.xFactor() * element.box().width() + at.xOffset()) * 10f) / 10f + " "
                    + Math.round((at.yFactor() * element.box().height() + at.yOffset()) * 10f) / 10f;
        }
        if (value instanceof Transform transform) return matrix(transform, element);
        if (value instanceof GridTemplate grid) {
            // As laid out, which is what getComputedStyle answers for a grid
            GridTemplate laid = element.box() == null ? null : property.name.endsWith("columns")
                    ? element.box().gridColumns() : element.box().gridRows();
            return GridTemplateValue.write(laid != null ? laid : expanded(grid));
        }
        String text = pixels(paths(ReadingConformanceTest.text(element, property)),
                element.computedStyle().get(StylePropertyRegistry.FONT_SIZE));
        // A share and no pixels is the share
        text = NO_PIXELS.matcher(text).replaceAll("$1");
        // A share of the container, and `auto`, are answered with what layout made of them
        if (element.box() != null && (text.contains("%") || text.startsWith("calc") || text.startsWith("anchor")
                || text.equals("auto") || text.endsWith("-content"))) {
            String laid = laidOut(element.box(), property.name, text);
            if (laid != null) return laid;
        }
        // One sum of a share and pixels is written in either order
        if (value instanceof TaffyDimension size && size.isCalc() && text.startsWith("calc(")) {
            CalcExpression sum = size.getCalcExpression();
            return "calc " + sum.resolve(0f) + " " + sum.resolve(1000f);
        }
        if (property.name.endsWith("-shadow") || property.name.endsWith("rule-color") || property.name.equals("stroke-color")) {
            return colors(text, element.computedStyle().get(StylePropertyRegistry.COLOR));
        }
        // A rectangle kept as text, as offset-path keeps it
        if (text.matches("(inset|rect|xywh)\\(.*")) {
            ClipPath shape = ClipPath.parse(CssMath.fold(text));
            if (shape != null && rectangle(shape)) return edges(shape);
        }
        if (property.name.endsWith("rule-width")) return text.replace("medium", "3px");
        // As it is painted, which is in whole pixels, where a browser's computed value already is
        if (property.name.equals("outline-width") && text.endsWith("px")) {
            return (int) ZoomedLengths.lineWidth(Float.parseFloat(text.substring(0, text.length() - 2)), 1f) + "px";
        }
        if (property.name.startsWith("font-") && property.name.endsWith("-settings")) return settings(text);
        text = text.replace("polygon(nonzero, ", "polygon(");
        text = points(text).replace("symbols(symbolic ", "symbols(");
        if (text.contains("-gradient(")) text = colors(text, element.computedStyle().get(StylePropertyRegistry.COLOR));
        if (property.name.equals("border-shape")) return defaultBoxes(text.replace("(closest-side at 50% 50%)", "()"));
        // `auto` computes to no time where nothing drives the animation
        if (property.name.equals("animation-duration")) return seconds(text.replace("auto", "0s"));
        if (property.name.endsWith("duration") || property.name.endsWith("delay")) return seconds(text);
        // The long form of a keyword CSS writes short
        if (property.name.equals("text-emphasis-style")) return text.replace("filled ", "");
        if (property.name.equals("text-emphasis-position")) return text.replace(" right", "");
        if (property.name.equals("text-fit")) return text.replace(" consistent", "");
        if (property.name.equals("margin-trim")) {
            return text.replace("block-start block-end", "block").replace("block-end block-start", "block");
        }
        if (property.name.equals("contain")) {
            return text.replace("style layout paint", "content").replace("size content", "strict");
        }
        if (property.name.equals("text-size-adjust")) return text.replace("none", "100%");
        // A gradient a text property keeps as written is the same one `background-image` reads it as
        if ((property.name.equals("shape-outside") || property.name.equals("content")) && text.contains("-gradient(")) {
            // From the value as kept: paths() rounds, which turns an angle in radians
            String read = written(StylePropertyRegistry.BACKGROUND_IMAGE, pixels(raw(element, property),
                    element.computedStyle().get(StylePropertyRegistry.FONT_SIZE)));
            if (read != null) return roundAngles(read);
        }
        // A corner is one corner in either order
        if (text.contains("-gradient(to ")) {
            return text.replace("to top right", "to right top").replace("to bottom right", "to right bottom")
                    .replace("to top left", "to left top").replace("to bottom left", "to left bottom");
        }
        // A name is one name however it is escaped or quoted
        if (property.name.equals("animation-name") || property.name.startsWith("grid-")) {
            return CssParsingUtil.unescape(text).replace("\"", "");
        }
        if (property.name.startsWith("animation-range-") && text.equals("[0]")) return "[0px]";
        if (property.name.equals("filter")) return colors(text, element.computedStyle().get(StylePropertyRegistry.COLOR));
        // A name written as a string is that name, and a language tag's padding says nothing
        if (property.name.equals("animation-name")) return text.replaceAll("\"([\\w-]+)\"", "$1");
        if (property.name.equals("font-language-override")) return text.replace(" \"", "\"");
        if (property.name.equals("initial-letter")) return text.replaceFirst("^(drop|raise) ([\\d.]+)$", "$2 $1");
        if (property.name.equals("rotate")) return axis(text);
        if (property.name.equals("font-palette")) return shares(text);
        if (property.name.equals("dynamic-range-limit") && text.startsWith("dynamic-range-limit-mix(")) return range(text);
        return text;
    }

    /** {@code text} as {@code property} writes it, or null where it takes none of it. */
    private static <T> String raw(UIElement element, StyleProperty<T> property) {
        return property.write(element.computedStyle().get(property));
    }

    private static final Pattern DEGREES = Pattern.compile("(\\d+\\.\\d+)(deg|px)");
    private static final Pattern NO_PIXELS = Pattern.compile("calc\\((-?[\\d.]+%) \\+ 0px\\)");

    private static String roundAngles(String text) {
        return DEGREES.matcher(text).replaceAll(found -> new BigDecimal(found.group(1))
                .setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + found.group(2));
    }

    private static <T> String written(StyleProperty<T> property, String text) {
        T value = property.valueParser.parse(text).compute();
        return value == null ? null : property.write(value);
    }

    private static String laidOut(Box box, String name, String written) {
        Float pixels = switch (name) {
            case "padding-top" -> box.padding().top;
            case "padding-right" -> box.padding().right;
            case "padding-bottom" -> box.padding().bottom;
            case "padding-left" -> box.padding().left;
            case "margin-top" -> box.margin().top;
            case "margin-right" -> box.margin().right;
            case "margin-bottom" -> box.margin().bottom;
            case "margin-left" -> box.margin().left;
            case "width" -> box.contentBoxWidth();
            case "height" -> box.contentBoxHeight();
            case "min-width", "min-height" -> written.equals("auto") ? 0f : null;
            // A positioned box's resolved inset is from its containing block's padding edge
            case "left" -> box.placedIn() == null ? null : box.x() - box.placedIn().border().left - box.margin().left;
            default -> null;
        };
        return pixels == null ? null : BigDecimal.valueOf(Math.round(pixels * 100f), 2).stripTrailingZeros().toPlainString() + "px";
    }

    /** By tag, the last of a tag winning. */
    private static String settings(String text) {
        Map<String, String> byTag = new TreeMap<>();
        for (String each : text.split(",")) byTag.put(each.trim().split(" ")[0], each.trim());
        return String.join(", ", byTag.values());
    }

    private static boolean rectangle(ClipPath shape) {
        return shape.top() != null;
    }

    /** A rectangle's inset on each side, as pixels and a percentage: {@code calc()}s of one distance come out alike. */
    private static String edges(ClipPath shape) {
        ClipPath inset = shape.asInset();
        StringBuilder out = new StringBuilder("inset");
        for (LengthPercent edge : new LengthPercent[]{inset.top(), inset.right(), inset.bottom(), inset.left()}) {
            float pixels = edge.resolve(0f);
            out.append(' ').append(Math.round(pixels * 100f)).append('+').append(Math.round((edge.resolve(1000f) - pixels) * 10f));
        }
        for (LengthPercent radius : inset.round().radii()) {
            out.append(" r").append(Math.round(radius.resolve(0f) * 100f)).append('+')
                    .append(Math.round((radius.resolve(1000f) - radius.resolve(0f)) * 10f));
        }
        return out + " " + inset.box();
    }

    private static final Pattern EM = Pattern.compile("(?<![\\w.])(-?[\\d.]+)em\\b");

    private static String pixels(String text, float fontSize) {
        return EM.matcher(text).replaceAll(found -> new BigDecimal(found.group(1))
                .multiply(BigDecimal.valueOf(fontSize)).stripTrailingZeros().toPlainString() + "px");
    }

    /** What a transform comes to on the element's box, as getComputedStyle reports the matrix. */
    private static String matrix(Transform transform, UIElement element) {
        float[] values = transform.applyTo(new Matrix4f(), 0f, 0f, element.box().width(), element.box().height(), 0f, 0f)
                .get(new float[16]);
        StringBuilder out = new StringBuilder("matrix");
        for (float each : values) out.append(' ').append(Math.round(each * 1000f) / 1000f + 0f);
        return out.toString();
    }

    private static final Pattern POINTS = Pattern.compile("(?<![\\w.])(-?[\\d.]+)pt\\b");

    private static String points(String text) {
        return POINTS.matcher(text).replaceAll(found -> new BigDecimal(found.group(1))
                .multiply(BigDecimal.valueOf(4)).divide(BigDecimal.valueOf(3), MathContext.DECIMAL32)
                .stripTrailingZeros().toPlainString() + "px");
    }

    private static final Pattern SHAPE_AND_BOX = Pattern.compile("(\\w+\\([^)]*\\))(?: ([\\w-]+-box))?");

    /** Two shapes default to the border and padding boxes, one to the half border box; a shape written twice is once. */
    private static String defaultBoxes(String text) {
        List<String[]> shapes = new ArrayList<>();
        Matcher found = SHAPE_AND_BOX.matcher(text);
        while (found.find()) shapes.add(new String[]{found.group(1), found.group(2)});
        if (shapes.isEmpty()) return text;
        if (shapes.size() == 2 && Arrays.equals(shapes.get(0), shapes.get(1))) shapes.remove(1);
        if (shapes.size() == 2 && shapes.get(0)[0].equals(shapes.get(1)[0])
                && (shapes.get(0)[1] == null || shapes.get(0)[1].equals("border-box"))
                && (shapes.get(1)[1] == null || shapes.get(1)[1].equals("padding-box"))) {
            shapes.remove(1);
            shapes.get(0)[1] = null;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < shapes.size(); i++) {
            String usual = shapes.size() == 1 ? "half-border-box" : i == 0 ? "border-box" : "padding-box";
            String box = shapes.get(i)[1];
            out.append(i > 0 ? " " : "").append(shapes.get(i)[0]).append(box == null || box.equals(usual) ? "" : " " + box);
        }
        return out.toString();
    }

    private static final Pattern PATH = Pattern.compile("path\\((?:(nonzero|evenodd), )?\"([^\"]*)\"\\)");

    /** Each {@code path()}'s commands written absolute and alike. */
    private static String paths(String text) {
        return PATH.matcher(text).replaceAll(found -> {
            String data = SvgPathData.mix(found.group(2), found.group(2), 0f);
            return Matcher.quoteReplacement("path(" + (found.group(1) == null ? "" : found.group(1) + ", ") + '"'
                    + (data == null ? found.group(2) : absolute(data)) + "\")");
        });
    }

    private static final Pattern COMMAND = Pattern.compile("([a-zA-Z])([^a-zA-Z]*(?:[eE][-+]?\\d[^a-zA-Z]*)*)");

    private static String absolute(String data) {
        StringBuilder out = new StringBuilder();
        float x = 0, y = 0, startX = 0, startY = 0;
        for (Matcher found = COMMAND.matcher(data); found.find(); ) {
            char command = found.group(1).charAt(0), upper = Character.toUpperCase(command);
            out.append(upper);
            if (upper == 'Z') {
                x = startX;
                y = startY;
                continue;
            }
            String[] numbers = found.group(2).trim().split(" ");
            boolean relative = command != upper;
            float fromX = relative ? x : 0, fromY = relative ? y : 0;
            for (int i = 0; i < numbers.length; i++) {
                float value = Float.parseFloat(numbers[i]);
                if (upper == 'V') value += fromY;
                else if (upper == 'H') value += fromX;
                else if (upper != 'A') value += i % 2 == 0 ? fromX : fromY;
                else if (i >= 5) value += i == 5 ? fromX : fromY;
                out.append(i > 0 ? " " : "").append(value);
                if (upper == 'H' || i == numbers.length - 2 && upper != 'V') x = value;
                if (upper == 'V' || i == numbers.length - 1 && upper != 'H') y = value;
            }
            if (upper == 'M') {
                startX = x;
                startY = y;
            }
        }
        return out.toString();
    }

    private static final Pattern COLOR = Pattern.compile("rgba?\\([^)]*\\)|#[0-9a-fA-F]+|(?<![\\w-])[a-z]+(?![\\w(-])");

    private static final Pattern COLOR_FUNCTION =
            Pattern.compile("(?<![\\w-])(color-mix|color|rgba?|hsla?|hwb|lab|lch|oklab|oklch)\\(");

    /** Every colour in {@code text} as its hex, a function's included. */
    private static String colors(String text, int current) {
        StringBuilder out = new StringBuilder();
        Matcher function = COLOR_FUNCTION.matcher(text);
        int copied = 0;
        while (function.find(copied)) {
            int end = function.end();
            for (int depth = 1; end < text.length() && depth > 0; end++) {
                depth += text.charAt(end) == '(' ? 1 : text.charAt(end) == ')' ? -1 : 0;
            }
            String whole = text.substring(function.start(), end);
            Integer argb = CgCssColors.parse(whole.replaceAll("(?i)currentcolor", CgColor.toHex(current)));
            out.append(text, copied, function.start()).append(argb == null ? whole : CgColor.toHex(argb));
            copied = end;
        }
        return COLOR.matcher(out.append(text.substring(copied))).replaceAll(found -> {
            Integer argb = found.group().equals("currentcolor") ? Integer.valueOf(current) : CgCssColors.parse(found.group());
            return argb == null ? found.group() : CgColor.toHex(argb);
        });
    }

    private static final Pattern MILLIS = Pattern.compile("(?<![\\w.])(-?[\\d.]+)ms\\b");

    private static String seconds(String text) {
        return MILLIS.matcher(text).replaceAll(found -> new BigDecimal(found.group(1)).movePointLeft(3)
                .stripTrailingZeros().toPlainString() + "s");
    }

    /** {@code 0 -1 0 6.28rad} is {@code y -6.28rad}, and about {@code z} the axis goes unsaid. */
    private static String axis(String text) {
        String[] words = text.split(" ");
        if (words.length != 4) return text.startsWith("z ") ? text.substring(2) : text;
        for (int i = 0; i < 3; i++) {
            if (words[i].equals("0") || !words[(i + 1) % 3].equals("0") || !words[(i + 2) % 3].equals("0")) continue;
            String turn = words[i].startsWith("-") ? words[3].startsWith("-") ? words[3].substring(1) : "-" + words[3] : words[3];
            return i == 2 ? turn : (i == 0 ? "x " : "y ") + turn;
        }
        return text;
    }

    /** A range-limit mix as one share of each limit: nested mixes opened out, shares scaled to 100%. */
    private static String range(String text) {
        Map<String, Double> shares = new TreeMap<>();
        add(shares, text, 1);
        shares.values().removeIf(share -> share < 1e-6);
        return shares.size() == 1 ? shares.keySet().iterator().next() : shares.entrySet().stream()
                .map(each -> each.getKey() + " " + Math.round(each.getValue() * 1000) / 10.0).toList().toString();
    }

    private static void add(Map<String, Double> shares, String text, double weight) {
        if (!text.startsWith("dynamic-range-limit-mix(")) {
            shares.merge(text, weight, Double::sum);
            return;
        }
        List<String> parts = CssParsingUtil.splitTopLevelCommas(
                text.substring("dynamic-range-limit-mix(".length(), text.length() - 1));
        double[] written = parts.stream().mapToDouble(part -> {
            String share = part.substring(part.lastIndexOf(' ') + 1, part.length() - 1);
            return Double.parseDouble(share.replace("calc(", ""));
        }).toArray();
        double total = Arrays.stream(written).sum();
        for (int i = 0; i < written.length; i++) {
            String part = parts.get(i).trim();
            add(shares, part.substring(0, part.lastIndexOf(' ')).trim(), weight * written[i] / total);
        }
    }

    private static final Pattern MIX = Pattern.compile(
            "palette-mix\\(([^,()]+), ([\\w-]+)(?: ([\\d.]+)%)?, ([\\w-]+)(?: ([\\d.]+)%)?\\)");

    /** Each share written, and the hue's default way left unsaid. */
    private static String shares(String text) {
        Matcher mix = MIX.matcher(text.replaceAll("\\s+", " ").replace("in xyz,", "in xyz-d65,").replace(" shorter hue", ""));
        if (!mix.matches()) return text;
        double first = mix.group(3) != null ? Double.parseDouble(mix.group(3))
                : mix.group(5) != null ? 100 - Double.parseDouble(mix.group(5)) : 50;
        double second = mix.group(5) != null ? Double.parseDouble(mix.group(5)) : 100 - first;
        return mix.group(1) + " " + mix.group(2) + " " + first + " " + mix.group(4) + " " + second;
    }

    private static String edge(String item, String whole) {
        String[] words = item.trim().split("\\s+");
        for (int i = 0; i < words.length; i++) if (words[i].equals("0")) words[i] = "0px";
        item = String.join(" ", words);
        if (words.length == 2 && words[1].equals(whole)) return words[0];
        return words.length == 1 && words[0].equals(whole) ? "normal" : item;
    }

    /** An easing's output at a spread of inputs, so that two ways of writing one curve come out alike. */
    private static String curve(String easing) {
        try {
            Method parse = CssTimingFunction.class.getDeclaredMethod("parse", String.class);
            parse.setAccessible(true);
            CgEasing curve = (CgEasing) parse.invoke(null, easing);
            if (curve == null) return easing;
            StringBuilder out = new StringBuilder();
            for (int i = 0; i <= 40; i++) out.append(Math.round(curve.ease(i / 40f) * 1000f)).append(' ');
            return out.toString();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** {@code 1px repeat(2, 2px)} as {@code 1px 2px 2px}; left as it is where a line is named. */
    private static GridTemplate expanded(GridTemplate grid) {
        if (grid.subgrid() != null || grid.names().stream().anyMatch(names -> !names.isEmpty())) return grid;
        List<GridTemplateComponent> out = new ArrayList<>();
        for (GridTemplateComponent each : grid.components()) {
            GridRepetition repeat = each.isRepeat() ? each.getRepeat() : null;
            if (repeat == null || each.isAutoRepetition() || repeat.getLineNames().stream().anyMatch(names -> !names.isEmpty())) {
                out.add(each);
                continue;
            }
            for (int i = 0; i < repeat.getCount(); i++) {
                for (TrackSizingFunction track : repeat.getTracks()) out.add(GridTemplateComponent.single(track));
            }
        }
        return new GridTemplate(out, List.of());
    }
}
