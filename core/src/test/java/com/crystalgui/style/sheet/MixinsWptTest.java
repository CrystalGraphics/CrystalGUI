package com.crystalgui.style.sheet;

import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Test;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;

/**
 * WPT's css-mixins, the half a small document model can run: every {@code <template data-name>} case of the function
 * and mixin files, whose {@code <style>} is applied to {@code #target} and which passes when the computed
 * {@code --actual} equals {@code --expected}, as {@code resources/utils.js}'s {@code test_all_templates} says. The files
 * that drive the page from script (CSSOM, shadow trees, invalidation) are not run. Skipped where the {@code wpt-css}
 * checkout, with {@code css/css-mixins} in its sparse set, is not above the working directory.
 *
 * <p>The count of cases that pass is a floor: a change that loses one fails here, and one that gains one raises
 * {@link #PASSING}.</p>
 */
public class MixinsWptTest extends UiDocumentTestBase {

    /** The cases that pass today, of {@link #RUN} run. */
    private static final int PASSING = 175, RUN = 237;

    private static final Pattern TEMPLATE = Pattern.compile("<template([^>]*)>(.*?)</template>", Pattern.DOTALL);
    private static final Pattern STYLE = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL);
    private static final Pattern NAME = Pattern.compile("data-name=\"([^\"]*)\"");
    private static final Pattern TAG = Pattern.compile("<(/?)([a-zA-Z][\\w-]*)([^>]*?)(/?)>");
    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|[^\\s>]+)");
    private static final java.util.Set<String> VOID = java.util.Set.of("br", "img", "input", "hr", "meta", "link");

    private int styleSheets;
    /** The sheets the case in hand added, taken off again before the next: a sheet left on would style it too. */
    private final List<StyleSheet> added = new ArrayList<>();

    private static Path folder() {
        for (Path p = Paths.get("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path found = p.resolve("research_repos/wpt-css/css/css-mixins");
            if (Files.isDirectory(found)) return found;
        }
        return null;
    }

    /** One case: the sheets, the markup beside {@code #target}, and a name. */
    private record Case(String file, String name, List<String> styles, String markup) {
    }

    private static List<Case> cases(Path root) throws IOException {
        List<Case> out = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".html")).sorted()::iterator) {
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                Matcher templates = TEMPLATE.matcher(text);
                while (templates.find()) {
                    Matcher name = NAME.matcher(templates.group(1));
                    // A template with no name is used by the file's own script, which this does not run
                    if (!name.find()) continue;
                    String body = templates.group(2);
                    List<String> styles = new ArrayList<>();
                    Matcher style = STYLE.matcher(body);
                    while (style.find()) styles.add(style.group(1));
                    out.add(new Case(root.relativize(file).toString().replace('\\', '/'),
                            name.group(1), styles, STYLE.matcher(body).replaceAll("")));
                }
            }
        }
        return out;
    }

    /** The markup as elements under {@code parent}; tags only, with their id and class. */
    private void build(UIElement parent, String markup, StringBuilder css) {
        java.util.ArrayDeque<UIElement> open = new java.util.ArrayDeque<>();
        open.push(parent);
        Matcher tag = TAG.matcher(markup);
        while (tag.find()) {
            String name = tag.group(2).toLowerCase();
            if (!tag.group(1).isEmpty()) {
                if (open.size() > 1) open.pop();
                continue;
            }
            UIElement e = new UIElement();
            Matcher attribute = ATTRIBUTE.matcher(tag.group(3));
            while (attribute.find()) {
                String value = attribute.group(3) != null ? attribute.group(3) : attribute.group(4) != null
                        ? attribute.group(4) : attribute.group(2);
                switch (attribute.group(1).toLowerCase()) {
                    case "id" -> e.setId(value);
                    case "class" -> {
                        for (String each : value.trim().split("\\s+")) if (!each.isEmpty()) e.addClass(each);
                    }
                    case "style" -> {
                        String unique = "wpt-inline-" + styleSheets++;
                        e.addClass(unique);
                        css.append('.').append(unique).append(" { ").append(value).append(" }\n");
                    }
                    default -> {
                        String key = attribute.group(1).toLowerCase();
                        if (key.startsWith("data-")) {
                            if (Attribute.named(key) == null) Attribute.of(key, String.class, "");
                            e.set((Attribute<String>) Attribute.named(key), value);
                        }
                    }
                }
            }
            open.peek().append(e);
            if (!VOID.contains(name) && tag.group(4).isEmpty()) open.push(e);
        }
    }

    /** Whether {@code testCase} passes; false with a reason in {@code why}. */
    private boolean passes(Case testCase, int previousSheets, StringBuilder why) {
        document.removeAll();
        for (StyleSheet each : added) document.styles().removeStylesheet(each);
        added.clear();
        for (int i = 0; i < Math.max(previousSheets, testCase.styles().size()); i++) {
            // Naming a sheet again replaces what it declared, so a case never sees the one before it
            String css = i < testCase.styles().size() ? testCase.styles().get(i) : "";
            StyleSheet sheet = StyleSheet.parse(css, "wpt-mixins:" + i);
            if (i < testCase.styles().size()) {
                document.styles().addStylesheet(sheet);
                added.add(sheet);
            }
        }
        UIElement parent = new UIElement().setId("parent");
        UIElement target = new UIElement().setId("target");
        parent.append(target);
        UIElement main = new UIElement().setId("main");
        document.append(parent);
        document.append(main);
        StringBuilder inline = new StringBuilder();
        build(main, testCase.markup(), inline);
        if (inline.length() > 0) {
            StyleSheet inlineSheet = StyleSheet.parse(inline.toString(), "wpt-mixins:inline");
            document.styles().addStylesheet(inlineSheet);
            added.add(inlineSheet);
        }
        document.update(400, 300);
        String actual = target.getStyle().environment().get("--actual");
        String expected = target.getStyle().environment().get("--expected");
        // A case whose --expected is not even there ran nothing: two empty answers are not agreement
        boolean declared = testCase.styles().stream().anyMatch(css -> css.replaceAll("(?s)/\\*.*?\\*/", "").contains("--actual"));
        boolean same = expected != null ? java.util.Objects.equals(actual == null ? "" : actual.trim(), expected.trim())
                : declared && actual == null;
        if (!same) why.append("actual '").append(actual).append("' expected '").append(expected).append("'");
        return same;
    }

    @Test
    public void everyTemplateCaseThatPassesStillDoes() throws IOException {
        Path root = folder();
        assumeTrue("no wpt-css checkout with css-mixins above the working directory", root != null);
        int run = 0, ok = 0, previous = 0;
        StringBuilder report = new StringBuilder();
        java.util.Map<String, int[]> perFile = new java.util.TreeMap<>();
        for (Case each : cases(root)) {
            StringBuilder why = new StringBuilder();
            boolean passed;
            try {
                passed = passes(each, previous, why);
            } catch (RuntimeException e) {
                passed = false;
                why.append(e);
            }
            previous = Math.max(previous, each.styles().size());
            run++;
            int[] counts = perFile.computeIfAbsent(each.file(), f -> new int[2]);
            counts[1]++;
            if (passed) counts[0]++;
            if (passed) ok++;
            else report.append("  ").append(each.file()).append(": ").append(each.name()).append(" -- ").append(why).append('\n');
        }
        StringBuilder files = new StringBuilder();
        perFile.forEach((file, c) -> files.append(String.format("  %-62s %3d of %3d%n", file, c[0], c[1])));
        System.out.println("css-mixins WPT templates: " + ok + " of " + run + " pass\n" + files + "\nfailing:\n" + report);
        Files.createDirectories(Paths.get("build"));
        Files.write(Paths.get("build/wpt-mixins.txt"), ("css-mixins WPT templates: " + ok + " of " + run + " pass\n" + files
                + "\nfailing:\n" + report).getBytes(StandardCharsets.UTF_8));
        org.junit.Assert.assertTrue("passing " + ok + " of " + run + ", the floor is " + PASSING + " of " + RUN, ok >= PASSING);
    }
}
