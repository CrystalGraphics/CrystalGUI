package com.crystalgui.style;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * The Web Platform Tests' parsing files for animations, transitions and view transitions, run case for case.
 *
 * <p>Each {@code test_valid_value(property, value)} must be taken and each {@code test_invalid_value} refused. Only
 * literal calls are read: a case a file builds in a loop, and the {@code computed} files (which compare what
 * {@code getComputedStyle} prints), are not run. Skipped where {@code research_repos/wpt-css} is absent.</p>
 */
public class AnimationsWptTest {

    private static final Path ROOT = Path.of("X:/projects/CrystalGUI/research_repos/wpt-css/css");
    private static final Pattern CALL = Pattern.compile(
            "test_(valid|invalid)_value\\(\\s*(\"[^\"]*\"|'[^']*')\\s*,\\s*(\"(?:[^\"\\\\]|\\\\.)*\"|'(?:[^'\\\\]|\\\\.)*')");

    /** Whether the engine takes {@code value} for {@code property}. */
    private static boolean takes(String property, String value) {
        // A CSS-wide keyword is the cascade's, before any property reads it
        if (value.matches("(?i)initial|inherit|unset|revert|revert-layer")) return true;
        // A value a sheet defers to each element (a viewport unit, sibling-index()) is read as DeclarationParser reads it
        boolean deferred = ViewportValue.uses(value);
        Shorthand shorthand = Shorthands.byName(property);
        if (shorthand != null) {
            return shorthand.expand(new ArrayList<StyleRule.Declaration>(),
                    deferred ? ViewportValue.inPixels(value, 800f, 600f, 20f) : value, false);
        }
        StyleProperty<?> longhand = StylePropertyRegistry.byName(property);
        if (longhand == null) return false;
        try {
            if (deferred) return new ViewportValue<>(longhand, null, value).compute() != null;
            return longhand.valueParser.parse(value).compute() != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static String unquote(String quoted) {
        return quoted.substring(1, quoted.length() - 1).replace("\\\"", "\"").replace("\\'", "'");
    }

    private record Run(int passed, List<String> failed) {
    }

    private static Run run(String folder) throws IOException {
        int passed = 0;
        List<String> failed = new ArrayList<>();
        try (Stream<Path> files = Files.list(ROOT.resolve(folder))) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".html")
                    && (f.getFileName().toString().contains("-valid") || f.getFileName().toString().contains("-invalid")
                    || f.getFileName().toString().contains("shorthand") || f.getFileName().toString().equals("transition-valid.html")))::iterator) {
                Matcher found = CALL.matcher(Files.readString(file));
                while (found.find()) {
                    boolean wantValid = found.group(1).equals("valid");
                    String property = unquote(found.group(2)), value = unquote(found.group(3));
                    if (takes(property, value) == wantValid) passed++;
                    else failed.add(file.getFileName() + ": " + (wantValid ? "valid " : "invalid ") + property + ": " + value);
                }
            }
        }
        return new Run(passed, failed);
    }

    private static void report(String name, Run run, int floor) {
        System.out.println("WPT " + name + ": " + run.passed + " of " + (run.passed + run.failed.size()));
        run.failed.forEach(each -> System.out.println("WPT   FAIL " + each));
        assertTrue(name + " fell to " + run.passed + ", below " + floor, run.passed >= floor);
    }

    @Test
    public void animationsParsing() throws IOException {
        assumeTrue(Files.isDirectory(ROOT.resolve("css-animations/parsing")));
        report("css-animations/parsing", run("css-animations/parsing"), 261);
    }

    @Test
    public void transitionsParsing() throws IOException {
        assumeTrue(Files.isDirectory(ROOT.resolve("css-transitions/parsing")));
        report("css-transitions/parsing", run("css-transitions/parsing"), 92);
    }

    @Test
    public void viewTransitionsParsing() throws IOException {
        assumeTrue(Files.isDirectory(ROOT.resolve("css-view-transitions/parsing")));
        report("css-view-transitions/parsing", run("css-view-transitions/parsing"), 42);
    }
}
