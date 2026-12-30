package com.crystalgui.conformance;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.runner.JUnitCore;
import org.junit.runner.Request;
import org.junit.runner.Result;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * {@code ./gradlew conformance}: plays the suites, prints the scores and writes the page that shows every failure.
 *
 * <pre>{@code
 * ./gradlew conformance                     // every suite
 * ./gradlew conformance --suite=grid        // one
 * ./gradlew conformance --only=flex-wrap    // the checks that mention it, then what changed since the last list
 * ./gradlew conformance --record            // asks this computer's Chrome first, and plays against its answers
 * }</pre>
 *
 * <p>A new suite is a line in {@link Suite}: the test that plays it, the {@link Score}s it holds, and the scripts that
 * record what it plays.</p>
 */
public final class Conformance {

    private enum Suite {
        NAMES("Property names", NamesConformanceTest.class, null, List.of("names"), List.of("names.py")),
        READING("Reading CSS", ReadingConformanceTest.class, null, List.of("reading"), List.of("record.py reading")),
        COMPUTED("Computed values", ComputedConformanceTest.class, null, List.of("computed"), List.of("record.py reading")),
        MOVEMENT("Movement", MovementConformanceTest.class, null, List.of("movement"), List.of("record.py movement")),
        // The web's own JavaScript tests, rewritten in Java: nothing to record
        WEB_ANIMATIONS("Web Animations API", WebAnimationsConformanceTest.class, null, List.of("webanimations"), List.of()),
        GRID("Grid", LayoutConformanceTest.class, "grid", List.of("grid"), List.of("layout.py grid", "layout.py subgrid")),
        FLEXBOX("Flexbox", LayoutConformanceTest.class, "flexbox", List.of("flexbox"), List.of("layout.py flexbox")),
        CSS_FLEXBOX("Flexbox, web tests", LayoutConformanceTest.class, "cssFlexbox", List.of("css_flexbox"), List.of("layout.py css_flexbox")),
        CSS_TABLES("Tables, web tests", LayoutConformanceTest.class, "cssTables", List.of("css_tables"), List.of("layout.py css_tables")),
        BLOCK("Block layout", LayoutConformanceTest.class, "block", List.of("block"),
                List.of("layout.py block", "layout.py blockflex", "layout.py blockgrid", "layout.py gridflex")),
        FLOAT("Floats", LayoutConformanceTest.class, "floats", List.of("float"), List.of("layout.py float")),
        GRID_LANES("Grid lanes", LayoutConformanceTest.class, "gridLanes", List.of("grid_lanes"), List.of("layout.py grid_lanes")),
        // Order and line breaks are CrystalGraphics', whose own task has played them by now. The answers are in Unicode's files
        TEXT("Text", TextConformanceTest.class, null, List.of("text-characters", "text-words", "text-bidi", "text-lines"), List.of()),
        // Judged by their picture, which the test records itself with --record
        CSS_PICTURES("CSS pictures", PictureConformanceTest.class, "css", List.of("pictures-css"), List.of()),
        SVG_PICTURES("SVG pictures", PictureConformanceTest.class, "svg", List.of("pictures-svg"), List.of()),
        SVG_ANIMATIONS("SVG animations", PictureConformanceTest.class, "smil", List.of("pictures-smil"), List.of());

        final String title, method;
        final Class<?> test;
        final List<String> scores, recorders;

        Suite(String title, Class<?> test, String method, List<String> scores, List<String> recorders) {
            this.title = title;
            this.test = test;
            this.method = method;
            this.scores = scores;
            this.recorders = recorders;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final PrintStream OUT = System.out, ERR = System.err;

    private Conformance() {
    }

    /** @param args a suite's id, or nothing for all of them */
    public static void main(String[] args) throws IOException, InterruptedException {
        List<Suite> suites = new ArrayList<>();
        // CSS pictures only when asked for by name: they take long, and their score isn't published
        for (Suite each : Suite.values()) if (args.length == 0 ? each != Suite.CSS_PICTURES : each.id().equals(args[0])) suites.add(each);
        if (suites.isEmpty()) {
            List<String> ids = new ArrayList<>();
            for (Suite each : Suite.values()) ids.add(each.id());
            ERR.println("There's no suite called " + args[0] + ". There's " + String.join(", ", ids) + ".");
            System.exit(2);
        }
        Files.createDirectories(Score.results());
        if (Boolean.getBoolean("crystalgui.conformance.record")) record(suites);
        OUT.println();
        OUT.println("CrystalGUI against Chrome" + (Score.ONLY == null ? "" : ", only what mentions \"" + Score.ONLY + "\""));
        OUT.println();
        JsonArray shown = new JsonArray();
        boolean broken = false;
        for (Suite suite : suites) {
            JsonObject score = play(suite);
            if (score == null) broken = true;
            else if (score.get("run").getAsInt() > 0) shown.add(score);
        }
        write(shown);
        OUT.println();
        if (shown.isEmpty()) OUT.println("No test mentions it.");
        else OUT.println("Every failure, beside Chrome's answer:\n  " + Score.results().resolve("index.html").toUri());
        System.exit(broken ? 1 : 0);
    }

    /** One suite's scores as one, or null when it could not be run. */
    private static JsonObject play(Suite suite) throws IOException {
        List<Path> files = new ArrayList<>();
        for (String each : suite.scores) {
            Path ours = Score.results().resolve(each + ".json"), graphics = graphics(each);
            if (graphics != null) {
                if (Score.ONLY == null) files.add(graphics);
            } else {
                Files.deleteIfExists(ours);
                files.add(ours);
            }
        }
        // What a suite prints is for whoever runs it alone
        PrintStream nowhere = new PrintStream(PrintStream.nullOutputStream());
        System.setOut(nowhere);
        System.setErr(nowhere);
        Result result = new JUnitCore().run(suite.method == null ? Request.aClass(suite.test) : Request.method(suite.test, suite.method));
        System.setOut(OUT);
        System.setErr(ERR);

        JsonObject all = new JsonObject(), leftOut = new JsonObject(), failing = new JsonObject();
        JsonArray better = new JsonArray(), worse = new JsonArray();
        int passed = 0, run = 0;
        for (Path file : files) {
            if (!Files.exists(file)) {
                OUT.printf("  %-16s  not run: %s%n", suite.title, result.getFailures().isEmpty() ? "no " + file.getFileName()
                        : result.getFailures().get(0).getException());
                return null;
            }
            JsonObject score = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            passed += score.get("passed").getAsInt();
            run += score.get("run").getAsInt();
            score.getAsJsonObject("leftOut").entrySet().forEach(each -> leftOut.add(each.getKey(), each.getValue()));
            for (Map.Entry<String, JsonElement> page : score.getAsJsonObject("failing").entrySet()) {
                if (!failing.has(page.getKey())) failing.add(page.getKey(), new JsonObject());
                page.getValue().getAsJsonObject().entrySet()
                        .forEach(each -> failing.getAsJsonObject(page.getKey()).add(each.getKey(), each.getValue()));
            }
            if (score.has("better")) better.addAll(score.getAsJsonArray("better"));
            if (score.has("worse")) worse.addAll(score.getAsJsonArray("worse"));
        }
        all.addProperty("title", suite.title);
        all.addProperty("passed", passed);
        all.addProperty("run", run);
        all.add("leftOut", leftOut);
        all.add("failing", failing);
        if (run > 0) {
            // Rounded down, so that 100% is all of them
            OUT.printf(Locale.ROOT, "  %-16s %,9d of %,9d  %6.1f%%%n", suite.title, passed, run, Math.floor(1000.0 * passed / run) / 10);
            changes("now right", better);
            changes("no longer right", worse);
        }
        return all;
    }

    /** A score that CrystalGraphics plays, or null for one of ours. */
    private static Path graphics(String score) {
        String at = System.getProperty("crystalgui.conformance.graphics");
        return at != null && (score.equals("text-bidi") || score.equals("text-lines")) ? Path.of(at, score + ".json") : null;
    }

    private static void changes(String what, JsonArray checks) {
        if (checks.isEmpty()) return;
        OUT.printf("      %d %s:%n", checks.size(), what);
        int shown = 0;
        for (JsonElement each : checks) {
            if (shown++ == 10) break;
            OUT.println("        " + each.getAsString());
        }
    }

    private static void write(JsonArray suites) throws IOException {
        try (InputStream page = Conformance.class.getResourceAsStream("/conformance/results.html")) {
            Files.write(Score.results().resolve("index.html"), page.readAllBytes());
        }
        // A script and not JSON: a page opened from a folder may load only the first
        Files.write(Score.results().resolve("results.js"), ("const SUITES = " + suites + ";\n").getBytes(StandardCharsets.UTF_8));
    }

    // -- Asking Chrome again -------------------------------------------------

    /** Records each suite on this computer, says whether Chrome's answers are ours, and has the suites play against them. */
    private static void record(List<Suite> suites) throws IOException, InterruptedException {
        Path to = Score.results().resolve("recorded"), tools = Score.root().resolve("tools").resolve("conformance");
        OUT.println("Asking your own Chrome for its answers. The first time, this downloads the tests.");
        for (Suite suite : suites) {
            if (suite.test == PictureConformanceTest.class) continue;
            if (suite.recorders.isEmpty()) OUT.println("  " + suite.title + ": the right answers are in the test files, not in Chrome");
            for (String recorder : suite.recorders) {
                String[] parts = recorder.split(" ");
                String file = (parts.length > 1 ? parts[1] : "names") + ".json";
                List<String> command = new ArrayList<>(List.of(python(), "-I", "-X", "utf8", tools.resolve(parts[0]).toString()));
                if (parts.length > 1) command.add(parts[1]);
                command.add("--out");
                command.add(to.toString());
                Files.deleteIfExists(to.resolve(file));
                Process running = new ProcessBuilder(command).redirectErrorStream(true).start();
                String said = new String(running.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                if (running.waitFor() != 0 || !Files.exists(to.resolve(file))) {
                    ERR.println(said);
                    ERR.println("Chrome couldn't be asked about " + suite.title + ", so nothing was played.");
                    System.exit(1);
                }
                OUT.println("  " + suite.title + ": " + compare(file, to.resolve(file)));
            }
        }
        System.setProperty("crystalgui.conformance.recorded", to.toString());
    }

    static String python() {
        for (String each : List.of("python3", "python", "py")) {
            try {
                Process asked = new ProcessBuilder(each, "--version").redirectErrorStream(true).start();
                String version = new String(asked.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                if (asked.waitFor() == 0 && version.startsWith("Python 3")) return each;
            } catch (IOException | InterruptedException e) {
                // Not this name
            }
        }
        ERR.println("--record needs Python 3, which runs the scripts that ask Chrome. Without --record you don't need it.");
        System.exit(1);
        return null;
    }

    private static String compare(String file, Path recorded) throws IOException {
        JsonObject theirs = JsonParser.parseString(Files.readString(recorded)).getAsJsonObject(), ours;
        try (InputStream in = Conformance.class.getResourceAsStream("/conformance/" + file)) {
            ours = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        String version = "";
        if (theirs.has("about")) {
            String your = theirs.getAsJsonObject("about").get("chrome").getAsString(), our = ours.getAsJsonObject("about").get("chrome").getAsString();
            if (!your.equals(our)) version = ". Your Chrome is " + your + ", and we asked " + our;
        }
        if (theirs.has("names")) return theirs.get("names").equals(ours.get("names")) ? "Chromium's list is the same as ours" : "Chromium's list is different";
        JsonObject one = ours.has("pages") ? ours.getAsJsonObject("pages") : ours, other = theirs.has("pages") ? theirs.getAsJsonObject("pages") : theirs;
        int same = 0;
        List<String> different = new ArrayList<>();
        for (String page : one.keySet()) {
            if (one.get(page).equals(other.get(page))) same++;
            else different.add(page);
        }
        return String.format(Locale.ROOT, "%,d of %,d pages have the same answers as ours%s%s", same, one.size(), version,
                different.isEmpty() ? "" : "\n      different: " + String.join(", ", different.subList(0, Math.min(5, different.size()))));
    }
}
