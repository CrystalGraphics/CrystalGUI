package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.ui.dom.UIElement;

/**
 * The {@code css-transitions/properties-value-*} pages: each property between the two values their table gives it, in
 * {@code webanimations-transition-properties.tsv}. Ported from the Web Platform Tests, BSD-3-Clause.
 */
final class TransitionPropertiesPage extends WaapiPage {

    private static final String DURATION = "2s";

    /** One case of one row. {@code from}, {@code to} and {@code parent} are declaration lists. */
    private record Row(String page, String property, String from, String to, String parent, boolean discrete) {
    }

    private TransitionPropertiesPage(String page) {
        super("css/css-transitions/properties-value-" + page + ".html");
    }

    static List<WaapiPage> pages() {
        Map<String, TransitionPropertiesPage> pages = new LinkedHashMap<>();
        for (String[] cell : table()) {
            TransitionPropertiesPage page = pages.computeIfAbsent(cell[0], TransitionPropertiesPage::new);
            String name = cell[1] + " / " + cell[2];
            if (cell[8].equals("chrome-fails")) {
                page.leaveOut(name, "Chrome fails it too");
                continue;
            }
            Row row = new Row(cell[0], cell[3], cell[4], cell[5], cell[6], cell[7].equals("discrete"));
            page.test(name, cell[2].equals("values") ? () -> page.values(row) : () -> page.events(row));
        }
        return new ArrayList<>(pages.values());
    }

    private static List<String[]> table() {
        InputStream in = TransitionPropertiesPage.class
                .getResourceAsStream("/conformance/webanimations-transition-properties.tsv");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return reader.lines().map(line -> line.split("\t", -1)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The two elements of one of these pages, its rules on them. */
    private final class Scene {
        final UIElement fixture = new UIElement(), container = new UIElement(), target = new UIElement();
        final List<String> containerRan = new ArrayList<>(), targetRan = new ArrayList<>();

        Scene(Row row) {
            String page = row.page;
            String transition = "transition: " + (page.startsWith("0") ? "all" : row.property) + " " + DURATION + " linear 0s";
            String fixtureRules = "", containerRules = row.parent, targetRules = row.from;
            String containerTo = "", targetTo = row.to, containerHow = "";
            if (page.startsWith("implicit")) {
                targetRules = row.from + " font-size: 20px;";
                targetTo = "font-size: 30px;";
            } else if (page.equals("inherit-001") || page.equals("inherit-002")) {
                fixtureRules = row.parent;
                containerRules = row.parent + " " + row.from;
                containerTo = row.to;
                if (page.equals("inherit-001")) containerHow = transition;
                targetRules = row.from + " " + row.property + ": inherit;";
                targetTo = "";
            } else if (page.equals("inherit-003")) {
                fixtureRules = row.parent;
                containerRules = without(row.from, row.property) + " font-size: 20px;";
                containerTo = "font-size: 30px;";
                containerHow = "transition: font-size " + DURATION + " linear 0s";
                targetTo = "";
            }
            document.styles().addStylesheet(StyleSheet.parse(
                    ".fixture { " + fixtureRules + " } .container { " + containerRules + " } .target { " + targetRules
                    + " } .container.how { " + containerHow + " } .target.how { " + transition + " }"
                    + " .container.to { " + containerTo + " } .target.to { " + targetTo + " }"));
            fixture.addClass("fixture");
            container.addClass("container");
            target.addClass("target");
            container.append(target);
            fixture.append(container);
            document.append(fixture);
            listen(container, containerRan);
            listen(target, targetRan);
        }

        private void listen(UIElement element, List<String> ran) {
            element.onTransition.connect(event -> {
                if (event.phase() == TransitionPhase.END) ran.add(event.property());
            });
        }

        void start() {
            container.addClass("to");
            target.addClass("to");
            frame(0);
        }

        void transitionsOn() {
            container.addClass("how");
            target.addClass("how");
            frame(0);
        }
    }

    private static String without(String declarations, String property) {
        StringBuilder kept = new StringBuilder();
        for (String each : declarations.split(";(?!base64)")) {
            if (!each.isBlank() && !each.trim().startsWith(property + ":")) kept.append(each).append(';');
        }
        return kept.toString();
    }

    private void values(Row row) {
        Scene end = new Scene(row);
        end.start();
        frame(0);
        String to = shown(end.target, row.property);
        fresh();
        Scene scene = new Scene(row);
        scene.transitionsOn();
        String from = shown(scene.target, row.property);
        assertNotEquals("initial and target values may not match", from, to);
        scene.start();
        if (!row.discrete) assertNotEquals("must not be target value after start (from " + from + ")", to, shown(scene.target, row.property));
        frame(1000);
        String halfway = shown(scene.target, row.property);
        if (!row.discrete) {
            assertNotEquals("may not be the initial value halfway", from, halfway);
            assertNotEquals("may not be the target value halfway", to, halfway);
        }
        frame(1100);
        frame(100);
        assertEquals("at the end", to, shown(scene.target, row.property));
    }

    private void events(Row row) {
        Scene scene = new Scene(row);
        scene.transitionsOn();
        scene.start();
        frame(1000);
        frame(1100);
        frame(100);
        List<String> expected = new ArrayList<>();
        Shorthand shorthand = Shorthands.byName(row.property);
        // Its own name too: an alias is reported by the property it stands for
        StyleProperty<?> named = StylePropertyRegistry.byName(row.property);
        if (shorthand == null) expected.addAll(List.of(row.property, named == null ? row.property : named.name));
        else shorthand.longhands().forEach(each -> expected.add(each.name));
        if (row.page.equals("inherit-003")) scene.containerRan.remove("font-size");
        else assertEquals("none on the parent", List.of(), scene.containerRan);
        for (String ran : scene.targetRan) assertEquals("only the tested property", true, expected.contains(ran));
        assertEquals("ran", false, scene.targetRan.isEmpty());
    }

    private static String shown(UIElement element, String property) {
        Shorthand shorthand = Shorthands.byName(property);
        if (shorthand == null) return computed(element, property);
        StringBuilder out = new StringBuilder();
        shorthand.longhands().forEach(each -> out.append(computed(element, each.name)).append(';'));
        return out.toString();
    }
}
