package com.crystalgui.conformance;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configurator;
import org.apache.logging.log4j.core.config.Property;
import org.junit.Test;

import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.PropertyAliases;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColorProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Whether CrystalGUI takes and refuses the CSS that a browser does, and makes of it what a browser does: the cases of
 * web-platform-tests' parsing pages. The cases are theirs, Copyright web-platform-tests contributors, BSD-3-Clause.
 *
 * <ul>
 *   <li>A value is read as a stylesheet reads it once the screen has a size.</li>
 *   <li>A shorthand and inheritance are compared as computed values, through the cascade.</li>
 *   <li>A selector or rule is taken when a stylesheet keeps it. How a browser writes it back isn't checked.</li>
 *   <li>Values as a browser writes them back, and computed values, aren't played.</li>
 * </ul>
 */
public class ReadingConformanceTest {

    /** Warnings logged since the last {@link #kept}: a stylesheet says what it drops, and nothing else. */
    private static int warned;

    private Set<String> inert;
    private int drawsNothing;

    @Test
    public void takesAndRefusesWhatChromeDoes() throws IOException {
        countWarnings();
        inert = inertProperties();
        Score score = new Score("reading");
        Recording.open("reading").forEach((page, test) -> {
            String kind = test.kind();
            if (kind.equals("computed")) {
                score.leaveOut("not played yet: computed");
            } else if (kind.equals("no-interpolation")) {
                score.leaveOut("not reading: the movement suite's");
            } else if (kind.equals("valid") ? "".equals(test.text("is")) : !test.chrome()) {
                score.leaveOut("Chrome fails it too");
            } else {
                switch (kind) {
                    case "valid", "invalid" -> value(score, page, test, kind.equals("valid"));
                    case "valid-selector", "forgiving-selector", "invalid-selector" -> selector(score, page, test);
                    case "valid-rule", "invalid-rule" -> rule(score, page, test);
                    case "shorthand" -> shorthand(score, page, test);
                    case "inherited", "not-inherited" -> inheritance(score, page, test, kind.equals("inherited"));
                    default -> score.leaveOut("not played yet: " + kind);
                }
            }
        });
        System.out.println("CONFORMANCE reading: of the right ones, " + drawsNothing + " are of properties that draw nothing");
        score.hold();
    }

    private void value(Score score, Recording.Page page, Recording.Case test, boolean valid) {
        String property = test.property(), value = test.value();
        score.check(page.path(), (valid ? "takes " : "refuses ") + property + ": " + value, () -> {
            boolean took = takes(property, value);
            if (took != valid) return took ? "taken" : "refused";
            counted(property);
            return null;
        });
    }

    private void selector(Score score, Recording.Page page, Recording.Case test) {
        boolean valid = !test.kind().startsWith("invalid");
        String selector = test.value();
        score.check(page.path(), (valid ? "takes selector " : "refuses selector ") + selector, () -> {
            StyleSheet sheet = kept(selector + " { color: red }");
            // A list with one bad selector is dropped whole in CSS, so keeping any of it is taking it
            boolean took = !sheet.getRules().isEmpty() && (!valid || warned == 0);
            return took == valid ? null : took ? "taken" : "refused";
        });
    }

    private void rule(Score score, Recording.Page page, Recording.Case test) {
        boolean valid = test.kind().equals("valid-rule");
        String rule = test.value();
        score.check(page.path(), (valid ? "takes rule " : "refuses rule ") + rule, () -> {
            boolean at = rule.trim().startsWith("@");
            // A style rule with an empty block is not kept, so it is given something to keep
            String css = at ? rule : rule.replaceFirst("\\{\\s*}", "{ color: red }");
            StyleSheet sheet = kept(css);
            // A declaration @position-try passes over is warned about, and the rule is still taken
            boolean took = css.startsWith("@position-try")
                    ? sheet.positionTry(css.substring("@position-try".length(), css.indexOf('{')).trim()) != null
                    : warned == 0 && (at ? !CssSyntax.rules(css).isEmpty() : !sheet.getRules().isEmpty());
            return took == valid ? null : took ? "taken" : "refused";
        });
    }

    private void shorthand(Score score, Recording.Page page, Recording.Case test) {
        String property = test.property(), value = test.value();
        JsonObject expect = test.all().getAsJsonObject("expect");
        score.check(page.path(), "expands " + property + ": " + value, () -> {
            if (!takes(property, value)) return "refused";
            StringBuilder longhands = new StringBuilder();
            List<String> names = new ArrayList<>();
            for (var each : expect.entrySet()) {
                String name = each.getKey(), one = first(each.getValue());
                if (!takes(name, one)) return "refuses its own " + name + ": " + one;
                longhands.append(name).append(": ").append(one).append(';');
                names.add(name);
            }
            UIDocument document = document("#actual { " + property + ": " + value + " } #expected { " + longhands + " }");
            // Each the only child of its parent, so sibling-index() is the same for both
            UIElement actual = new UIElement().setId("actual"), expected = new UIElement().setId("expected");
            element(document, "first").append(actual);
            element(document, "second").append(expected);
            document.update(800f, 600f);
            for (String name : names) {
                String problem = differs(name, actual, expected);
                if (problem != null) return problem;
            }
            counted(property);
            return null;
        });
    }

    /** Their assertions: unset, the initial value; with the parent's set, the parent's for an inherited property, else not it. */
    private void inheritance(Score score, Recording.Page page, Recording.Case test, boolean inherited) {
        String property = test.property(), other = test.value();
        JsonElement initial = test.all().get("expect");
        String what = property + (inherited ? " is inherited" : " isn't inherited");
        score.check(page.path(), what, () -> {
            boolean stated = initial != null && !initial.isJsonNull();
            if (stated && !takes(property, first(initial))) return "refuses its initial " + first(initial);
            if (!takes(property, other)) return "refuses " + other;
            // Their page, a container and the target in it: what they set as inline styles outranks its CSS
            String set = "#container#container { " + property + ": " + other + " }";
            String onTarget = "#target#target { " + property + ": %s }";
            UIElement initialised = target(page.css(), onTarget.formatted("initial"));
            if (stated) {
                String problem = differs(property, initialised, target(page.css(), onTarget.formatted(first(initial))));
                // Recorded from getComputedStyle, which reports some properties as used
                if (problem != null && !resolvesTo(page, initialised, property, first(initial))) return "initial: " + problem;
            }
            UIElement unset = target(page.css(), set + onTarget.formatted("unset"));
            String problem = differs(property, unset, inherited ? (UIElement) unset.parent() : initialised);
            // Not inherited is only that it isn't the parent's: `justify-items: legacy` comes to what the parent allows
            if (problem != null && (inherited || differs(property, unset, (UIElement) unset.parent()) == null)) {
                return "under a parent: " + problem;
            }
            UIElement told = target(page.css(), set + onTarget.formatted("inherit"));
            problem = differs(property, told, (UIElement) told.parent());
            if (problem != null) return "inherit: " + problem;
            counted(property);
            return null;
        });
    }

    /**
     * Whether {@code element}'s {@code property} is {@code used} once resolved against its box, as
     * {@code getComputedStyle} resolves sizes, origins and {@code currentcolor}.
     */
    private static boolean resolvesTo(Recording.Page page, UIElement element, String property, String used) {
        Box box = element.box();
        return switch (property) {
            case "width", "inline-size" -> box != null && px(box.contentBoxWidth()).equals(used);
            case "height", "block-size" -> box != null && px(box.contentBoxHeight()).equals(used);
            // `auto` is used as 0 here, and nothing else is
            case "min-width", "min-inline-size" -> used.equals("0px")
                    && element.computedStyle().get(LayoutProperties.MIN_WIDTH).isAuto();
            case "min-height", "min-block-size" -> used.equals("0px")
                    && element.computedStyle().get(LayoutProperties.MIN_HEIGHT).isAuto();
            case "perspective-origin", "transform-origin" -> {
                String[] at = used.replace("left ", "").replace("top ", "").split(" ");
                yield box != null && at.length == 2 && at[0].equals(px(box.width() / 2)) && at[1].equals(px(box.height() / 2));
            }
            case "column-rule-color" -> text(element, StylePropertyRegistry.byName(property)).equals("currentcolor")
                    && differs("color", element,
                    target(page.css(), "#target#target { color: " + used + " }")) == null;
            default -> false;
        };
    }

    private static String px(float value) {
        return rounded(Float.toString(value)).replaceFirst("\\.0$", "") + "px";
    }

    private static final String AHEM = "@font-face { font-family: Ahem; src: url(\"cguitest:fonts/Ahem.ttf\"); }";

    private static UIDocument document(String... sheets) {
        UIDocument document = new UIDocument();
        // Chrome's recording, so a browser's starting values
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        for (String css : sheets) {
            if (css == null) continue;
            // web-platform-tests' own test fonts, which a page links or names beside itself
            if (css.contains("Ahem")) document.styles().addStylesheet(StyleSheet.parse(AHEM));
            document.styles().addStylesheet(StyleSheet.parse(
                    css.replace("url(ahem-ex-500.otf)", "url(\"cguitest:fonts/ahem-ex-500.otf\")")));
        }
        return document;
    }

    private static UIElement element(UIDocument document, String id) {
        UIElement element = new UIElement().setId(id);
        document.append(element);
        return element;
    }

    private static final Pattern ROOT = Pattern.compile("(?<![\\w.#:-])(html|body)(?=\\s*[{,])");

    /** {@code #target} in {@code #container}, styled. */
    static UIElement target(String page, String more) {
        // The elements a page styles from above are its root here
        UIDocument document = document(page == null ? null : ROOT.matcher(page).replaceAll(":root"), more);
        UIElement target = new UIElement().setId("target");
        element(document, "container").append(target);
        document.update(800f, 600f);
        return target;
    }

    /**
     * {@code #target} among the elements of the page's own {@code body}, styled; as {@link #target(String, String)}
     * where the body has no {@code #target}.
     */
    static UIElement target(String page, String body, String more) {
        Markup.Tag root = new Markup.Tag("body");
        StringBuilder inline = new StringBuilder();
        if (body != null) Markup.of(body).appendTo(root, inline);
        UIElement target = byId(root, "target");
        if (target == null) return target(page, more);
        UIDocument document = document(page == null ? null : ROOT.matcher(page).replaceAll(":root"), inline.toString(), more);
        document.append(root);
        document.update(800f, 600f);
        return target;
    }

    private static UIElement byId(UIElement in, String id) {
        for (Object child : in.children()) {
            if (!(child instanceof UIElement each)) continue;
            if (id.equals(each.id())) return each;
            UIElement found = byId(each, id);
            if (found != null) return found;
        }
        return null;
    }

    /** Null where the two elements have the same computed {@code name}, longhand or shorthand. */
    static String differs(String name, UIElement actual, UIElement expected) {
        Shorthand shorthand = Shorthands.byName(name);
        List<StyleProperty<?>> longhands = new ArrayList<>();
        if (shorthand != null) longhands.addAll(shorthand.longhands());
        else if (StylePropertyRegistry.byName(name) != null) longhands.add(StylePropertyRegistry.byName(name));
        if (longhands.isEmpty()) return "no such property: " + name;
        for (StyleProperty<?> each : longhands) {
            String is = text(actual, each), should = text(expected, each);
            if (!is.equals(should)) return each.name + " " + is + ", not " + should;
        }
        return null;
    }

    private static final Map<String, String> UNWRITTEN = Map.of("transition-property", "all",
            "transition-duration", "0s", "transition-timing-function", "ease", "transition-delay", "0s",
            "transition-behavior", "normal", "grid-row-start", "auto", "grid-row-end", "auto",
            "grid-column-start", "auto", "grid-column-end", "auto");

    static <T> String text(UIElement element, StyleProperty<T> property) {
        // As getComputedStyle reports it: currentcolor is the colour it paints
        if (property instanceof StyleColorProperty color) return Integer.toHexString(element.computedStyle().argb(color));
        // Empty here where nobody wrote it: a part of `transition` leaves what the shorthand says, a grid line is `auto`
        Object value = element.computedStyle().get(property);
        String unwritten = UNWRITTEN.get(property.name);
        if (unwritten != null && (value instanceof List<?> items && items.isEmpty() || "".equals(value))) return unwritten;
        return rounded(property.write(element.computedStyle().get(property)));
    }

    private static final Pattern NUMBER = Pattern.compile("-?\\d*\\.\\d+(?:[eE]-?\\d+)?");

    /** As web-platform-tests rounds what it compares: two decimal places. */
    private static String rounded(String value) {
        Matcher number = NUMBER.matcher(value);
        StringBuffer out = new StringBuffer();
        while (number.find()) {
            String plain = new BigDecimal(number.group()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
            number.appendReplacement(out, plain.equals("-0") ? "0" : plain);
        }
        return number.appendTail(out).toString();
    }

    /** A test can name several ways a browser may write one value: the first. */
    static String first(JsonElement value) {
        return value.isJsonArray() ? value.getAsJsonArray().get(0).getAsString() : value.getAsString();
    }

    /** Whether one declaration is taken. A value no property reads is kept as one that comes to nothing, so it is asked. */
    static boolean takes(String property, String value) {
        // random() and sibling-index() are worked out for an element, so only a sheet can say what it takes
        if (value.contains("random(") || value.contains("sibling-")
                // and math over a screen unit is held to its range only as a sheet reads it
                || value.contains("sign(") && ViewportValue.uses(value)) {
            StyleSheet sheet = kept("a { " + property + ": " + value + " }");
            List<StyleRule.Declaration> read = sheet.getRules().stream().flatMap(rule -> rule.declarations().stream()).toList();
            // var() comes to something only on an element
            return warned == 0 && !read.isEmpty()
                    && read.stream().allMatch(each -> each.value() instanceof DeferredValue<?> || each.value().compute() != null);
        }
        if (ViewportValue.uses(value)) value = ViewportValue.inPixels(value, 800f, 600f, 20f);
        String css = property + ": " + value;
        // As element.style refuses it: a value that ends its own declaration, or says !important
        List<CssSyntax.Declaration> written = CssSyntax.declarations(css);
        if (written.size() != 1 || written.get(0).important()) return false;
        if (value.contains(";") && !written.get(0).value().contains(";")) return false;
        if (value.contains("}") && !written.get(0).value().contains("}")) return false;
        if (property.startsWith("--")) {
            StyleSheet sheet = kept("a { " + css + " }");
            return warned == 0 && !sheet.getRules().isEmpty();
        }
        List<StyleRule.Declaration> declared = DeclarationParser.parseBlock(css);
        for (StyleRule.Declaration each : declared) {
            StyleValue<?> read = each.value();
            // var() and the CSS-wide keywords come to something only on an element
            if (!(read instanceof DeferredValue<?>) && !(read instanceof CssWideValue<?>) && read.compute() == null) return false;
        }
        return !declared.isEmpty();
    }

    private static StyleSheet kept(String css) {
        warned = 0;
        return StyleSheet.parse(css);
    }

    private void counted(String property) {
        String name = PropertyAliases.canonical(property.toLowerCase(Locale.ROOT));
        Shorthand shorthand = Shorthands.byName(name);
        if (shorthand == null ? inert.contains(name)
                : shorthand.longhands().stream().allMatch(each -> inert.contains(each.name))) drawsNothing++;
    }

    private static Set<String> inertProperties() throws IOException {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                ReadingConformanceTest.class.getResourceAsStream("/conformance/reading-inert.txt"), StandardCharsets.UTF_8))) {
            return in.lines().filter(line -> !line.isBlank() && !line.startsWith("#")).collect(Collectors.toSet());
        }
    }

    /** Each refused value is a warning, and thousands are meant to be refused: they are counted and not printed. */
    static void countWarnings() {
        Configurator.setRootLevel(Level.OFF);
        Configurator.setAllLevels("", Level.OFF);
        Logger logger = (Logger) LogManager.getLogger(CrystalGuiCore.LOGGER.getName());
        Configurator.setLevel(logger.getName(), Level.WARN);
        logger.setAdditive(false);
        // Only this thread's: style workers parse ahead and warn while another value is being read here
        long reading = Thread.currentThread().getId();
        AbstractAppender counter = new AbstractAppender("conformance", null, null, false, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (event.getLevel() == Level.WARN && event.getThreadId() == reading) warned++;
            }
        };
        counter.start();
        logger.addAppender(counter);
    }
}
