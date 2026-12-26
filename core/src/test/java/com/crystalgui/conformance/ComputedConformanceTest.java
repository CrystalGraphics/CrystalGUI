package com.crystalgui.conformance;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.layout.grid.GridTemplateValue;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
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
 * so those are compared that way: {@code line-height} in pixels, and a grid's counted {@code repeat()}s written out.</p>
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
                String expected = ReadingConformanceTest.first(test.all().get("expect"));
                if (!ReadingConformanceTest.takes(property, expected)) return "refuses the answer " + expected;
                String onTarget = "#target#target { " + property + ": %s }";
                UIElement actual = ReadingConformanceTest.target(page.css(), onTarget.formatted(value));
                UIElement should = ReadingConformanceTest.target(page.css(), onTarget.formatted(expected));
                return differs(property, actual, should);
            });
        });
        score.hold();
    }

    private static String differs(String name, UIElement actual, UIElement expected) {
        Shorthand shorthand = Shorthands.byName(name);
        List<StyleProperty<?>> longhands = new ArrayList<>();
        if (shorthand != null) longhands.addAll(shorthand.longhands());
        else if (StylePropertyRegistry.byName(name) != null) longhands.add(StylePropertyRegistry.byName(name));
        if (longhands.isEmpty()) return "no such property: " + name;
        for (StyleProperty<?> each : longhands) {
            String is = used(actual, each), should = used(expected, each);
            if (!is.equals(should)) return each.name + " " + is + ", not " + should;
        }
        return null;
    }

    private static <T> String used(UIElement element, StyleProperty<T> property) {
        T value = element.computedStyle().get(property);
        if (property.name.equals("line-height")) {
            float size = element.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            float pixels = LineHeightValue.pixels((Float) value, size);
            // A browser's lengths are whole 64ths of a pixel, so two ways to one size differ in the last
            return Float.isNaN(pixels) ? "normal" : String.valueOf(Math.round(pixels * 10f) / 10f);
        }
        if (value instanceof GridTemplate grid) return GridTemplateValue.write(expanded(grid));
        return ReadingConformanceTest.text(element, property);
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
