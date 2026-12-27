package com.crystalgui.harness.scene.conformance;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javax.annotation.Nullable;

/**
 * Judges pictures on worker threads and appends a line each to {@code results.tsv}:
 * {@code index, status, differs, inked cells, frames, chrome}. Writes only the pictures that don't match, as
 * {@code t<index>.png}.
 *
 * <p>A test that names references is judged against them ({@link References}): {@code match}, {@code off} or
 * {@code near}, an {@code off} by so little that it should be drawn again alone, with
 * {@code differs} in pixels, and {@code chrome} its verdict against Chrome's picture, {@code -} where there is none. A
 * page that is only a reference gets the line {@code drawn}. A test that names none is judged against Chrome's alone.
 * Chrome's are {@code t<k>.png} and, for CSS, {@code r<k>.png} of its reference, {@code k} from {@link #chromeIndex}.</p>
 *
 * <pre>{@code
 * results.picture(page.index(), page.comparison(), rgb, frames, false);   // any thread; true if it stood in
 * results.failed(index, "a parse threw");
 * results.close();                                                // waits for what is queued
 * }</pre>
 */
final class Results implements AutoCloseable {

    private static final int WIDTH = Comparison.WIDTH, HEIGHT = Comparison.HEIGHT, QUEUED = 64;

    private final Path chrome, out;
    private final PrintWriter lines;
    private final int threads = Math.max(2, Runtime.getRuntime().availableProcessors() - 2);
    // Daemons: a run stopped part way (a profile, --seconds) still ends
    private final ExecutorService workers = Executors.newFixedThreadPool(threads, work -> {
        Thread thread = new Thread(work, "conformance-judge");
        thread.setDaemon(true);
        return thread;
    });
    private final Semaphore room = new Semaphore(QUEUED);
    private final AtomicLong waited = new AtomicLong(), reading = new AtomicLong(), writing = new AtomicLong(),
            judging = new AtomicLong();

    final References references = new References();
    private final Map<Integer, Integer> chromeIndex = new ConcurrentHashMap<>();
    private final Map<Integer, Comparison> comparisons = new ConcurrentHashMap<>();

    Results(Path chrome, Path out) throws IOException {
        this.chrome = chrome;
        this.out = out;
        Files.createDirectories(out);
        lines = new PrintWriter(Files.newBufferedWriter(out.resolve("results.tsv"), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND), true);
    }

    /** The number Chrome's picture of a test is filed under, where its recording numbered it differently. */
    void chromeIndex(int index, int recorded) {
        chromeIndex.put(index, recorded);
    }

    /** {@code raw} is RGBA bytes, premultiplied, bottom row first. Waits while the workers are far behind. */
    void picture(int index, Comparison comparison, byte[] raw, int frames, boolean stoodIn) {
        long asked = System.nanoTime();
        room.acquireUninterruptibly();
        waited.addAndGet(System.nanoTime() - asked);
        workers.execute(() -> {
            long begun = System.nanoTime();
            try {
                judge(index, comparison, pixels(raw), frames, stoodIn);
            } catch (IOException | RuntimeException e) {
                line(index, "failed", 0, 0, frames);
                e.printStackTrace();
            } finally {
                judging.addAndGet(System.nanoTime() - begun);
                room.release();
            }
        });
    }

    void failed(int index, String why) {
        System.out.println("[conformance] " + index + " failed: " + why);
        line(index, "failed", 0, 0, 0);
        if (references.isReference(index)) workers.execute(() -> references.lost(index).forEach(this::judged));
    }

    /** Every picture is written, not only those that don't match. */
    private static final boolean KEEP = Boolean.getBoolean("crystalgui.harness.conformance.keep");

    private void judge(int index, Comparison comparison, int[] pixels, int frames, boolean stoodIn) throws IOException {
        if (comparison == Comparison.CSS) {
            // The index the page draws in cells: a picture of another test shows another number
            int drawn = 0;
            int middle = (Pages.BITS_Y + 2) * WIDTH + Pages.BITS_X + 4;
            for (int k = 0; k < Pages.BITS; k++) if ((pixels[middle + Pages.CELL * k] >> 16 & 255) < 128) drawn |= 1 << k;
            if (drawn != index) {
                line(index, "stale", 0, 0, frames);
                write(index, pixels);
                if (references.isReference(index)) references.lost(index).forEach(this::judged);
                return;
            }
        }
        unstamp(pixels);
        comparisons.put(index, comparison);
        if (references.isTest(index) || references.isReference(index)) {
            references.drawn(index, pixels, frames, stoodIn).forEach(this::judged);
            if (!references.isTest(index)) line(index, "drawn", 0, 0, frames);
            return;
        }
        Comparison.Verdict verdict = against(index, comparison, pixels);
        if (verdict == null) {
            line(index, "no-chrome", 0, 0, frames);
            return;
        }
        line(index, verdict.status(), verdict.differs(), verdict.ink(), frames);
        if (KEEP || !verdict.status().equals("match")) write(index, pixels);
    }

    private void judged(References.Judged test) {
        try {
            if (test.missing() != null) System.out.println("[conformance] " + test.test() + " failed: " + test.missing());
            Comparison.Verdict chromes = against(test.test(), comparisons.get(test.test()), test.pixels());
            line(test.test(), test.passed() ? "match" : test.near() ? "near" : "off", test.differs(), 0, test.frames(),
                    chromes == null ? "-" : chromes.status());
            if (!test.passed() || chromes != null && !chromes.status().equals("match")
                    && !chromes.status().equals("chrome-fails")) write(test.test(), test.pixels());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The verdict against Chrome's picture of a test, {@code chrome-fails} where Chrome fails it; null without one. */
    @Nullable
    private Comparison.Verdict against(int index, Comparison comparison, int[] pixels) throws IOException {
        int recorded = chromeIndex.getOrDefault(index, chromeIndex.isEmpty() ? index : -1);
        Path shot = chrome.resolve("t" + recorded + ".png");
        if (!Files.exists(shot)) return null;
        int[] theirs = read(shot);
        Path reference = chrome.resolve("r" + recorded + ".png");
        if (comparison == Comparison.CSS && Files.exists(reference) && !Comparison.passes(theirs, read(reference))) {
            return new Comparison.Verdict("chrome-fails", 0, 0);
        }
        unstamp(theirs);
        return comparison.compare(pixels, theirs);
    }

    /** The cells blanked, in the old recordings' place too: they differ between any two pages. */
    private static void unstamp(int[] pixels) {
        for (int y = Pages.BITS_Y; y < HEIGHT; y++) {
            for (int x = Pages.BITS_X; x < WIDTH; x++) pixels[y * WIDTH + x] = 0xFFFFFF;
        }
    }

    /** RGBA bytes, premultiplied, bottom row first, over white. */
    private static int[] pixels(byte[] raw) {
        int w = WIDTH, h = HEIGHT;
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            int from = (h - 1 - y) * w * 4;
            for (int x = 0; x < w; x++, from += 4) {
                int bare = 255 - (raw[from + 3] & 255);
                out[y * w + x] = Math.min(255, (raw[from] & 255) + bare) << 16
                        | Math.min(255, (raw[from + 1] & 255) + bare) << 8
                        | Math.min(255, (raw[from + 2] & 255) + bare);
            }
        }
        return out;
    }

    private void line(int index, String status, int differs, int ink, int frames) {
        line(index, status, differs, ink, frames, "-");
    }

    private void line(int index, String status, int differs, int ink, int frames, String chromes) {
        synchronized (lines) {
            lines.println(index + "\t" + status + "\t" + differs + "\t" + ink + "\t" + frames + "\t" + chromes);
        }
    }

    private int[] read(Path png) throws IOException {
        long begun = System.nanoTime();
        int[] pixels = Pictures.read(png);
        reading.addAndGet(System.nanoTime() - begun);
        return pixels;
    }

    private void write(int index, int[] pixels) throws IOException {
        long begun = System.nanoTime();
        Pictures.writePng(out.resolve("t" + index + ".png"), pixels);
        writing.addAndGet(System.nanoTime() - begun);
    }

    @Override
    public void close() {
        workers.shutdown();
        try {
            if (!workers.awaitTermination(5, TimeUnit.MINUTES)) throw new UncheckedIOException(new IOException("judging never ended"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        lines.close();
        System.out.printf("[conformance] %d workers: judged %.1f s (read %.1f, written %.1f), frame thread waited %.1f s%n",
                threads, judging.get() / 1e9, reading.get() / 1e9, writing.get() / 1e9, waited.get() / 1e9);
    }
}
