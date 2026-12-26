package com.crystalgui.harness.scene.conformance;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Judges pictures on worker threads and appends a line each to {@code results.tsv}:
 * {@code index, status, differs, inked cells, frames}. Writes only the pictures that don't match, as
 * {@code t<index>.png}. Chrome's are {@code t<index>.png} and, for CSS, {@code r<index>.png} of its reference.
 *
 * <pre>{@code
 * results.picture(page.index(), page.comparison(), rgb, frames);   // any thread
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

    Results(Path chrome, Path out) throws IOException {
        this.chrome = chrome;
        this.out = out;
        Files.createDirectories(out);
        lines = new PrintWriter(Files.newBufferedWriter(out.resolve("results.tsv"), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND), true);
    }

    /** {@code raw} is RGBA bytes, premultiplied, bottom row first. Waits while the workers are far behind. */
    void picture(int index, Comparison comparison, byte[] raw, int frames) {
        long asked = System.nanoTime();
        room.acquireUninterruptibly();
        waited.addAndGet(System.nanoTime() - asked);
        workers.execute(() -> {
            long begun = System.nanoTime();
            try {
                judge(index, comparison, pixels(raw), frames);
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
    }

    private void judge(int index, Comparison comparison, int[] pixels, int frames) throws IOException {
        Path shot = chrome.resolve("t" + index + ".png");
        if (!Files.exists(shot)) {
            line(index, "no-chrome", 0, 0, frames);
            return;
        }
        int[] theirs = read(shot);
        if (comparison == Comparison.CSS) {
            Path reference = chrome.resolve("r" + index + ".png");
            if (!Files.exists(reference) || !Comparison.passes(theirs, read(reference))) {
                line(index, "chrome-fails", 0, 0, frames);
                return;
            }
            // The index the page draws in cells: a picture of another test shows another number
            int drawn = 0;
            for (int k = 0; k < CssPage.BITS; k++) if ((pixels[598 * WIDTH + 665 + 10 * k] >> 16 & 255) < 128) drawn |= 1 << k;
            if (drawn != index) {
                line(index, "stale", 0, 0, frames);
                write(index, pixels);
                return;
            }
            for (int y = 596; y < HEIGHT; y++) {
                for (int x = 660; x < WIDTH; x++) pixels[y * WIDTH + x] = theirs[y * WIDTH + x] = 0xFFFFFF;
            }
        }
        Comparison.Verdict verdict = comparison.compare(pixels, theirs);
        line(index, verdict.status(), verdict.differs(), verdict.ink(), frames);
        if (!verdict.status().equals("match")) write(index, pixels);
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
        synchronized (lines) {
            lines.println(index + "\t" + status + "\t" + differs + "\t" + ink + "\t" + frames);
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
