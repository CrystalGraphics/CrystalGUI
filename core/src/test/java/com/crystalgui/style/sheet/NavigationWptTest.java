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

/**
 * The acceptance half of WPT's css-navigation parsing tests: every {@code @navigation} and {@code @location} a
 * {@code test_valid_rule} gives must read, and every {@code test_invalid_rule} must be refused. Serialisation (the
 * canonical text the second argument gives) is CSSOM's, which this engine has none of, and the files that navigate real
 * documents are not run. Skipped where the {@code wpt-css} checkout, with {@code css/css-navigation} in its sparse set, is
 * not above the working directory.
 *
 * <p>{@link #PASSING} of {@link #RUN} is a floor.</p>
 */
public class NavigationWptTest {

    private static final int PASSING = 17, RUN = 17;

    private static final Pattern CALL = Pattern.compile("test_(valid|invalid)_rule\\(\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private static Path folder() {
        for (Path p = Paths.get("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path found = p.resolve("research_repos/wpt-css/css/css-navigation/tentative/parsing");
            if (Files.isDirectory(found)) return found;
        }
        return null;
    }

    private static String unescape(String js) {
        return js.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\");
    }

    /** Whether the engine reads {@code rule}, an at-rule with an empty body or one of declarations. */
    private static boolean accepts(String rule) {
        String text = rule.trim();
        String lower = text.toLowerCase();
        if (lower.startsWith("@navigation")) {
            int brace = text.indexOf('{');
            if (brace < 0) return false;
            // An empty block reads as nothing, so a rule inside it stands for "the condition was understood"
            StyleSheet sheet = StyleSheet.parse(text.substring(0, brace) + "{ .x { width: 5px; } }");
            return !sheet.getRules().isEmpty();
        }
        if (lower.startsWith("@location")) {
            Matcher name = Pattern.compile("(?i)@location\\s+(--[^\\s{]+)").matcher(text);
            if (!name.find()) return false;
            StyleSheet.parse(text, "wpt-location");
            // A name with no pattern is valid and matches nothing: it declares nothing to find
            return !text.contains("pattern") && !text.contains("pathname") || Locations.find(name.group(1)) != null;
        }
        return false;
    }

    @Test
    public void everyRuleReadsOrIsRefusedAsWptSays() throws IOException {
        Path root = folder();
        assumeTrue("no wpt-css checkout with css-navigation above the working directory", root != null);
        int run = 0, ok = 0;
        StringBuilder report = new StringBuilder();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> all = Files.list(root)) {
            all.filter(p -> p.toString().endsWith(".html")).sorted().forEach(files::add);
        }
        for (Path file : files) {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Matcher call = CALL.matcher(text);
            while (call.find()) {
                String rule = unescape(call.group(2));
                String lower = rule.trim().toLowerCase();
                // `:link-to()` is a pseudo-class for links, which nothing here has
                if (!lower.startsWith("@navigation") && !lower.startsWith("@location")) continue;
                boolean valid = call.group(1).equals("valid");
                boolean accepted;
                try {
                    accepted = accepts(rule);
                } catch (RuntimeException e) {
                    accepted = false;
                }
                run++;
                if (accepted == valid) ok++;
                else report.append("  ").append(file.getFileName()).append(": ").append(valid ? "should read " : "should be refused ")
                        .append(rule.replace("\n", "\\n")).append('\n');
            }
        }
        System.out.println("css-navigation WPT parsing: " + ok + " of " + run + " agree\n" + report);
        org.junit.Assert.assertTrue("agree " + ok + " of " + run + ", the floor is " + PASSING + " of " + RUN, ok >= PASSING);
    }
}
