package com.crystalgui.conformance;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.Assume;
import org.junit.Test;

/**
 * The tests that are judged by their picture, as browsers score them: each drawn beside the page it names, both by this
 * engine, within the difference its {@code fuzzy} line allows. A list of tests, {@code conformance/<name>.txt}, is a
 * suite; the pages are read from web-platform-tests itself ({@link WptPage}), and the harness scene
 * {@code cgui-conformance} draws them, so a run needs a graphics card.
 *
 * <p>Two wrong pictures can match, so {@code --record} takes Chrome's pictures too, into
 * {@code ~/.cache/crystalgui/conformance/<name>}, which needs Chrome and Python 3. A test that matches its reference and
 * not Chrome's picture fails: {@code conformance/<name>-not-chrome.txt} names them for a run without the pictures, and a
 * run with them writes the list again. A test that names no reference is judged by Chrome's picture alone, and left out
 * without one. Played only by {@code ./gradlew conformance}, which is what hands it the harness.</p>
 */
public class PictureConformanceTest {

    /** The harness's java command, as {@code harness-scenes} writes it: the executable, the folder, then a JVM argument a line. */
    private static final String LAUNCH = System.getProperty("crystalgui.conformance.harness");
    /** Past the test's own output, which the run swallows. */
    private static final PrintStream PROGRESS = new PrintStream(new FileOutputStream(FileDescriptor.out), true);
    private static final Pattern FLUSH_BODY = Pattern.compile("body\\s*\\{[^}]*margin\\s*:\\s*0");

    /** One page to draw: its manifest line without the number, and the pages it is judged against. */
    private static final class Drawing {
        final int index;
        final String path;
        String line;
        final List<Integer> references = new ArrayList<>();
        final StringBuilder fields = new StringBuilder();

        Drawing(int index, String path) {
            this.index = index;
            this.path = path;
        }

        String manifest() {
            return index + "\t" + line + fields;
        }
    }

    @Test
    public void css() throws Exception {
        play("pictures-css", null);
    }

    @Test
    public void svg() throws Exception {
        play("pictures-svg", null);
    }

    @Test
    public void smil() throws Exception {
        play("pictures-smil", "-Dcrystalgui.harness.wpt.time=2");
    }

    private static void play(String name, String flag) throws Exception {
        Assume.assumeNotNull(LAUNCH);
        Score score = new Score(name);
        List<String[]> tests = new ArrayList<>();
        for (String line : resource(name + ".txt")) {
            if (line.startsWith("# ")) {
                String[] left = line.substring(2).split("\t");
                for (int i = 0; i < Integer.parseInt(left[0]); i++) score.leaveOut(left[1]);
            } else if (!line.isEmpty()) {
                tests.add(line.split("\t"));
            }
        }

        Path recording = Path.of(System.getProperty("user.home"), ".cache", "crystalgui", "conformance", name);
        if (Boolean.getBoolean("crystalgui.conformance.record")) record(name, recording);
        Map<String, Integer> recorded = recorded(recording);
        if (!recorded.isEmpty() && !current(recording)) {
            PROGRESS.println("  Chrome's pictures of " + name + " are from an older recorder, so they aren't used: --record takes them again.");
            recorded = Map.of();
        }
        Path wpt = WptCheckout.here(PROGRESS);
        Path out = Score.results().resolve(name).toAbsolutePath();
        mount(wpt, out.resolve("assets"));

        // A test's number is its place in the list; the pages it names are numbered after them all
        Map<Integer, Drawing> pages = new LinkedHashMap<>();
        Map<String, Drawing> references = new LinkedHashMap<>();
        Map<Integer, String> verdicts = new HashMap<>(), chromes = new HashMap<>();
        Set<Integer> skipped = new HashSet<>();
        Files.createDirectories(out.resolve("tree"));
        for (int i = 0; i < tests.size(); i++) {
            String[] test = tests.get(i);
            if (Score.ONLY != null && !test[0].contains(Score.ONLY)) continue;
            Drawing drawing = new Drawing(i, test[0]);
            try {
                WptPage page = WptPage.read(wpt, test[0]);
                drawing.line = test.length == 1 ? css(out, i, page) : "svg\t" + test[0] + "\t" + test[1] + "\t" + test[2];
                StringBuilder refs = new StringBuilder();
                for (WptPage.Reference each : page.references()) {
                    Drawing reference = references.get(each.path());
                    if (reference == null) {
                        reference = new Drawing(tests.size() + references.size(), each.path());
                        reference.line = reference(out, wpt, reference.index, each.path(), test.length == 1);
                        references.put(each.path(), reference);
                    }
                    WptPage.Fuzzy fuzzy = page.fuzzy(each.path());
                    refs.append(refs.isEmpty() ? "" : ";").append(each.match() ? '=' : '!').append(reference.index)
                            .append(':').append(fuzzy.minDifference()).append(',').append(fuzzy.maxDifference())
                            .append(',').append(fuzzy.minPixels()).append(',').append(fuzzy.maxPixels());
                    drawing.references.add(reference.index);
                }
                if (!refs.isEmpty()) drawing.fields.append("\trefs=").append(refs);
            } catch (IOException | RuntimeException unreadable) {
                verdicts.put(i, "can't be read: " + unreadable);
                continue;
            }
            Integer chrome = recorded.get(test[0]);
            if (chrome != null) drawing.fields.append("\tchrome=").append(chrome);
            if (drawing.references.isEmpty() && chrome == null) {
                skipped.add(i);
                continue;
            }
            pages.put(i, drawing);
        }
        Map<Integer, Drawing> all = new LinkedHashMap<>();
        for (Drawing each : references.values()) all.put(each.index, each);
        Set<String> failing = new HashSet<>();
        for (String line : resource(name + "-failing.txt")) if (line.startsWith("  ")) failing.add(line.trim());
        draw(out, recording, all, pages, failing, flag, verdicts, chromes);

        Set<String> notChrome = new HashSet<>(resource(name + "-not-chrome.txt"));
        List<String> found = new ArrayList<>();
        int passed = 0, both = 0, matching = 0;
        for (int i = 0; i < tests.size(); i++) {
            String path = tests.get(i)[0];
            if (Score.ONLY != null && !path.contains(Score.ONLY)) continue;
            if (skipped.contains(i)) {
                score.leaveOut("names no reference here: judged only against Chrome's picture, which --record takes");
                continue;
            }
            String status = verdicts.get(i), chrome = chromes.getOrDefault(i, "-");
            boolean alone = pages.containsKey(i) && pages.get(i).references.isEmpty();
            if (alone && "chrome-fails".equals(status)) {
                score.leaveOut("Chrome fails it too");
                continue;
            }
            boolean pass = "match".equals(status);
            if (pass) passed++;
            if ("match".equals(chrome) || alone && pass) matching++;
            String wrong = pass ? null : status;
            if (pass && !alone) {
                boolean differs = chrome.equals("-") ? notChrome.contains(path)
                        : !chrome.equals("match") && !chrome.equals("chrome-fails");
                if (differs) {
                    wrong = "matches its reference, not Chrome's picture";
                    found.add(path);
                }
            }
            if (wrong == null) both++;
            int folder = path.indexOf('/', path.indexOf('/') + 1);
            String reason = wrong;
            score.check(folder < 0 ? path : path.substring(0, folder), path, () -> reason);
        }
        PROGRESS.println("  " + name + ": " + passed + " pass their tests, " + (recorded.isEmpty()
                ? "no pictures of Chrome's to hold them against (--record takes them)"
                : matching + " match Chrome, " + both + " both"));
        if (!recorded.isEmpty() && Score.ONLY == null) {
            Files.write(Score.results().resolve(name + "-not-chrome.txt"), found, StandardCharsets.UTF_8);
        }
        score.hold();
    }

    private static List<String> resource(String name) throws IOException {
        try (InputStream in = PictureConformanceTest.class.getResourceAsStream("/conformance/" + name)) {
            return in == null ? List.of() : List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n"));
        }
    }

    private static String css(Path out, int index, WptPage page) throws IOException {
        Path tree = out.resolve("tree").resolve("t" + index + ".txt");
        Files.writeString(tree, page.tree(), StandardCharsets.UTF_8);
        return "css\t" + tree;
    }

    /** A reference's line, by its own kind: an SVG file is drawn as one whatever names it. */
    private static String reference(Path out, Path wpt, int index, String path, boolean css) throws IOException {
        if (path.endsWith(".svg")) return "svg\t" + path + "\tsvg\t0";
        if (css) return css(out, index, WptPage.read(wpt, path));
        String text = Files.readString(wpt.resolve(path), StandardCharsets.ISO_8859_1);
        // An SVG test's reference may draw its answer with boxes alone
        if (!text.contains("<svg")) return css(out, index, WptPage.read(wpt, path));
        boolean flush = FLUSH_BODY.matcher(text).find();
        return "svg\t" + path + "\thtml\t" + (flush ? 0 : 8);
    }

    /** The tests as the asset namespace {@code wpt}, under {@code root}: what a sheet's {@code url()} of a file names. */
    private static void mount(Path wpt, Path root) throws IOException, InterruptedException {
        Path link = root.resolve("assets").resolve("wpt");
        if (Files.exists(link)) return;
        Files.createDirectories(link.getParent());
        // Windows lets anyone make a junction, and not a symbolic link
        if (System.getProperty("os.name").startsWith("Windows")) {
            new ProcessBuilder("cmd", "/c", "mklink", "/J", link.toString(), wpt.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).inheritIO().start().waitFor();
        } else {
            Files.createSymbolicLink(link, wpt);
        }
        if (!Files.exists(link)) throw new IOException("couldn't link " + link + " to " + wpt);
    }

    /** Which number the recording filed each test's picture under; empty without one. */
    private static Map<String, Integer> recorded(Path recording) throws IOException {
        Map<String, Integer> found = new HashMap<>();
        Path index = recording.resolve("tests.txt");
        if (!Files.exists(index)) return found;
        for (String line : Files.readAllLines(index, StandardCharsets.UTF_8)) {
            String[] part = line.split("\t");
            found.put(part[1], Integer.parseInt(part[0]));
        }
        return found;
    }

    /** Whether the pictures were taken by this recorder: {@code RECORDER} in {@code take.py}. */
    private static boolean current(Path recording) throws IOException {
        Path version = recording.resolve("version.txt");
        return Files.exists(version) && Files.readAllLines(version, StandardCharsets.UTF_8).contains("recorder 2");
    }

    private static void record(String name, Path recording) throws IOException, InterruptedException {
        PROGRESS.println("  Asking Chrome for its pictures of " + name + (name.equals("pictures-css") ? ", about 40 minutes." : "."));
        Path list = recording.resolveSibling(name + ".txt");
        Files.createDirectories(recording);
        Files.write(list, resource(name + ".txt"), StandardCharsets.UTF_8);
        Path script = Score.root().resolve("tools").resolve("conformance").resolve("pictures").resolve("take.py");
        int code = new ProcessBuilder(Conformance.python(), "-I", "-u", "-X", "utf8", script.toString(), "--list", list.toString(),
                "--out", recording.toString()).redirectOutput(ProcessBuilder.Redirect.INHERIT)
                .redirectError(ProcessBuilder.Redirect.INHERIT).start().waitFor();
        if (code != 0) throw new IOException("Chrome couldn't be asked for its pictures");
    }

    /** More lost than this is a change, not chance: they are not drawn a second time, which goes one by one. */
    private static final int MOST_AGAIN = 200;

    /** Whether a line of the results is a test that came out right: its reference's picture, and Chrome's where known. */
    private static boolean right(String[] row, Drawing test) {
        return row[1].equals("match") && (test.references.isEmpty() || row[5].equals("match") || row[5].equals("-")
                || row[5].equals("chrome-fails"));
    }

    /**
     * Each test's verdict by number. A harness that dies is started again on what is left; a page that was next when it
     * died twice is failed, and the tests that name it. Drawn again at the end, alone, where the verdict is the same in
     * every run: a test the harness calls {@code near}, and one that is not among the {@code failing} but failed.
     */
    private static void draw(Path out, Path recording, Map<Integer, Drawing> references, Map<Integer, Drawing> tests,
            Set<String> failing, String flag, Map<Integer, String> verdicts, Map<Integer, String> chromes) throws IOException, InterruptedException {
        Path results = out.resolve("results.tsv"), log = out.resolve("run.log");
        List<String> launch = Files.readAllLines(Path.of(LAUNCH), StandardCharsets.UTF_8);
        Map<Integer, Integer> died = new HashMap<>();
        Set<Integer> dead = new HashSet<>();
        Map<Integer, Drawing> left = new LinkedHashMap<>(tests), near = new LinkedHashMap<>();
        boolean alone = false;
        int again = 0;
        while (!left.isEmpty() || !near.isEmpty()) {
            if (left.isEmpty()) {
                PROGRESS.println("  drawing again, alone, the " + near.size()
                        + " that all but match, were taken with stand-ins or used to come out right");
                left.putAll(near);
                near.clear();
                alone = true;
                // Kept for whoever reads the run: the next launch starts the files again
                Files.copy(results, out.resolve("results-first.tsv"), StandardCopyOption.REPLACE_EXISTING);
                Files.copy(log, out.resolve("run-first.log"), StandardCopyOption.REPLACE_EXISTING);
            }
            Map<Integer, Drawing> todo = new LinkedHashMap<>();
            // Each page it names just before its first test: the harness keeps a reference only while tests still want it
            for (Drawing test : left.values()) {
                for (int page : test.references) todo.putIfAbsent(page, references.get(page));
                todo.put(test.index, test);
            }
            List<String> manifest = new ArrayList<>();
            for (Drawing each : todo.values()) manifest.add(each.manifest());
            Path list = out.resolve("todo.txt");
            Files.write(list, manifest, StandardCharsets.UTF_8);
            List<String> args = new ArrayList<>();
            String property = "-Dcrystalgui.harness.conformance.";
            args.add(property + "manifest=" + list);
            args.add(property + "chrome=" + recording.resolve("chrome"));
            args.add(property + "out=" + out);
            args.add("-Dcrystalgui.harness.wpt.root=" + Path.of(System.getProperty("user.home"), ".cache", "crystalgui", "wpt"));
            args.add("-Dcrystalgraphics.harness.background=true");
            args.add("-Dcrystalgraphics.harness.fps=0");
            if (flag != null) args.add(flag);
            if (alone) {
                args.add(property + "alone=true");
                // Glyphs then finish in the order they were asked for
                args.add("-Dcrystalgraphics.job.threads=1");
            } else {
                // Gradle may hold this to a few cores, where fonts and data: drawings would share one worker with every glyph
                args.add("-Dcrystalgraphics.job.threads=5");
                args.add("-Dcrystalgraphics.job.backgroundThreads=4");
            }
            args.add("-Dcrystalgraphics.resourceOverrideDirs=" + out.resolve("assets"));
            // Listing the whole suite as a library's assets holds a worker for a minute, and web fonts wait behind it
            args.add("-Dcrystalgraphics.assets.skip=wpt,gokukit");
            args.addAll(launch.subList(2, launch.size()));
            // An argument file: the class path alone is longer than a Windows command line may be
            StringBuilder file = new StringBuilder();
            for (String each : args) {
                file.append('"').append(each.replace("\\", "\\\\").replace("\"", "\\\"")).append("\"\n");
            }
            file.append("--mode=cgui-conformance --width=800 --height=600\n");
            Path argfile = out.resolve("java.args");
            Files.writeString(argfile, file);

            Files.deleteIfExists(results);
            int code = new ProcessBuilder(launch.get(0), "@" + argfile).directory(Path.of(launch.get(1)).toFile())
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start().waitFor();
            Set<Integer> drawn = new HashSet<>();
            if (Files.exists(results)) {
                for (String line : Files.readAllLines(results, StandardCharsets.UTF_8)) {
                    String[] row = line.split("\t");
                    if (row.length < 6) continue;
                    int index = Integer.parseInt(row[0]);
                    drawn.add(index);
                    Drawing test = left.remove(index);
                    if (test == null) continue;
                    boolean lost = !failing.isEmpty() && !failing.contains(test.path) && !right(row, test);
                    if (!alone && (row[1].equals("near") || lost && ++again <= MOST_AGAIN)) {
                        near.put(index, test);
                        continue;
                    }
                    verdicts.put(index, row[1].equals("near") ? "off" : row[1]);
                    chromes.put(index, row[5]);
                }
            }
            if (left.isEmpty()) continue;
            if (drawn.isEmpty()) throw new IOException("the harness drew nothing (exit " + code + "); see " + log);
            PROGRESS.println("  the harness stopped (exit " + code + "); " + left.size() + " tests left");
            for (int page : todo.keySet()) {
                if (drawn.contains(page) || dead.contains(page)) continue;
                if (died.merge(page, 1, Integer::sum) == 2) {
                    dead.add(page);
                    for (Drawing test : List.copyOf(left.values())) {
                        if (test.index != page && !test.references.contains(page)) continue;
                        verdicts.put(test.index, "crashes the harness");
                        left.remove(test.index);
                    }
                }
                break;
            }
        }
    }
}
