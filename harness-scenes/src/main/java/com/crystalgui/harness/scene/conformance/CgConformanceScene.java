package com.crystalgui.harness.scene.conformance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.text.cache.CgFontRegistry;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.CgUiRenderer;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.ui.dom.UIDocument;

/**
 * Draws picture tests many at a time, each in a document and view of its own at 800 by 600, reads each picture back by
 * itself and judges it against the pages it names and Chrome's picture ({@link Results}). A test's picture is taken once its paint left nothing missing or stood in for.
 *
 * <p>{@code -Dcrystalgui.harness.conformance.manifest=<file>}: a test a line, {@code index<TAB>css<TAB>tree file} or
 * {@code index<TAB>svg<TAB>path<TAB>kind<TAB>margin}, a path from {@code .root}; either may end in {@code refs=} and the
 * pages it is judged against ({@link References}), a page of them on a line of its own, and {@code chrome=} and the number
 * Chrome's picture is filed under. {@code .chrome}: the folder of Chrome's pictures; {@code .out}: where {@code results.tsv} and the pictures that don't match go; {@code .active} (2 pages drawing at
 * once: more only contend); {@code .slots} (16, so a page
 * waiting on what it loads stands aside instead of holding one of those). {@code .alone}: true to draw one page at a
 * time, each from an empty glyph atlas, so its letters land in the same places in every run.</p>
 */
public class CgConformanceScene implements InteractiveSceneLifecycle {

    private static final String FLAG = "crystalgui.harness.conformance.";
    /** Frames every test is given: the first resolves what a page takes from its styles. */
    private static final int FLOOR = 3;
    /**
     * How long a stand-in glyph holds a picture before it is taken as the engine's answer: some never reach their tier.
     * By time, since on a busy machine one outlasts any count of frames; past the first limit only while no glyph is
     * left to make, and past the second regardless.
     */
    private static final long STAND_IN_NANOS = 250_000_000L, STAND_IN_MOST_NANOS = 30_000_000_000L;
    /** A page is given at least this many frames before its patience counts. */
    private static final int CEILING = 240;
    /** The longest the startup's own jobs may keep a page's patience from counting. */
    private static final long STARTUP_MOST_NANOS = 60_000_000_000L;
    private static final float STEP = 1f / 120f;
    /** How often a slot still waiting is painted again: every frame would be hundreds of paints for one answer. */
    private static final long REPAINT_NANOS = 20_000_000L;

    private static final class Slot {
        final CgUiRenderer.View view = CgUiRenderer.openView();
        @Nullable
        Page page;
        @Nullable
        UIDocument document;
        int age;
        long stoodInSince, since, paintAt;
        /** A web font was on its way in the last frame: one that has landed since is in the next. */
        boolean fontsAwaited;
    }

    private final ArrayDeque<Page> waiting = new ArrayDeque<>();
    private final boolean alone = Boolean.getBoolean(FLAG + "alone");
    private final Slot[] slots = new Slot[alone ? 1 : Integer.getInteger(FLAG + "slots", 16)];
    private final int active = Integer.getInteger(FLAG + "active", 2);
    private Results results;
    private Path root;
    private CgRenderStage.Registration screen;
    private int reading, taken, frames;
    private long started, loading, drawing, slowest;
    /** When a page last finished. Patience counts from here too: while others finish, what a page waits for is queued. */
    private long progressed;
    /** Done once the jobs queued at startup have run: web fonts and data: drawings wait their turn behind them. */
    private CompletableFuture<Void> startup;
    private String slowestWhat = "";
    private boolean running = true;
    @Override
    public void init(HarnessContext ctx) {
        root = Paths.get(System.getProperty("crystalgui.harness.wpt.root", "."));
        try {
            results = new Results(Paths.get(System.getProperty(FLAG + "chrome")), Paths.get(System.getProperty(FLAG + "out")));
            for (String line : Files.readAllLines(Paths.get(System.getProperty(FLAG + "manifest")), StandardCharsets.UTF_8)) {
                if (!line.isBlank()) page(line.split("\t"));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        for (int i = 0; i < slots.length; i++) slots[i] = new Slot();
        screen = CgRenderStage.SCREEN.register(CgRenderStage.SCREEN_WIDGETS, this::draw);
    }

    private void draw(CgStageFrame stage) {
        if (started == 0) {
            started = System.nanoTime();
            startup = CompletableFuture.runAsync(() -> { }, CgJob.executor(CgJobLane.BACKGROUND));
        }
        frames++;
        boolean busy = !waiting.isEmpty();
        int drawingNow = 0;
        for (Slot slot : slots) {
            if (slot.page != null && slot.paintAt == 0) drawingNow++;
        }
        for (Slot slot : slots) {
            long at = System.nanoTime();
            if (slot.page == null && drawingNow < active && !waiting.isEmpty()) {
                load(slot);
                if (slot.page != null) drawingNow++;
            }
            long loaded = System.nanoTime();
            loading += loaded - at;
            if (slot.page == null) continue;
            busy = true;
            if (loaded < slot.paintAt) continue;
            int index = slot.page.index();
            frame(stage, slot);
            long took = System.nanoTime() - loaded;
            drawing += took;
            if (took > slowest) {
                slowest = took;
                slowestWhat = index + " at " + frames;
            }
        }
        if (!busy && reading == 0 && running) {
            results.close();
            System.out.printf("[conformance] %d pictures in %d frames, %.1f s%n", taken, frames,
                    (System.nanoTime() - started) / 1e9);
            System.out.printf("[conformance] loading %.1f s, drawing %.1f s%n", loading / 1e9, drawing / 1e9);
            running = false;
        }
    }

    /** {@code index css tree}, {@code index html file}, {@code index markdown file sheet} or {@code index svg path kind margin}, then {@code refs=} and {@code chrome=} where known. */
    private void page(String[] test) {
        int index = Integer.parseInt(test[0]);
        for (String field : test) {
            if (field.startsWith("refs=")) results.references.expect(index, field.substring(5));
            if (field.startsWith("chrome=")) results.chromeIndex(index, Integer.parseInt(field.substring(7)));
        }
        waiting.add(test[1].equals("css") ? new HtmlPage(index, () -> ChromeTree.read(Paths.get(test[2])))
                : test[1].equals("html") ? new HtmlPage(index, () -> HtmlPage.file(Paths.get(test[2])))
                : test[1].equals("markdown") ? new HtmlPage(index, () -> HtmlPage.markdown(Paths.get(test[2]), Paths.get(test[3])))
                : test[3].equals("html") && SvgPage.laidOut(root.resolve(test[2])) ? new HtmlPage(index, () -> HtmlPage.file(root.resolve(test[2])))
                : new SvgPage(index, root, test[2], test[3], test.length > 4 ? test[4] : "0"));
    }

    private void load(Slot slot) {
        Page page = waiting.poll();
        try {
            if (alone) CgFontRegistry.get().releaseAll();
            UIDocument document = new UIDocument();
            document.styles().setZoom(1f, 1f);
            page.build(document);
            slot.page = page;
            slot.document = document;
            slot.age = 0;
            slot.stoodInSince = 0;
            slot.fontsAwaited = false;
            slot.since = System.nanoTime();
            slot.paintAt = 0;
        } catch (Exception | StackOverflowError e) {
            page.dispose();
            results.failed(page.index(), e.toString());
        }
    }

    private void frame(CgStageFrame stage, Slot slot) {
        Page page = slot.page;
        CgUiPaintContext paint = slot.view.paintContext();
        try {
            if (slot.age > 0) page.settle(slot.age);
            slot.document.frame(STEP, 800, 600);
            paint.recordFrame(800, 600);
            long degraded = paint.canvas().degradedDraws(), incomplete = paint.canvas().incompleteDraws();
            boolean sharp, complete;
            try {
                slot.document.paint(paint);
                sharp = paint.canvas().degradedDraws() == degraded;
                complete = paint.canvas().incompleteDraws() == incomplete;
            } catch (RuntimeException | StackOverflowError e) {
                paint.abortFrame();
                throw e;
            }
            CgCanvasFrame frame = paint.seal();
            slot.view.presenter().composites(false).present(stage, frame);
            slot.age++;
            if (!sharp && slot.stoodInSince == 0) slot.stoodInSince = System.nanoTime();
            boolean fonts = !slot.fontsAwaited;
            slot.fontsAwaited = FontFamilyCache.webFontsPending();
            boolean done = slot.age >= FLOOR && complete && (sharp || settled(slot.stoodInSince))
                    && fonts && !slot.fontsAwaited
                    && page.ready()
                    && frame.picture() != null;
            if (!startup.isDone() && System.nanoTime() - started < STARTUP_MOST_NANOS) {
                slot.since = System.nanoTime();
                if (slot.stoodInSince != 0) slot.stoodInSince = slot.since;
            }
            long waited = System.nanoTime() - Math.max(slot.since, progressed);
            if (!done && (slot.age < CEILING || waited < page.patienceNanos())) {
                if (slot.age >= FLOOR) slot.paintAt = System.nanoTime() + REPAINT_NANOS;
                return;
            }
            if (done) read(stage, frame, page.index(), page.comparison(), slot.age, !sharp,
                    sharp ? 0 : (System.nanoTime() - slot.stoodInSince) / 1_000_000);
            else results.failed(page.index(), "never came complete");
        } catch (RuntimeException | StackOverflowError e) {
            results.failed(page.index(), e.toString());
        }
        progressed = System.nanoTime();
        page.dispose();
        slot.page = null;
        slot.document = null;
    }

    private static boolean settled(long stoodInSince) {
        long waited = System.nanoTime() - stoodInSince;
        return waited >= STAND_IN_MOST_NANOS
                || waited >= STAND_IN_NANOS && CgFontRegistry.get().getPendingAsyncGlyphCount() == 0;
    }

    private void read(CgStageFrame stage, CgCanvasFrame frame, int index, Comparison comparison, int age,
            boolean stoodIn, long waitedMs) {
        if (stoodIn) System.out.printf("[conformance] %d taken with a stand-in after %d ms, %d glyphs pending, %d frames%n", index, waitedMs,
                CgFontRegistry.get().getPendingAsyncGlyphCount(), age);
        reading++;
        stage.recording().readback(frame.picture(), 0, 0, 0, 800, 600, data -> {
            reading--;
            if (++taken % 100 == 0) {
                System.out.printf("[conformance] %d taken, at %d, %d frames, %.1f s%n", taken, index, frames,
                        (System.nanoTime() - started) / 1e9);
                System.out.printf("[conformance] loading %.1f s, drawing %.1f s, longest %.0f ms (%s)%n",
                        loading / 1e9, drawing / 1e9, slowest / 1e6, slowestWhat);
            }
            // Only copied here: turning it into a picture is a worker's
            byte[] raw = new byte[Comparison.WIDTH * Comparison.HEIGHT * 4];
            data.get(data.position(), raw);
            results.picture(index, comparison, raw, age, stoodIn);
        });
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }

    @Override
    public boolean uses3DCamera() {
        return false;
    }

    @Override
    public void dispose() {
        if (screen != null) screen.close();
        for (Slot slot : slots) if (slot != null) slot.view.close();
    }
}
