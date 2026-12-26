package com.crystalgui.harness.scene.conformance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.text.cache.CgFontRegistry;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.CgUiRenderer;
import com.crystalgui.ui.dom.UIDocument;

/**
 * Draws picture tests many at a time, each in a document and view of its own at 800 by 600, reads each picture back by
 * itself and judges it against Chrome's. A test's picture is taken once its paint left nothing missing or stood in for.
 *
 * <p>{@code -Dcrystalgui.harness.conformance.manifest=<file>}: a test a line, {@code index<TAB>css<TAB>tree file} or
 * {@code index<TAB>svg<TAB>path<TAB>kind<TAB>margin}, a path from {@code .root}. {@code .chrome}: the folder of Chrome's
 * pictures; {@code .out}: where {@code results.tsv} and the pictures that don't match go; {@code .slots} (16).</p>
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
    private static final long STAND_IN_NANOS = 250_000_000L, STAND_IN_MOST_NANOS = 6_000_000_000L;
    /** Past this a picture with something still missing is taken as it stands, and said. */
    private static final int CEILING = 240;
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
    }

    private final ArrayDeque<Page> waiting = new ArrayDeque<>();
    private final Slot[] slots = new Slot[Integer.getInteger(FLAG + "slots", 16)];
    private Results results;
    private Path root;
    private CgRenderStage.Registration screen;
    private int reading, taken, frames;
    private long declaringSince, started, loading, drawing, slowest;
    private String slowestWhat = "";
    private boolean running = true;
    /** Where the run's time went: tests of each kind, and how long they held their slots. */
    private final Held declaring = new Held(), stoodIn = new Held(), neverComplete = new Held();

    private static final class Held {
        int tests;
        long nanos;

        void add(long since) {
            tests++;
            nanos += System.nanoTime() - since;
        }

        @Override
        public String toString() {
            return tests + " tests, " + nanos / 100_000_000L / 10.0 + " s";
        }
    }

    @Override
    public void init(HarnessContext ctx) {
        root = Paths.get(System.getProperty("crystalgui.harness.wpt.root", "."));
        try {
            results = new Results(Paths.get(System.getProperty(FLAG + "chrome")), Paths.get(System.getProperty(FLAG + "out")));
            List<Page> pages = new ArrayList<>();
            for (String line : Files.readAllLines(Paths.get(System.getProperty(FLAG + "manifest")), StandardCharsets.UTF_8)) {
                if (!line.isBlank()) page(line.split("\t"), pages);
            }
            // Those declaring the same sit together, so they can run at once
            pages.sort(Comparator.comparing(Page::shared));
            waiting.addAll(pages);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        for (int i = 0; i < slots.length; i++) slots[i] = new Slot();
        screen = CgRenderStage.SCREEN.register(CgRenderStage.SCREEN_WIDGETS, this::draw);
    }

    private void draw(CgStageFrame stage) {
        if (started == 0) started = System.nanoTime();
        frames++;
        boolean busy = !waiting.isEmpty();
        for (Slot slot : slots) {
            long at = System.nanoTime();
            while (slot.page == null && startable()) load(slot);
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
            System.out.printf("[conformance] sharing some took %.1f s%n", (System.nanoTime() - declaringSince) / 1e9);
            System.out.println("[conformance] declaring shared names: " + declaring + "; waited on a stand-in: " + stoodIn
                    + "; never complete: " + neverComplete);
            running = false;
        }
    }

    private void page(String[] test, List<Page> into) {
        int index = Integer.parseInt(test[0]);
        try {
            into.add(test[1].equals("css") ? new CssPage(index, Paths.get(test[2]))
                    : new SvgPage(index, root, test[2], test[3], test.length > 4 ? test[4] : "0"));
        } catch (IOException e) {
            results.failed(index, e.toString());
        }
    }

    /** Whether the next test may start beside those running. */
    private boolean startable() {
        Page next = waiting.peek();
        if (next == null) return false;
        for (Slot slot : slots) {
            if (slot.page != null && !slot.page.shared().equals(next.shared())) return false;
        }
        return true;
    }

    private void load(Slot slot) {
        Page page = waiting.poll();
        if (!page.shared().isEmpty() && declaringSince == 0) {
            declaringSince = System.nanoTime();
            System.out.printf("[conformance] sharing none took %.1f s%n", (declaringSince - started) / 1e9);
        }
        try {
            UIDocument document = new UIDocument();
            document.styles().setZoom(1f, 1f);
            page.build(document);
            slot.page = page;
            slot.document = document;
            slot.age = 0;
            slot.stoodInSince = 0;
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
            boolean done = slot.age >= FLOOR && complete && (sharp || settled(slot.stoodInSince))
                    && page.ready()
                    && frame.picture() != null;
            if (!done && (slot.age < CEILING || System.nanoTime() - slot.since < page.patienceNanos())) {
                if (slot.age >= FLOOR) slot.paintAt = System.nanoTime() + REPAINT_NANOS;
                return;
            }
            if (!done) {
                System.out.println("[conformance] " + page.index() + " never came complete");
                neverComplete.add(slot.since);
            }
            if (!page.shared().isEmpty()) declaring.add(slot.since);
            if (slot.stoodInSince != 0) stoodIn.add(slot.stoodInSince);
            read(stage, frame, page.index(), page.comparison(), slot.age);
        } catch (RuntimeException | StackOverflowError e) {
            results.failed(page.index(), e.toString());
        }
        page.dispose();
        slot.page = null;
        slot.document = null;
    }

    private static boolean settled(long stoodInSince) {
        long waited = System.nanoTime() - stoodInSince;
        return waited >= STAND_IN_MOST_NANOS
                || waited >= STAND_IN_NANOS && CgFontRegistry.get().getPendingAsyncGlyphCount() == 0;
    }

    private void read(CgStageFrame stage, CgCanvasFrame frame, int index, Comparison comparison, int age) {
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
            results.picture(index, comparison, raw, age);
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
