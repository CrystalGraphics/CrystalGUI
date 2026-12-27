package com.crystalgui.conformance;

import dev.vfyjxf.taffy.style.TaffyPosition;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.shadow.Shadow;
import com.crystalgui.style.property.visual.rule.RuleList;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.motion.OffsetPath;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.joml.Matrix4f;
import org.junit.Test;

import com.crystalgui.style.CssMath;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;

/**
 * What a property comes to partway through a change, held to web-platform-tests' interpolation pages. Each moment is
 * played as they play it, by their {@code interpolation-testcommon.js}: a transition or an animation of 100 seconds,
 * begun 50 seconds ago, with a timing function that is at the moment asked for halfway through. What they write as an
 * inline style is a rule that outranks the page's own here. The cases are theirs, Copyright web-platform-tests
 * contributors, BSD-3-Clause.
 */
public class MovementConformanceTest {

    /** What an address in a recorded answer starts with. */
    private static final String ORIGIN = "http://127.0.0.1:63351";

    /** The two elements of a check, each in a container of the page's own template. */
    /** What Chrome starts a page with that differs here and reaches a value: its text is black. */
    private static final StyleSheet CHROMES = StyleSheet.parse("html { color: black; }");

    private static final String MOVED = "#moved#moved#moved", WANTED = "#wanted#wanted#wanted";

    /** The properties whose resolved value is the used one. */
    private static final Set<String> USED = Set.of("width", "height", "top", "right", "bottom", "left",
            "margin-top", "margin-right", "margin-bottom", "margin-left",
            "padding-top", "padding-right", "padding-bottom", "padding-left");

    private final Map<Recording.Page, StyleSheet> sheets = new HashMap<>();
    private final Map<Recording.Page, Markup> templates = new HashMap<>();

    @Test
    public void isWhereChromeIsAtEachMoment() throws IOException {
        Configurator.setRootLevel(Level.OFF);
        Configurator.setAllLevels("", Level.OFF);
        Score score = new Score("movement");
        Recording.open("movement").forEach((page, test) -> {
            JsonObject all = test.all();
            if (!all.has("checks")) {
                score.leaveOut("not a moment: the reading suite has it");
                return;
            }
            Change change = Change.of(test);
            for (JsonElement each : all.getAsJsonArray("checks")) {
                JsonObject check = each.getAsJsonObject();
                String read = check.has("property") ? check.get("property").getAsString() : test.property();
                String expect = check.get("expect").getAsString();
                for (int n = check.has("fail") ? check.getAsJsonObject("fail").size() : 0; n > 0; n--) score.leaveOut("Chrome fails it too");
                double at = check.get("at").getAsDouble();
                // A page that leaves the middle of an address out, or a bracket open: what Chrome itself answered has all of it
                String full = (expect.contains("/.../") || open(expect)) && check.has("is") ? check.get("is").getAsString() : expect;
                // Chrome's own answer, where the text expected of it is that written to two decimals
                String answered = check.has("is") ? check.get("is").getAsString() : expect;
                String finer = !answered.equals(expect) && halfway(answered, expect) ? answered : null;
                for (JsonElement passed : check.getAsJsonArray("pass")) {
                    String way = passed.getAsString();
                    String what = way + " " + change.said() + " at " + at + " is [" + expect + "]"
                            + (read.equals(test.property()) ? "" : " for " + read);
                    score.check(page.path(), what, () -> {
                        String unread = unread(test.property(), change.from(), change.to(), change.underlying());
                        if (unread == null) unread = unread(read, full);
                        String wrong = played(page, change, at, way, read, full);
                        if (wrong != null && finer != null && played(page, change, at, way, read, finer) == null) wrong = null;
                        // Their helper fails a case whose values the browser does not read, whatever came out
                        return unread == null ? wrong : "does not read [" + unread + "]: " + wrong;
                    });
                }
            }
        });
        score.hold();
    }

    /**
     * One case's change. {@code from} and {@code to} are null for a neutral keyframe, which is whatever the element has
     * without the animation; {@code underlying} is what it has, where the case says.
     */
    private record Change(String property, String from, String to, Composite fromAs, Composite toAs, String underlying,
                          String behavior, String root, String sheet) {

        static Change of(Recording.Case test) {
            JsonObject all = test.all();
            boolean composed = test.kind().equals("composition");
            End from = composed ? End.composed(all, "From") : new End(keyframe(all.get("from")), Composite.REPLACE);
            End to = composed ? End.composed(all, "To") : new End(keyframe(all.get("to")), Composite.REPLACE);
            return new Change(test.property(), from.value, to.value, from.as, to.as, test.text("underlying"), test.text("behavior"),
                    test.text("root"), test.text("sheet"));
        }

        String said() {
            String ends = "from " + as(fromAs) + "[" + from + "] to " + as(toAs) + "[" + to + "]";
            return property + (underlying == null ? "" : " over [" + underlying + "]") + " " + ends;
        }

        private static String as(Composite composite) {
            return composite == Composite.REPLACE ? "" : composite.name().toLowerCase(Locale.ROOT) + " ";
        }
    }

    private record End(String value, Composite as) {

        /** Their {@code addFrom}, {@code accumulateTo} and the like. */
        static End composed(JsonObject all, String end) {
            for (Composite each : Composite.values()) {
                String name = each.name().toLowerCase(Locale.ROOT) + end;
                if (all.has(name)) return new End(keyframe(all.get(name)), each);
            }
            return new End(null, Composite.REPLACE);
        }
    }

    private static String keyframe(JsonElement value) {
        // "" is what removes an inline style, so it is no keyframe either
        return value == null || value.isJsonNull() || value.isJsonObject() || value.getAsString().isEmpty() ? null : value.getAsString();
    }

    /** The first of {@code values} that {@code property} does not take, or null. */
    private static String unread(String property, String... values) {
        if (property.startsWith("--")) return null;
        for (String value : values) {
            // What is worked out per element cannot be asked of the parser alone
            if (value == null || CssWide.of(value) != null || ViewportValue.uses(value) || FONT_RELATIVE.matcher(value).find()) continue;
            if (!READ.computeIfAbsent(property + ": " + value, MovementConformanceTest::reads)) return value;
        }
        return null;
    }

    /** Asked of the same declaration thousands of times. */
    private static final Map<String, Boolean> READ = new HashMap<>();

    private static boolean reads(String css) {
        List<StyleRule.Declaration> declared = DeclarationParser.parseBlock(css);
        for (StyleRule.Declaration each : declared) {
            if (!css.contains("var(") && each.value().compute() == null) return false;
        }
        return !declared.isEmpty();
    }

    private String played(Recording.Page page, Change change, double at, String way, String read, String expect) {
        String property = change.property();
        boolean custom = read.startsWith("--");
        Shorthand shorthand = custom ? null : Shorthands.byName(read);
        List<StyleProperty<?>> longhands = new ArrayList<>();
        if (shorthand != null) longhands.addAll(shorthand.longhands());
        else if (!custom && StylePropertyRegistry.byName(read) != null) longhands.add(StylePropertyRegistry.byName(read));
        if (!custom && longhands.isEmpty()) return "no such property";

        StringBuilder css = new StringBuilder();
        if (change.underlying() != null) css.append(MOVED).append(" { ").append(declaration(property, change.underlying())).append(" }\n");
        String easing = easing(at);
        String timing = "-duration: 100s; %1$s-delay: -50s; %1$s-timing-function: " + easing + ";";
        if (way.startsWith("transition")) {
            css.append(MOVED).append(".before { ").append(declaration(property, change.from())).append(" }\n");
            css.append(MOVED).append(".then { transition-property: ").append(way.contains("all") ? "all" : property)
                    .append("; transition").append(timing.formatted("transition"));
            if (way.contains("discrete")) css.append(" transition-behavior: allow-discrete;");
            else if (change.behavior() != null) css.append(" transition-behavior: ").append(change.behavior()).append(';');
            // Last, as their inline style is: the value under test can be transition-duration itself
            css.append(' ').append(declaration(property, change.to())).append(" }\n");
        } else if (way.equals("animation")) {
            css.append("@keyframes moved { ").append(frame("from", property, change.from(), change.fromAs()))
                    .append(frame("to", property, change.to(), change.toAs())).append("}\n");
            css.append(MOVED).append(" { animation-name: moved; animation").append(timing.formatted("animation")).append(" }\n");
        }
        css.append(WANTED).append(" { ").append(declaration(read, asWritten(page, expect))).append(" }\n");

        UIDocument document = new UIDocument();
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.timeline().virtualClock(() -> 1_000_000_000L);
        document.styles().addStylesheet(CHROMES);
        document.styles().addStylesheet(sheets.computeIfAbsent(page, p -> StyleSheet.parse(p.css())));
        if (change.sheet() != null) document.styles().addStylesheet(StyleSheet.parse(change.sheet()));
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        Markup template = templates.computeIfAbsent(page, p -> Markup.template(p.body()));
        Markup.Tag body = new Markup.Tag("body");
        Markup.Tag html = new Markup.Tag("html");
        // What the page's script had set on its root element when it played this
        if (change.root() != null) for (String each : change.root().split(" ")) html.addClass(each);
        html.append(body);
        UIElement moved = target(body, template, "actual", "moved"), wanted = target(body, template, "expected", "wanted");
        document.append(html);
        if (way.startsWith("transition")) moved.addClass("before");
        document.update(800f, 600f);
        if (way.startsWith("transition")) {
            moved.removeClass("before").addClass("then");
        } else if (way.equals("animate")) {
            List<Keyframe> frames = new ArrayList<>();
            if (change.from() != null) frames.add(Keyframe.at(0).composite(change.fromAs()).set(property, change.from()));
            if (change.to() != null) frames.add(Keyframe.at(1).composite(change.toAs()).set(property, change.to()));
            Animation animation = moved.animate(frames, EffectTiming.of(100_000)
                    .fill(EffectTiming.Fill.FORWARDS).easing(TransitionSpec.parseTimingFunction(easing)));
            animation.pause();
            animation.currentTime(50_000);
        }
        document.update(800f, 600f);

        if (custom) return differs(rounded(moved.variable(read)), rounded(wanted.variable(read)));
        for (StyleProperty<?> each : longhands) {
            String wrong = differs(moved, wanted, each);
            if (wrong != null) return (shorthand == null ? "" : each.name + " ") + wrong;
        }
        return null;
    }

    private static boolean open(String value) {
        return value.chars().filter(c -> c == '(').count() != value.chars().filter(c -> c == ')').count();
    }

    /** Chrome answers an address in full; we keep it as written, which is beside the page or from its root. */
    private static String asWritten(Recording.Page page, String value) {
        if (!value.contains(ORIGIN)) return value;
        return value.replace(ORIGIN + "/" + page.path().substring(0, page.path().lastIndexOf('/') + 1), "").replace(ORIGIN, "");
    }

    private static String declaration(String property, String value) {
        return value == null ? "" : property + ": " + value + ";";
    }

    private static String frame(String at, String property, String value, Composite composite) {
        if (value == null) return "";
        String as = composite == Composite.REPLACE ? "" : " animation-composition: " + composite.name().toLowerCase(Locale.ROOT) + ";";
        return at + " { " + declaration(property, value) + as + " } ";
    }

    /** Their {@code createTargetContainer}. */
    private static UIElement target(UIElement body, Markup template, String className, String id) {
        Markup.Tag holder = new Markup.Tag("div"), container = new Markup.Tag("div");
        container.addClass("container");
        holder.append(container);
        body.append(holder);
        if (template != null) template.appendTo(container);
        UIElement target = find(container);
        if (target == null) target = container;
        target.addClass("target").addClass(className).setId(id);
        ((UIElement) target.parent()).addClass("parent");
        return target;
    }

    private static UIElement find(UIElement in) {
        for (Object child : in.children()) {
            if (!(child instanceof UIElement each)) continue;
            if (each.hasClass("target")) return each;
            UIElement found = find(each);
            if (found != null) return found;
        }
        return null;
    }

    /**
     * Compared by what the values mean, as the browser reads them back: it answers the used pixels for a box's size and
     * offsets and a matrix for {@code transform}, so both sides are worked out against the moved element's boxes. A
     * {@code calc()} elsewhere is worked out at two sizes, since {@code write} spells it {@code calc(...)}.
     */
    private static <T> String differs(UIElement moved, UIElement wanted, StyleProperty<T> property) {
        T is = moved.computedStyle().get(property), should = wanted.computedStyle().get(property);
        if (Objects.equals(is, should)) return null;
        // `repeat(2, red)` and `red, red` are the same rules
        if (is instanceof RuleList<?> a && should instanceof RuleList<?> b) {
            String x = rules(a, moved.computedStyle().get(StylePropertyRegistry.COLOR)),
                    y = rules(b, wanted.computedStyle().get(StylePropertyRegistry.COLOR));
            return x.equals(y) ? null : x + ", not " + y;
        }
        // A blend with `currentcolor` in it is read back resolved
        if (is instanceof StyleColor a && should instanceof StyleColor b && !(a.isCurrentColor() && b.isCurrentColor())) {
            return differs(Integer.toHexString(a.resolve(moved.computedStyle().get(StylePropertyRegistry.COLOR))),
                    Integer.toHexString(b.resolve(wanted.computedStyle().get(StylePropertyRegistry.COLOR))));
        }
        if (is instanceof ShadowList a && should instanceof ShadowList b) {
            String x = resolved(a, moved.computedStyle().get(StylePropertyRegistry.COLOR)),
                    y = resolved(b, wanted.computedStyle().get(StylePropertyRegistry.COLOR));
            if (x.equals(y)) return null;
        }
        if (is instanceof FilterList a && should instanceof FilterList b) {
            String x = a.toCg(moved.computedStyle().get(StylePropertyRegistry.COLOR)).toString(),
                    y = b.toCg(wanted.computedStyle().get(StylePropertyRegistry.COLOR)).toString();
            if (x.equals(y)) return null;
        }
        // `rect()`, `xywh()` and `inset()` are three ways to say one rectangle
        ClipPath cut = is instanceof OffsetPath path ? path.shape() : is instanceof ClipPath clip ? clip : null;
        ClipPath wantedCut = should instanceof OffsetPath path ? path.shape() : should instanceof ClipPath clip ? clip : null;
        if (cut != null && wantedCut != null && cut.top() != null && wantedCut.top() != null) {
            String wrong = differs(edges(cut, 100f), edges(wantedCut, 100f));
            return wrong != null ? wrong : differs(edges(cut, 1000f), edges(wantedCut, 1000f));
        }
        // Chrome keeps a weight in quarter units, so half a unit off is its rounding
        if (is instanceof FontWeight a && should instanceof FontWeight b && Math.abs(a.value() - b.value()) <= 0.5f) {
            return null;
        }
        String written = rounded(property.write(is)), wantedWritten = rounded(property.write(should));
        Box box = moved.box(), containing = box == null ? null : ((UIElement) moved.parent()).box();
        // A browser reads `width` and `height` back as the size used, so a keyword or calc-size() is compared by its box
        boolean wide = property.name.equals("width");
        if ((wide || property.name.equals("height")) && box != null && wanted.box() != null
                && (sized(is) || sized(should))) {
            return differs(rounded(String.valueOf(wide ? box.width() : box.height())),
                    rounded(String.valueOf(wide ? wanted.box().width() : wanted.box().height())));
        }
        if (property.name.equals("transform") && box != null) {
            return differs(matrix((Transform) is, box.width(), box.height()), matrix((Transform) should, box.width(), box.height()));
        }
        if (property.name.equals("translate")) {
            // Not read back as a matrix, but one at two sizes says whether two spellings move the same distance
            String wrong = differs(matrix((Transform) is, 100f, 70f), matrix((Transform) should, 100f, 70f));
            return wrong != null ? wrong : differs(matrix((Transform) is, 1000f, 700f), matrix((Transform) should, 1000f, 700f));
        }
        if (property.name.equals("rotate")) return differs(turn(written), turn(wantedWritten));
        if (box != null && property.name.equals("perspective-origin")) {
            return differs(position(written, box), position(wantedWritten, box));
        }
        if (box != null && property.name.startsWith("transform-origin-")) {
            float basis = property.name.endsWith("x") ? box.width() : box.height();
            return differs(worked(written, basis), worked(wantedWritten, basis));
        }
        if (containing != null && USED.contains(property.name)) {
            // A percentage is of the containing block: the padding box for what is positioned out of the flow
            boolean absolute = moved.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE;
            float basis = property.name.equals("height") || property.name.equals("top") || property.name.equals("bottom")
                    ? absolute ? containing.clientHeight() : containing.contentBoxHeight()
                    : absolute ? containing.clientWidth() : containing.contentBoxWidth();
            String used = pixels(is, basis), wantedUsed = pixels(should, basis);
            // A size or padding is never used below 0, whatever its calc() comes to
            boolean sized = property.name.equals("width") || property.name.equals("height") || property.name.startsWith("padding");
            if (used != null && wantedUsed != null) {
                return sized ? differs(used.replaceAll("^-.*px$", "0px"), wantedUsed.replaceAll("^-.*px$", "0px")) : differs(used, wantedUsed);
            }
        }
        String small = pixels(is, 100f), smallWanted = pixels(should, 100f);
        if (small != null && smallWanted != null) {
            String wrong = differs(small, smallWanted);
            return wrong != null ? wrong : differs(pixels(is, 1000f), pixels(should, 1000f));
        }
        if (written.contains("shape(") && halfway(canonical(property, is), canonical(property, should))) return null;
        if (written.contains("calc(") || wantedWritten.contains("calc(")) {
            String wrong = differs(worked(written, 100f), worked(wantedWritten, 100f));
            return wrong != null ? wrong : differs(worked(written, 1000f), worked(wantedWritten, 1000f));
        }
        // A path or shape has many spellings; blended with itself it is written the one way
        if (written.contains("path(") || written.contains("shape(")) {
            return differs(rounded(canonical(property, is)), rounded(canonical(property, should)));
        }
        return differs(current(written, moved), current(wantedWritten, wanted));
    }

    private static boolean sized(Object value) {
        return value instanceof TaffyDimension size && (CalcSize.is(size)
                || size.getType() != TaffyDimension.Type.LENGTH && size.getType() != TaffyDimension.Type.PERCENT && !size.isCalc());
    }

    private static String current(String written, UIElement element) {
        if (!written.contains("currentcolor")) return written;
        return written.replace("currentcolor", String.format("%08x", element.computedStyle().get(StylePropertyRegistry.COLOR))).trim();
    }

    private static <T> String canonical(StyleProperty<T> property, Object value) {
        T typed = property.type.cast(value);
        return property.write(property.getInterpolator().interpolate(typed, typed, 0.5f));
    }

    /**
     * Whether the two are one text but for numbers half a hundredth apart at most, where the wanted one is written to
     * two decimals: which of the two neighbours Chrome wrote is its float's to say.
     */
    private static boolean halfway(String ours, String wanted) {
        if (ours == null || wanted == null || !NUMBER.matcher(ours).replaceAll("#").equals(NUMBER.matcher(wanted).replaceAll("#"))) {
            return false;
        }
        Matcher mine = NUMBER.matcher(ours), theirs = NUMBER.matcher(wanted);
        while (mine.find() && theirs.find()) {
            if (Math.abs(Double.parseDouble(mine.group()) - Double.parseDouble(theirs.group())) > 0.00501) return false;
        }
        return true;
    }

    /** A shadow list with each {@code currentcolor} share read in the element's {@code color}. */
    private static String resolved(ShadowList list, int color) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Shadow each = list.get(i);
            out.append(rounded(each.x() + "px " + each.y() + "px " + each.blur() + "px " + each.spread() + "px "))
                    .append(Integer.toHexString(each.color().resolve(color))).append(each.inset() ? " inset, " : ", ");
        }
        return out.toString();
    }

    /**
     * A turn as its axis and angle in degrees, the angle never negative: {@code y -100deg}, {@code 0 1 0 -100deg} and
     * {@code 0 -1 0 100deg} are one.
     */
    private static String turn(String written) {
        String[] words = written.trim().split(" ");
        if (words.length == 1 && written.equals("none")) return written;
        String last = words[words.length - 1];
        Matcher angle = ANGLE.matcher(last);
        if (!angle.matches()) return written;
        double degrees = Double.parseDouble(angle.group(1)) * (angle.group(2).equals("rad") ? 180 / Math.PI : 1);
        double[] axis = {0, 0, 1};
        if (words.length == 2 && "xyz".contains(words[0])) axis = new double[] {words[0].equals("x") ? 1 : 0,
                words[0].equals("y") ? 1 : 0, words[0].equals("z") ? 1 : 0};
        else if (words.length == 4) for (int i = 0; i < 3; i++) axis[i] = Double.parseDouble(words[i]);
        else if (words.length != 1) return written;
        if (Math.abs(degrees) < 1e-3) return "0deg";
        double sign = degrees < 0 ? -1 : 1;
        return rounded(sign * axis[0] + " " + sign * axis[1] + " " + sign * axis[2] + " " + sign * degrees + "deg");
    }

    /** A position's two lengths in pixels of {@code box}, without the sides it names them from the start of. */
    private static String position(String written, Box box) {
        String lengths = written.replaceAll("\\b(left|top) ", "").trim();
        if (lengths.equals("center")) lengths = "50% 50%";
        lengths = lengths.replaceAll("\\bcenter\\b", "50%").replaceAll("\\b(left|top)\\b", "0%")
                .replaceAll("\\b(right|bottom)\\b", "100%");
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(lengths);
        return parts.size() == 2 ? worked(parts.get(0), box.width()) + " " + worked(parts.get(1), box.height()) : written;
    }

    /** {@code written} with each percentage taken of {@code basis} and its math worked out. */
    private static String worked(String written, float basis) {
        Matcher percent = PERCENT.matcher(written);
        StringBuffer out = new StringBuffer();
        while (percent.find()) {
            percent.appendReplacement(out, BigDecimal.valueOf(Double.parseDouble(percent.group(1)) * basis / 100).toPlainString() + "px");
        }
        return rounded(CssMath.fold(percent.appendTail(out).toString()));
    }

    /** A Taffy length in pixels, {@code %} and {@code calc()} against {@code basis}; null for anything else. */
    private static String pixels(Object value, float basis) {
        float px;
        if (value instanceof LengthPercentage v && (v.isLength() || v.isPercent() || v.isCalc())) {
            px = v.resolve(basis);
        } else if (value instanceof LengthPercentageAuto v && (v.isLength() || v.isPercent() || v.isCalc())) {
            px = v.resolveToOption(basis);
        } else if (value instanceof TaffyDimension v && (v.isLength() || v.isPercent() || v.isCalc())) {
            px = v.maybeResolve(basis);
        } else {
            return null;
        }
        return rounded(String.format(Locale.ROOT, "%.3f", px)) + "px";
    }

    /** How far in from each side of a {@code basis} square, the corners, and the box. */
    private static String edges(ClipPath clip, float basis) {
        float top = clip.top().resolve(basis), right = clip.right().resolve(basis);
        float bottom = clip.bottom().resolve(basis), left = clip.left().resolve(basis);
        if (clip.reading() == ClipPath.Reading.RECT) {
            right = basis - right;
            bottom = basis - bottom;
        } else if (clip.reading() == ClipPath.Reading.XYWH) {
            // Held as y, width, height, x
            right = basis - left - right;
            bottom = basis - top - bottom;
        }
        StringBuilder out = new StringBuilder("inset");
        for (float each : new float[] {top, right, bottom, left}) out.append(' ').append(String.format(Locale.ROOT, "%.2f", each));
        for (LengthPercent radius : clip.round().radii()) out.append(' ').append(String.format(Locale.ROOT, "%.2f", radius.resolve(basis)));
        return out.append(' ').append(clip.box()).toString();
    }

    private static String rules(RuleList<?> list, int current) {
        StringBuilder out = new StringBuilder();
        for (RuleList.Item<?> item : list.items()) {
            if (item.count() == RuleList.AUTO) out.append("auto[");
            for (int i = 0; i < Math.max(1, item.count()); i++) {
                for (Object value : item.values()) out.append(value instanceof StyleColor color
                        ? Integer.toHexString(color.resolve(current)) + " "
                        : rounded(value.toString()) + " ");
            }
            if (item.count() == RuleList.AUTO) out.append("] ");
        }
        return out.toString();
    }

    private static String matrix(Transform transform, float width, float height) {
        float[] cells = transform.applyTo(new Matrix4f(), 0f, 0f, width, height, 0f, 0f).get(new float[16]);
        StringBuilder out = new StringBuilder("matrix3d(");
        for (float each : cells) out.append(rounded(String.format(Locale.ROOT, "%.3f", each))).append(' ');
        return out.append(')').toString();
    }

    private static String differs(String is, String should) {
        return Objects.equals(is, should) ? null : is + ", not " + should;
    }

    /** Their {@code createEasing}: at {@code y} once half its time is up. */
    private static String easing(double y) {
        if (y == 0) return "steps(1, end)";
        if (y == 1) return "steps(1, start)";
        if (y == 0.5) return "linear";
        double b = (8 * y - 1) / 6;
        return "cubic-bezier(0, " + b + ", 1, " + b + ")";
    }

    private static final Pattern FONT_RELATIVE = Pattern.compile("[\\d.](?:r?em|r?lh|r?ex|r?ch|r?cap|r?ic)\\b");

    private static final Pattern PERCENT = Pattern.compile("(-?(?:\\d*\\.)?\\d+(?:[eE][+-]?\\d+)?)%");
    private static final Pattern ANGLE = Pattern.compile("(-?[\\d.]+(?:E-?\\d+)?)(deg|rad)");

    private static final Pattern NUMBER = Pattern.compile("-?\\d*\\.\\d+(?:[eE]-?\\d+)?");

    /** Their {@code roundNumbers}: two decimal places. */
    private static final BigDecimal HUGE = BigDecimal.valueOf(1e20);

    private static String rounded(String value) {
        if (value == null) return null;
        Matcher number = NUMBER.matcher(value.trim());
        StringBuffer out = new StringBuffer();
        while (number.find()) {
            BigDecimal exact = new BigDecimal(number.group());
            if (exact.abs().compareTo(HUGE) >= 0) exact = exact.round(new MathContext(6, RoundingMode.HALF_UP));
            String plain = exact.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
            number.appendReplacement(out, plain.equals("-0") ? "0" : plain);
        }
        return number.appendTail(out).toString();
    }
}
