package com.crystalgui.conformance;

import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.Callable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * How many of a suite's checks come out as Chrome has them. A score can only go up: the checks that fail are listed beside
 * the recording, in {@code <name>-failing.txt}, and {@link #hold} fails on one that isn't there.
 *
 * <pre>{@code
 * Score score = new Score("reading");
 * score.check(page.path(), "color: gold", () -> reads("color", "gold") ? null : "refused");   // null is right
 * score.leaveOut("Chrome fails it too");                                                      // counted, and published
 * score.hold();
 * }</pre>
 *
 * <ul>
 *   <li>Leave a check out only for a reason the README of {@code tools/conformance} lists. A feature that isn't here yet fails.</li>
 *   <li>A check listed in {@code <name>-ours.txt} asks us to refuse something we take on purpose: it counts as right, and
 *       {@link #hold} fails on a line that no longer does.</li>
 *   <li>{@link #hold} writes the results to {@code build/conformance}. When the list is out of date,
 *       {@code python tools/conformance/scores.py --accept} takes the new one.</li>
 *   <li>A suite split with {@link Recording#PART} holds nothing: each part writes what it played, and {@link #main}
 *       holds them all at once.</li>
 *   <li>With {@code -Dcrystalgui.conformance.only=flex-wrap} only the checks that mention it are played, nothing is held, and
 *       the results go to {@code build/conformance/only}.</li>
 * </ul>
 */
public final class Score {

    /** What a check has to mention to be played, or null for all of them. */
    static final String ONLY = System.getProperty("crystalgui.conformance.only");

    private final String name;
    private int run, passed;
    private final Map<String, Integer> leftOut = new TreeMap<>();
    /** By page, in the order played: each failing check, and what came out. */
    private final Map<String, Map<String, String>> failing = new LinkedHashMap<>();
    private final Map<String, Integer> named = new HashMap<>();
    /** Each {@code <name>-ours.txt} check, and whether it was needed. */
    private final Map<String, Boolean> ours = new LinkedHashMap<>();

    public Score(String name) {
        this.name = name;
        for (String line : text("-ours.txt").split("\r?\n")) {
            if (!line.isBlank() && !line.startsWith("#")) ours.put(line.substring(0, line.lastIndexOf(" | ")).trim(), false);
        }
    }

    private int extras() {
        return (int) ours.values().stream().filter(used -> used).count();
    }

    String name() {
        return name;
    }

    /** Plays one check. {@code problem} answers null when it comes out right, and otherwise what came out; so does throwing. */
    public void check(String page, String what, Callable<String> problem) {
        if (ONLY != null && !(page + ' ' + what).contains(ONLY)) return;
        run++;
        String wrong;
        try {
            wrong = problem.call();
        } catch (Exception | StackOverflowError e) {
            wrong = "threw " + e;
        }
        String line = what.replaceAll("\\s+", " ").trim();
        // `taken` alone: a check that fails for any other reason is no extra
        if ("taken".equals(wrong) && ours.replace(line, true) != null) wrong = null;
        // A page can ask the same thing twice
        int times = named.merge(page + '\n' + line, 1, Integer::sum);
        if (times > 1) line += "  #" + times;
        if (wrong == null) passed++;
        else failing.computeIfAbsent(page, p -> new LinkedHashMap<>()).put(line, wrong.replaceAll("\\s+", " "));
    }

    public void leaveOut(String reason) {
        if (ONLY == null) leftOut.merge(reason, 1, Integer::sum);
    }

    /** Holds the parts of a split suite, as one run: {@code Score movement 3}. A part that wrote nothing fails it. */
    public static void main(String[] args) throws IOException {
        Score all = new Score(args[0]);
        int parts = Integer.parseInt(args[1]);
        Map<String, Map<String, String>> failing = new HashMap<>();
        for (int k = 1; k <= parts; k++) {
            Part part = new Gson().fromJson(Files.readString(all.part(k + "/" + parts)), Part.class);
            all.run += part.run;
            all.passed += part.passed;
            part.leftOut.forEach((reason, times) -> all.leftOut.merge(reason, times, Integer::sum));
            part.ours.forEach(line -> all.ours.put(line, true));
            failing.putAll(part.failing);
        }
        for (String page : Recording.open(args[0]).paths()) {
            if (failing.containsKey(page)) all.failing.put(page, failing.get(page));
        }
        all.hold();
    }

    private record Part(int passed, int run, Map<String, Integer> leftOut, List<String> ours,
                        LinkedHashMap<String, Map<String, String>> failing) {
    }

    private Path part(String of) {
        return results().resolve("parts").resolve(name + "-" + of.replace("/", "-of-") + ".json");
    }

    /** Prints and writes the score, and fails if a check that used to come out right doesn't, or the list is out of date. */
    public void hold() throws IOException {
        if (Recording.PART != null) {
            Files.createDirectories(part(Recording.PART).getParent());
            List<String> used = ours.keySet().stream().filter(ours::get).toList();
            Files.writeString(part(Recording.PART), new Gson().toJson(new Part(passed, run, leftOut, used, new LinkedHashMap<>(failing))));
            return;
        }
        System.out.printf("CONFORMANCE %s: %d of %d (%.1f%%), left out %s%s%n", name, passed, run, 100.0 * passed / run, leftOut,
                extras() == 0 ? "" : ", " + extras() + " of the right ones extras of ours");
        Path out = results();
        Files.createDirectories(out);
        StringBuilder list = new StringBuilder();
        failing.forEach((page, checks) -> {
            list.append(page).append('\n');
            checks.keySet().forEach(each -> list.append("  ").append(each).append('\n'));
        });
        TreeSet<String> known = keys(known()), now = keys(list.toString());
        if (ONLY != null) known.removeIf(each -> !each.contains(ONLY));
        List<String> worse = new ArrayList<>(now), better = new ArrayList<>(known);
        worse.removeAll(known);
        better.removeAll(now);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("suite", name);
        result.put("passed", passed);
        result.put("run", run);
        result.put("leftOut", leftOut);
        result.put("ours", extras());
        result.put("better", better);
        result.put("worse", worse);
        result.put("failing", failing);
        Files.writeString(out.resolve(name + ".json"), new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create().toJson(result));
        if (ONLY != null) return;
        Files.writeString(out.resolve(name + "-failing.txt"), list);
        List<String> stale = ours.keySet().stream().filter(line -> !ours.get(line)).toList();
        if (!stale.isEmpty()) fail(name + "-ours.txt: no longer an extra of ours, so take it out: " + stale);

        if (!worse.isEmpty()) {
            fail(name + ": " + worse.size() + " that came out right no longer do. Every failure is in build/conformance/" + name + ".json\n"
                    + String.join("\n", worse.subList(0, Math.min(40, worse.size()))));
        }
        if (!better.isEmpty()) {
            fail(name + ": " + better.size() + " come out right now. Take the new list: python tools/conformance/scores.py --accept");
        }
    }

    /** Where the results go. */
    static Path results() {
        Path all = root().resolve("build").resolve("conformance");
        return ONLY == null ? all : all.resolve("only");
    }

    /** The repository's folder: a test runs in its module's. */
    static Path root() {
        Path at = Path.of("").toAbsolutePath();
        while (at.getParent() != null && !Files.exists(at.resolve("settings.gradle.kts"))) at = at.getParent();
        return at;
    }

    private String known() {
        return text("-failing.txt");
    }

    private String text(String file) {
        try (InputStream in = Score.class.getResourceAsStream("/conformance/" + name + file)) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static TreeSet<String> keys(String list) {
        TreeSet<String> out = new TreeSet<>();
        String page = "";
        for (String line : list.split("\r?\n")) {
            if (line.startsWith("  ")) out.add(page + " | " + line.substring(2));
            else page = line;
        }
        return out;
    }
}
