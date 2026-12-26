package com.crystalgui.app.gallery;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.service.CgGameDirectory;
import com.crystalgraphics.platform.service.CgModLoader;
import com.crystalgui.core.CrystalGuiCore;

/**
 * Every claim a gallery app makes (the Game Gallery), as a check: a name, the page it belongs to,
 * a sentence, and a run that measures and judges by numbers, never by eye. Each gallery's Checks page shows its own;
 * their gauntlet tests run them in every client prodSmoke starts.
 *
 * <pre>{@code
 * GalleryChecks.add("custom.shows", CustomPicturesPage.ID, "A custom picture Minecraft draws shows in the canvas",
 *         frame -> radar.state() == CgHostPicture.State.READY ? Result.pass("drawn after " + frame + " frames")
 *                 : frame < 120 ? null : Result.fail("still " + radar.state()));
 * GalleryChecks.addInGame("items.parity", ItemsPage.ID, "Every item matches vanilla's own drawing", parity::step);
 * }</pre>
 *
 * <ul>
 *   <li>A run is stepped once a frame from 0 until it answers; null keeps it going. A check that never answers fails
 *       at {@value #TIMEOUT_FRAMES} frames.</li>
 *   <li>An in-game check is skipped, saying so, where no Minecraft runs (the harness).</li>
 *   <li>Each result is logged as prodSmoke reads it ({@code gallery.<id> is <value>}, or {@code gallery.<id>: false})
 *       and written to {@code crystalgui/gallery/results.json} in the game directory.</li>
 *   <li>Registered once, at class load of the page that owns them; the run is the frame thread's.</li>
 * </ul>
 */
public final class GalleryChecks {

    /** Frames a check may run before it fails unjudged. */
    public static final int TIMEOUT_FRAMES = 1200;

    /** A check: its id, its page, what it claims, whether it needs Minecraft, and its run. */
    public record Check(String id, String page, String claim, boolean inGame, Run run) {
        public Check {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(page, "page");
            Objects.requireNonNull(claim, "claim");
            Objects.requireNonNull(run, "run");
        }
    }

    /** Measures and judges, stepped once a frame. */
    @FunctionalInterface
    public interface Run {
        /** The judgement at {@code frame} (0 the first), or null to be stepped again. */
        @Nullable
        Result step(int frame);
    }

    /** How a check came out. */
    public enum Status { PASS, FAIL, SKIPPED }

    /** A check's outcome and the value it measured. */
    public record Result(Status status, String value) {
        public static Result pass(String value) {
            return new Result(Status.PASS, value);
        }

        public static Result fail(String value) {
            return new Result(Status.FAIL, value);
        }

        public static Result skip(String reason) {
            return new Result(Status.SKIPPED, reason);
        }
    }

    // Threads: guarded by the class
    private static final Map<String, Check> CHECKS = new LinkedHashMap<>();
    private static final Map<String, Result> RESULTS = new ConcurrentHashMap<>();
    private static volatile int revision;

    private GalleryChecks() {
    }

    /** Adds a check that runs everywhere, the harness included. */
    public static synchronized void add(String id, String page, String claim, Run run) {
        put(new Check(id, page, claim, false, run));
    }

    /** Adds a check that needs Minecraft: skipped in the harness. */
    public static synchronized void addInGame(String id, String page, String claim, Run run) {
        put(new Check(id, page, claim, true, run));
    }

    private static void put(Check check) {
        if (CHECKS.putIfAbsent(check.id(), check) != null) {
            throw new IllegalArgumentException("a gallery check named " + check.id() + " already exists");
        }
    }

    /** Every check, in the order added. */
    public static synchronized List<Check> all() {
        return new ArrayList<>(CHECKS.values());
    }

    /** {@code page}'s checks. */
    public static synchronized List<Check> of(String page) {
        List<Check> out = new ArrayList<>();
        for (Check c : CHECKS.values()) if (c.page().equals(page)) out.add(c);
        return out;
    }

    /** A check's last result in this process; null before it ran. */
    @Nullable
    public static Result result(String id) {
        return RESULTS.get(id);
    }

    /** Moves with every result recorded: a view showing results compares it each frame. */
    public static int revision() {
        return revision;
    }

    /** Whether Minecraft runs here: an in-game check is skipped where it does not. */
    public static boolean inGame() {
        return !"none".equals(CgModLoader.name());
    }

    /** Records {@code check}'s result: kept, logged, written. Frame thread. */
    static void record(Check check, Result result) {
        RESULTS.put(check.id(), result);
        String name = "gallery." + check.id();
        switch (result.status()) {
            case PASS -> CrystalGuiCore.LOGGER.info("{} is {}", name, result.value());
            case FAIL -> CrystalGuiCore.LOGGER.warn("{}: false ({})", name, result.value());
            case SKIPPED -> CrystalGuiCore.LOGGER.info("{} skipped: {}", name, result.value());
        }
        write();
        revision++;
    }

    /** The results so far as {@code crystalgui/gallery/results.json}: the sweep collects one per client. */
    private static void write() {
        StringBuilder json = new StringBuilder("{\n  \"loader\": \"").append(escape(CgModLoader.name()))
                .append("\",\n  \"results\": {");
        boolean first = true;
        for (Check c : all()) {
            Result r = RESULTS.get(c.id());
            if (r == null) continue;
            json.append(first ? "\n" : ",\n").append("    \"").append(escape(c.id())).append("\": {\"status\": \"")
                    .append(r.status()).append("\", \"value\": \"").append(escape(r.value())).append("\"}");
            first = false;
        }
        json.append("\n  }\n}\n");
        Path file = CgGameDirectory.game().resolve("crystalgui").resolve("gallery").resolve("results.json");
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, json.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            CrystalGuiCore.LOGGER.warn("gallery results not written to {}: {}", file, e.toString());
        }
    }

    private static String escape(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                default -> {
                    if (ch < 0x20) out.append(String.format("\\u%04x", (int) ch));
                    else out.append(ch);
                }
            }
        }
        return out.toString();
    }

    /**
     * A run of checks, one after another, stepped once a frame: what the Checks page's Run button and the gauntlet drive.
     *
     * <pre>{@code
     * GalleryChecks.Runner run = new GalleryChecks.Runner(gallery.allChecks());
     * // each frame:
     * if (!run.done()) run.frame();
     * }</pre>
     */
    public static final class Runner {
        private final List<Check> checks;
        private int index, frame;

        public Runner(List<Check> checks) {
            this.checks = new ArrayList<>(checks);
        }

        public boolean done() {
            return index >= checks.size();
        }

        /** The check running now; null once done. */
        @Nullable
        public Check current() {
            return done() ? null : checks.get(index);
        }

        /** Steps the current check, moving on as it answers. Frame thread. */
        public void frame() {
            if (done()) return;
            Check check = checks.get(index);
            Result result;
            if (check.inGame() && !inGame()) {
                result = Result.skip("needs Minecraft");
            } else if (frame >= TIMEOUT_FRAMES) {
                result = Result.fail("no judgement in " + TIMEOUT_FRAMES + " frames");
            } else {
                try {
                    result = check.run().step(frame);
                } catch (RuntimeException | LinkageError e) {
                    result = Result.fail("threw " + e);
                    CrystalGuiCore.LOGGER.error("gallery check {} threw", check.id(), e);
                }
            }
            frame++;
            if (result == null) return;
            record(check, result);
            index++;
            frame = 0;
        }
    }
}
