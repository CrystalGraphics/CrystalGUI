package com.crystalgui.style.property.visual.rule;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Test;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.sheet.StyleRule;

/**
 * The parsing half of WPT's css-gaps: every {@code test_valid_value} must read and every {@code test_invalid_value} must
 * be refused, for the properties each file names. Skipped where the {@code wpt-css} checkout is not above the working
 * directory.
 */
public class GapDecorationWptTest {

    private static final Pattern PROPERTIES = Pattern.compile("properties\\s*=\\s*\\[([^\\]]*)\\]");
    private static final Pattern NAME = Pattern.compile("[\"']([a-z-]+)[\"']");
    private static final Pattern CALL = Pattern.compile(
            "test_(valid|invalid)(?:_grid_lanes)?_value\\(\\s*(property|\"[a-z-]+\"|'[a-z-]+')\\s*,\\s*(\"([^\"]*)\"|'([^']*)')");

    private static Path folder(String inside) {
        for (Path p = Paths.get("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path found = p.resolve("research_repos/wpt-css/css/" + inside);
            if (Files.isDirectory(found)) return found;
        }
        return null;
    }

    /** Known gaps, by name: a track sized by calc() mixing a percentage and a length needs calc in Taffy's tracks. */
    private static final java.util.Set<String> NOT_YET = java.util.Set.of(
            "grid-lanes: minmax(calc(30% + 5px), 200px)");

    private static void scan(Path file, List<String> wrong, int[] checked, java.util.Set<String> only) throws IOException {
        String text = Files.readString(file);
        List<String> names = new ArrayList<>();
        Matcher list = PROPERTIES.matcher(text);
        if (list.find()) {
            Matcher n = NAME.matcher(list.group(1));
            while (n.find()) names.add(n.group(1));
        }
        Matcher call = CALL.matcher(text);
        while (call.find()) {
            boolean valid = call.group(1).equals("valid");
            String value = call.group(4) != null ? call.group(4) : call.group(5);
            List<String> of = names;
            if (!call.group(2).equals("property")) of = List.of(call.group(2).replaceAll("[\"']", ""));
            if (value.matches("initial|inherit|unset|revert|revert-layer")) continue;
            for (String name : of) {
                if (!only.contains(name) || NOT_YET.contains(name + ": " + value)) continue;
                checked[0]++;
                if (reads(name, value) != valid) {
                    wrong.add(file.getFileName() + ": " + name + ": " + value + (valid ? " should read" : " should be refused"));
                }
            }
        }
    }

    private static boolean reads(String name, String raw) {
        // The declaration parser turns viewport units into pixels before any property reads the value
        String value = ViewportValue.uses(raw) ? ViewportValue.inPixels(raw, 800f, 600f, 20f) : raw;
        Shorthand shorthand = Shorthands.byName(name);
        if (shorthand != null) return shorthand.expand(new ArrayList<StyleRule.Declaration>(), value, false);
        StyleProperty<?> property = StylePropertyRegistry.byName(name);
        return property != null && property.valueParser.parse(value).compute() != null;
    }

    @Test
    public void everyValueWptAcceptsReadsAndEveryOneItRefusesDoesNot() throws IOException {
        check("css-gaps/parsing", "", "");
    }

    /** The side shorthands of border-radius, from WPT's tentative corner sizing tests. */
    @Test
    public void theSideRadiiReadAsWptSaysTheyDo() throws IOException {
        check("css-borders/tentative/parsing", "border-", "radius");
    }

    /** WPT's grid lanes parsing: the direction, the pack, the tolerance and the grid-lanes shorthand. */
    @Test
    public void gridLanesReadAsWptSaysTheyDo() throws IOException {
        check("css-grid/grid-lanes/tentative/parsing", "", "");
    }

    private static final java.util.Set<String> COMPAT = java.util.Set.of(("appearance baseline-source box-decoration-break "
            + "clear color-scheme column-height column-wrap contain contain-intrinsic-block-size contain-intrinsic-height "
            + "contain-intrinsic-inline-size contain-intrinsic-size contain-intrinsic-width content-visibility "
            + "dynamic-range-limit flex-line-count float forced-color-adjust frame-sizing image-orientation initial-letter "
            + "interpolate-size link-parameters list-style list-style-image list-style-position list-style-type margin-trim "
            + "math-depth math-shift math-style object-view-box orphans page print-color-adjust ruby-align ruby-overhang "
            + "ruby-position shape-image-threshold shape-margin shape-outside text-combine-upright "
            + "text-decoration-skip-spaces text-fit text-orientation text-rendering text-size-adjust touch-action "
            + "transition-behavior unicode-bidi view-transition-group view-transition-scope white-space-collapse widows "
            + "window-drag writing-mode").split(" "));

    /** WPT's parsing tests of the properties {@code WebCompat} reads, wherever in {@code css/} they are. */
    @Test
    public void theCompatPropertiesReadAsWptSaysTheyDo() throws IOException {
        Path root = folder("css-gaps/parsing").getParent().getParent();
        List<String> wrong = new ArrayList<>();
        int[] checked = {0};
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith("valid.html")
                    && !f.toString().contains("css-gaps") && !f.toString().contains("grid-lanes"))::iterator) {
                scan(file, wrong, checked, COMPAT);
            }
        }
        assertTrue("checked " + checked[0] + ", wrong " + wrong.size() + ":\n" + String.join("\n", wrong), wrong.isEmpty());
    }

    private static void check(String inside, String prefix, String contains) throws IOException {
        Path folder = folder(inside);
        assumeTrue("no wpt-css checkout", folder != null);
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.getFileName().toString().startsWith(prefix) && f.getFileName().toString().contains(contains) && f.toString().endsWith("valid.html"))::iterator) {
                String text = Files.readString(file);
                List<String> names = new ArrayList<>();
                Matcher list = PROPERTIES.matcher(text);
                if (list.find()) {
                    Matcher n = NAME.matcher(list.group(1));
                    while (n.find()) names.add(n.group(1));
                }
                Matcher call = CALL.matcher(text);
                while (call.find()) {
                    boolean valid = call.group(1).equals("valid");
                    String value = call.group(4) != null ? call.group(4) : call.group(5);
                    List<String> of = names;
                    if (!call.group(2).equals("property")) of = List.of(call.group(2).replaceAll("[\"']", ""));
                    // The CSS-wide keywords are the declaration parser's, never a property's
                    if (value.matches("initial|inherit|unset|revert|revert-layer")) continue;
                    for (String name : of) {
                        if (NOT_YET.contains(name + ": " + value)) continue;
                        checked++;
                        if (reads(name, value) != valid) {
                            wrong.add(file.getFileName() + ": " + name + ": " + value + (valid ? " should read" : " should be refused"));
                        }
                    }
                }
            }
        }
        assertTrue("checked " + checked + ", wrong " + wrong.size() + ":\n" + String.join("\n", wrong), wrong.isEmpty());
    }
}
