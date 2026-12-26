package com.crystalgui.conformance;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.Test;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * What a property comes to partway through a change, held to web-platform-tests' interpolation pages. Each moment is
 * played as they play it: a transition or an animation of 100 seconds, begun 50 seconds ago, with a timing function that is
 * at the moment asked for halfway through. The cases are theirs, Copyright web-platform-tests contributors, BSD-3-Clause.
 */
public class MovementConformanceTest {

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
            String from = keyframe(all.get("from")), to = keyframe(all.get("to"));
            for (JsonElement each : all.getAsJsonArray("checks")) {
                JsonObject check = each.getAsJsonObject();
                String read = check.has("property") ? check.get("property").getAsString() : test.property();
                String expect = check.get("expect").getAsString();
                for (int n = check.has("fail") ? check.getAsJsonObject("fail").size() : 0; n > 0; n--) score.leaveOut("Chrome fails it too");
                for (JsonElement passed : check.getAsJsonArray("pass")) {
                    String way = passed.getAsString();
                    if (way.equals("animate") || test.kind().equals("composition") || test.kind().equals("not-animatable")) {
                        score.leaveOut("not played yet: " + (way.equals("animate") ? "animate()" : test.kind()));
                        continue;
                    }
                    double at = check.get("at").getAsDouble();
                    String what = way + " " + test.property() + " from [" + from + "] to [" + to + "] at " + at + " is [" + expect + "]"
                            + (read.equals(test.property()) ? "" : " for " + read);
                    score.check(page.path(), what, () -> played(page, test.property(), from, to, at, way, read, expect));
                }
            }
        });
        score.hold();
    }

    /** Null for a neutral keyframe, which is whatever the element has without the animation. */
    private static String keyframe(JsonElement value) {
        return value == null || value.isJsonNull() || value.isJsonObject() ? null : value.getAsString();
    }

    private static String played(Recording.Page page, String property, String from, String to, double at, String way, String read,
                                 String expect) {
        Shorthand shorthand = Shorthands.byName(read);
        List<StyleProperty<?>> longhands = new ArrayList<>();
        if (shorthand != null) longhands.addAll(shorthand.longhands());
        else if (StylePropertyRegistry.byName(read) != null) longhands.add(StylePropertyRegistry.byName(read));
        if (longhands.isEmpty()) return "no such property";
        String given = from == null ? "" : property + ": " + from + ";", then = to == null ? "" : property + ": " + to + ";";
        String timing = "-duration: 100s; %1$s-delay: -50s; %1$s-timing-function: " + easing(at) + ";";
        // Written so that they outrank the page's own rules, as its inline styles do
        String css = way.equals("animation")
                ? "@keyframes moved { from { " + given + " } to { " + then + " } }"
                  + "#moved#moved#moved { animation-name: moved; animation" + timing.formatted("animation") + " }"
                : "#moved#moved#moved { " + given + " }"
                  + "#moved#moved#moved.then { " + (to == null && from != null ? property + ": revert-layer;" : then)
                  + " transition-property: " + (way.contains("all") ? "all" : property) + "; transition" + timing.formatted("transition")
                  + (way.contains("discrete") ? " transition-behavior: allow-discrete;" : "") + " }";
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> 1_000_000_000L);
        document.styles().addStylesheet(StyleSheet.parse(page.css()));
        document.styles().addStylesheet(StyleSheet.parse(css + "#wanted#wanted#wanted { " + read + ": " + expect + "; }"));
        UIElement moved = target(document, "actual", "moved"), wanted = target(document, "expected", "wanted");
        document.update(800f, 600f);
        moved.addClass("then");
        document.update(800f, 600f);
        for (StyleProperty<?> each : longhands) {
            String is = text(moved, each), should = text(wanted, each);
            if (!is.equals(should)) return (shorthand == null ? "" : each.name + " ") + is + ", not " + should;
        }
        return null;
    }

    private static UIElement target(UIDocument document, String className, String id) {
        UIElement container = new UIElement().addClass("container").addClass("parent");
        UIElement target = new UIElement().addClass("target").addClass(className).setId(id);
        container.append(target);
        document.append(container);
        return target;
    }

    private static <T> String text(UIElement element, StyleProperty<T> property) {
        return rounded(property.write(element.computedStyle().get(property)));
    }

    /** Their {@code createEasing}: at {@code y} once half its time is up. */
    private static String easing(double y) {
        if (y == 0) return "steps(1, end)";
        if (y == 1) return "steps(1, start)";
        if (y == 0.5) return "linear";
        double b = (8 * y - 1) / 6;
        return "cubic-bezier(0, " + b + ", 1, " + b + ")";
    }

    private static final Pattern NUMBER = Pattern.compile("-?\\d*\\.\\d+(?:[eE]-?\\d+)?");

    /** Their {@code roundNumbers}: two decimal places. */
    private static String rounded(String value) {
        Matcher number = NUMBER.matcher(value);
        StringBuffer out = new StringBuffer();
        while (number.find()) {
            String plain = new BigDecimal(number.group()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
            number.appendReplacement(out, plain.equals("-0") ? "0" : plain);
        }
        return number.appendTail(out).toString();
    }
}
