package com.crystalgui.harness;

import com.crystalgui.fs.Resource;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.trace.CgFrameRecord;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.trace.CgTraceSnapshot;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.fs.CgPath;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.preview.PagePreview;
import com.crystalgui.workbench.preview.PreviewLayout;
import com.crystalgui.workbench.preview.PreviewSplit;
import org.joml.Vector2f;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * What wheeling through a file costs the editor: each file opened as its text, its preview and both side by side, then
 * wheeled down over each half that shows.
 *
 * <pre>{@code
 * FileScrollProbe probe = new FileScrollProbe(warmup, List.of(CgPath.of("orrery", "samples/stress.md")), application, workbench);
 * if (probe.frame()) running = false;   // once a host frame, on the render thread; true once it has printed
 * }</pre>
 *
 * <p>Prints {@code [file-scroll]} lines: how long the file took to show, then, for each scroll, the editor's new pictures a
 * second, the time between them, and its most expensive zones. Record {@code crystalgui.frame,crystalgui.flow}.</p>
 */
public final class FileScrollProbe {

    private static final double NOTCHES_PER_SECOND = 30;
    private static final long SCROLL_NANOS = 2_500_000_000L, SETTLE_NANOS = 1_500_000_000L, OPEN_LIMIT_NANOS = 25_000_000_000L;

    private enum Turn {
        TEXT(PreviewLayout.TEXT, true), PREVIEW(PreviewLayout.PREVIEW, false), PREVIEW_AGAIN(PreviewLayout.PREVIEW, false),
        BOTH_TEXT(PreviewLayout.BOTH, true), BOTH_PREVIEW(PreviewLayout.BOTH, false);

        final PreviewLayout layout;
        final boolean overText;

        Turn(PreviewLayout layout, boolean overText) {
            this.layout = layout;
            this.overText = overText;
        }
    }

    /** {@code -Dcrystalgui.harness.desktop.fileScroll.turns=PREVIEW,PREVIEW_AGAIN}: these alone. */
    private static final List<Turn> TURNS = turns(System.getProperty("crystalgui.harness.desktop.fileScroll.turns", ""));

    private static List<Turn> turns(String names) {
        if (names.isEmpty()) return List.of(Turn.values());
        List<Turn> chosen = new ArrayList<>();
        for (String each : names.split(",")) chosen.add(Turn.valueOf(each.trim()));
        return chosen;
    }

    private final int startFrame;
    private final List<CgPath> files;
    private final AppDocument application;
    private final Workbench workbench;

    private int frame, file = -1, turn, notches;
    private long since, lastPresented = -1, lastPicture, fromFrame;
    private boolean scrolling, waiting;
    private final List<Long> gaps = new ArrayList<>();
    /** Written on the editor's thread. */
    private volatile boolean shown;
    private volatile float top;

    public FileScrollProbe(int startFrame, List<CgPath> files, AppDocument application, Workbench workbench) {
        this.startFrame = startFrame;
        this.files = files;
        this.application = application;
        this.workbench = workbench;
    }

    /** @return true once every file is done */
    public boolean frame() {
        if (frame++ < startFrame) return false;
        long now = System.nanoTime();
        if (file < 0 || turn == TURNS.size()) {
            if (++file == files.size()) return true;
            turn = 0;
            CgPath path = files.get(file);
            application.execute(() -> workbench.open(Resource.of(path)));
            begin(System.nanoTime());
        }
        Turn at = TURNS.get(turn);
        long presented = application.presentedFrames();
        if (scrolling) {
            if (presented != lastPresented) {
                gaps.add(now - lastPicture);
                lastPresented = presented;
                lastPicture = now;
            }
            if (notches < (now - since) / 1e9 * NOTCHES_PER_SECOND) {
                notches++;
                application.execute(() -> wheel(at));
            }
            if (now - since >= SCROLL_NANOS) {
                report(at, now);
                scrolling = false;
                turn++;
                if (turn < TURNS.size()) begin(System.nanoTime());
            }
            return false;
        }
        if (waiting) {
            application.execute(() -> look(at));
            if (!shown && now - since < OPEN_LIMIT_NANOS) return false;
            line("%s %s: %s after %.0f ms", files.get(file).name(), at, shown ? "shown" : "NOT SHOWN", (now - since) / 1e6);
            CgTraceSnapshot snapshot = CgTrace.snapshot();
            // Only the frames that were long: looking through the rest took a second a file
            for (CgFrameRecord record : snapshot.frames()) if (record.endNanos() >= since && record.wallNanos() >= 25_000_000L) for (CgTraceSnapshot.ZoneView zone : snapshot.zonesIn(record)) {
                if (zone.startNanos() < since || zone.millis() < 25) continue;
                line("    opening: %6.0f ms after %5.0f  %s on %s", zone.millis(), (zone.startNanos() - since) / 1e6, zone.name(), zone.thread());
            }
            waiting = false;
            since = System.nanoTime();
            return false;
        }
        if (now - since < SETTLE_NANOS) return false;
        scrolling = true;
        gaps.clear();
        notches = 0;
        since = lastPicture = now;
        lastPresented = presented;
        fromFrame = CgTrace.currentFrameIndex() + 1;
        return false;
    }

    private void begin(long now) {
        since = now;
        waiting = true;
        shown = false;
    }

    private TextEditor text() {
        return workbench.editorFor(files.get(file));
    }

    private PreviewSplit split() {
        TextEditor text = text();
        return text == null ? null : PreviewSplit.around(text);
    }

    private void look(Turn at) {
        PreviewSplit split = split();
        // A file with no preview is its text
        if (split == null && (at != Turn.TEXT || text() == null)) return;
        if (split != null && split.layout() != at.layout) split.choose(at.layout);
        UIElement over = at.overText ? text() : ((PagePreview) split.preview()).scroller();
        Box box = over.box();
        if (box == null || box.height() < 1f) return;
        if (at == Turn.PREVIEW_AGAIN) box.setScroll(0f, 0f);
        shown = at.overText || box.maxScrollTop() > 0f;
    }

    private void wheel(Turn at) {
        PreviewSplit split = split();
        if (split == null && at != Turn.TEXT) return;
        UIElement over = at.overText ? text() : ((PagePreview) split.preview()).scroller();
        Box box = over.box();
        if (box == null) return;
        Vector2f p = Transform2D.apply(box.localToWorld(), box.width() * 0.4f, box.height() * 0.5f);
        application.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) p.x, (int) p.y, 0, 0,
                CgMouseCodes.NONE, false, 1f, System.currentTimeMillis()));
        top = at.overText ? text().scrollTop() : box.scrollTop();
    }

    private void report(Turn at, long now) {
        long[] times = gaps.stream().mapToLong(Long::longValue).sorted().toArray();
        double seconds = (now - since) / 1e9;
        line("%s %s: %d pictures in %.1f s, between them median %.1f / p95 %.1f / max %.1f ms; now at %.0f px", files.get(file).name(),
                at, times.length, seconds, at(times, 0.5), at(times, 0.95), at(times, 1), top);
        LocalTime ended = LocalTime.now();
        line("  from %s to %s", ended.minusNanos(now - since), ended);
        CgTraceSnapshot snapshot = CgTrace.snapshot();
        Map<String, long[]> zones = new TreeMap<>();
        Map<String, Long> counts = new TreeMap<>();
        List<Long> turns = new ArrayList<>();
        List<CgTraceSnapshot.ZoneView> all = new ArrayList<>();
        CgTraceSnapshot.ZoneView slowest = null;
        long to = CgTrace.currentFrameIndex() - 1;
        for (CgFrameRecord record : snapshot.frames()) {
            if (record.index() < fromFrame || record.index() > to) continue;
            for (CgTraceSnapshot.CounterView each : snapshot.countersIn(record)) counts.merge(each.name(), each.value(), Long::sum);
            for (CgTraceSnapshot.ZoneView zone : snapshot.zonesIn(record)) {
                long[] sum = zones.computeIfAbsent(zone.name(), key -> new long[2]);
                sum[0]++;
                sum[1] += zone.durationNanos();
                all.add(zone);
            }
        }
        // The editor's own frames, several to one turn of its sequence: the pictures above are the desktop's, which shows an
        // old one again. A frame is the document's, then its paint
        List<CgTraceSnapshot.ZoneView> sequences = new ArrayList<>();
        for (CgTraceSnapshot.ZoneView zone : all) if (zone.name().startsWith("sequence:app:")) sequences.add(zone);
        all.sort((a, b) -> Long.compare(a.startNanos(), b.startNanos()));
        for (CgTraceSnapshot.ZoneView turn : sequences) {
            CgTraceSnapshot.ZoneView frame = null;
            for (CgTraceSnapshot.ZoneView zone : all) {
                if (!zone.thread().equals(turn.thread()) || zone.startNanos() < turn.startNanos() || zone.endNanos() > turn.endNanos()) continue;
                if (zone.name().equals("doc:frame")) frame = zone;
                if (!zone.name().equals("paint:tree") || frame == null) continue;
                CgTraceSnapshot.ZoneView whole = new CgTraceSnapshot.ZoneView("editor frame", "", zone.thread(), "", 0,
                        frame.startNanos(), zone.endNanos());
                turns.add(whole.durationNanos());
                if (slowest == null || whole.durationNanos() > slowest.durationNanos()) slowest = whole;
                frame = null;
            }
        }
        // In the order they came: a page that loads as it is reached is slow first, and then isn't
        StringBuilder order = new StringBuilder("  in order:");
        for (long each : turns) order.append(' ').append(Math.round(each / 1e6));
        line("%s", order);
        long[] own = turns.stream().mapToLong(Long::longValue).sorted().toArray();
        line("  the editor's own frames: %d, %.0f a second; each median %.1f / p95 %.1f / max %.1f ms", own.length, own.length / seconds,
                at(own, 0.5), at(own, 0.95), at(own, 1));
        int pictures = Math.max(1, own.length);
        zones.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1])).limit(26).forEach(e ->
                line("    %-40s %7.2f ms a frame, n=%d", e.getKey(), e.getValue()[1] / 1e6 / pictures, e.getValue()[0]));
        counts.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).filter(e -> e.getValue() >= pictures / 2).forEach(e ->
                line("    count %-44s %.1f a frame", e.getKey(), e.getValue() / (double) pictures));
        if (slowest != null) {
            CgTraceSnapshot.ZoneView in = slowest;
            line("  the slowest, in order:");
            all.stream().filter(zone -> zone.thread().equals(in.thread()) && zone.startNanos() >= in.startNanos()
                    && zone.endNanos() <= in.endNanos() && zone.durationNanos() > 300_000L)
                    .sorted((a, b) -> Long.compare(a.startNanos(), b.startNanos())).limit(70)
                    .forEach(zone -> line("    %s%s %.1f", "  ".repeat(zone.depth()), zone.name(), zone.millis()));
        }
        if (snapshot.droppedZones() > 0) line("    WARNING: %d zones dropped", snapshot.droppedZones());
    }

    private static double at(long[] sorted, double q) {
        return sorted.length == 0 ? 0 : sorted[(int) Math.min(sorted.length - 1, Math.round(q * (sorted.length - 1)))] / 1e6;
    }

    private static void line(String format, Object... args) {
        System.out.printf(Locale.ROOT, "[file-scroll] " + format + "%n", args);
    }
}
