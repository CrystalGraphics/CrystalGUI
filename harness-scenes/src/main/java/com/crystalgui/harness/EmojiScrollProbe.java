package com.crystalgui.harness;

import com.crystalgraphics.trace.CgFrameRecord;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.trace.CgTraceSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * What wheel-scrolling the emoji picker makes the text engine generate: opens it, wheels to the bottom at a steady
 * rate, jumps back to the top and wheels down again over a warm atlas. Endless, it then wheels up and down until the
 * run ends, for a fault that takes minutes of scrolling to show.
 *
 * <pre>{@code
 * EmojiScrollProbe probe = new EmojiScrollProbe(warmup, notchesPerSecond, false, target);
 * if (probe.frame()) running = false;   // once a frame on the document's thread; true once it has printed
 * }</pre>
 *
 * <p>Prints {@code [emoji-scroll]} lines per phase: glyph jobs and their worker time, render-thread rasters, glyphs
 * drawn as a stand-in or not at all, pictures held back, and uploads. Record {@code crystalgraphics.text},
 * {@code .async} and {@code .misc}.</p>
 */
public final class EmojiScrollProbe {

    /** What the probe drives, on the document's thread. */
    public interface Target {
        /** Opens the picker. */
        void open();

        /** One wheel event of {@code notches} over the grid; positive scrolls down. */
        void wheel(float notches);

        /** The grid's scroll offset and its largest, or null while it is not laid out. */
        float[] scroll();

        /** Back to the top, at once. */
        void rewind();
    }

    private static final long SETTLE_NANOS = 2_000_000_000L;
    private static final long REWIND_NANOS = 1_000_000_000L;

    private enum Phase {
        OPEN("opening, 2 s"),
        COLD("scrolling down, cold"),
        TAIL("2 s after the scroll stops"),
        REWIND(null),
        WARM("scrolling down again, warm"),
        ENDLESS(null);

        final String title;

        Phase(String title) {
            this.title = title;
        }
    }

    private static final class Span {
        long fromFrame = -1, toFrame, startNanos, endNanos;
        float scrolled;
        int notches;
        final List<Long> frameNanos = new ArrayList<>();
    }

    private final int startFrame;
    private final double notchesPerSecond;
    private final boolean endless;
    private final Target target;
    private float direction = -1f;
    private int passes;
    private final Span[] spans = new Span[Phase.values().length];
    private int frame;
    private Phase phase;
    private long lastFrameNanos;
    private boolean done;

    public EmojiScrollProbe(int startFrame, double notchesPerSecond, boolean endless, Target target) {
        this.startFrame = startFrame;
        this.notchesPerSecond = notchesPerSecond;
        this.endless = endless;
        this.target = target;
    }

    /** @return true once it has printed */
    public boolean frame() {
        if (done) return true;
        long now = System.nanoTime();
        if (frame++ < startFrame) return false;
        if (phase == null) {
            enter(Phase.OPEN, now);
            target.open();
            lastFrameNanos = now;
            return false;
        }
        Span span = spans[phase.ordinal()];
        if (phase != Phase.ENDLESS) span.frameNanos.add(now - lastFrameNanos);
        lastFrameNanos = now;
        long in = now - span.startNanos;
        float[] scroll = target.scroll();
        switch (phase) {
            case OPEN -> {
                if (in >= SETTLE_NANOS && scroll != null && scroll[1] > 0f) enter(Phase.COLD, now);
            }
            case COLD, WARM -> {
                int due = (int) (in / 1e9 * notchesPerSecond) + 1;
                if (scroll != null) span.scrolled = scroll[0];
                if (scroll != null && scroll[0] >= scroll[1] - 1f) {
                    if (phase == Phase.COLD) enter(Phase.TAIL, now);
                    else if (endless) {
                        finish(now);
                        enter(Phase.ENDLESS, now);
                        done = false;
                    } else finish(now);
                } else if (span.notches < due) {
                    target.wheel(1f);
                    span.notches++;
                }
            }
            case TAIL -> {
                if (in >= SETTLE_NANOS) {
                    enter(Phase.REWIND, now);
                    target.rewind();
                }
            }
            case REWIND -> {
                if (in >= REWIND_NANOS) enter(Phase.WARM, now);
            }
            case ENDLESS -> {
                if (scroll == null) break;
                if (direction < 0 ? scroll[0] <= 1f : scroll[0] >= scroll[1] - 1f) {
                    direction = -direction;
                    line("pass %d done, %.0f s endless", ++passes, in / 1e9);
                }
                if (span.notches < (int) (in / 1e9 * notchesPerSecond) + 1) {
                    target.wheel(direction);
                    span.notches++;
                }
            }
        }
        return done;
    }

    private void enter(Phase next, long now) {
        close(now);
        phase = next;
        Span span = spans[next.ordinal()] = new Span();
        span.fromFrame = CgTrace.currentFrameIndex();
        span.startNanos = now;
    }

    private void close(long now) {
        if (phase == null) return;
        Span span = spans[phase.ordinal()];
        span.toFrame = CgTrace.currentFrameIndex() - 1;
        span.endNanos = now;
    }

    private void finish(long now) {
        close(now);
        done = true;
        CgTraceSnapshot snapshot = CgTrace.snapshot();
        for (Phase p : Phase.values()) {
            if (p.title != null) report(snapshot, p.title, spans[p.ordinal()]);
        }
    }

    private void report(CgTraceSnapshot snapshot, String title, Span span) {
        Map<String, Long> totals = new TreeMap<>();
        Map<String, Long> framesWith = new TreeMap<>();
        Map<String, Long> peaks = new TreeMap<>();
        Map<String, long[]> zones = new TreeMap<>();
        int frames = 0;
        for (CgFrameRecord record : snapshot.frames()) {
            if (record.index() < span.fromFrame || record.index() > span.toFrame) continue;
            frames++;
            Map<String, Long> here = new TreeMap<>();
            for (CgTraceSnapshot.CounterView counter : snapshot.countersIn(record)) {
                here.merge(counter.name(), counter.value(), Long::sum);
                peaks.merge(counter.name(), counter.value(), Math::max);
            }
            here.forEach((name, value) -> {
                totals.merge(name, value, Long::sum);
                if (value > 0) framesWith.merge(name, 1L, Long::sum);
            });
            for (CgTraceSnapshot.ZoneView zone : snapshot.zonesIn(record)) {
                String name = zone.name();
                if (!(name.startsWith("worker.") || name.equals("msdfgen.generate") || name.equals("freetype.rasterize")
                        || name.equals("registry.drainCompletedGlyphs"))) continue;
                long[] sum = zones.computeIfAbsent(name, key -> new long[3]);
                sum[0]++;
                sum[1] += zone.durationNanos();
                sum[2] = Math.max(sum[2], zone.durationNanos());
            }
        }
        long[] times = span.frameNanos.stream().mapToLong(Long::longValue).sorted().toArray();
        double seconds = (span.endNanos - span.startNanos) / 1e9;
        line("== %s: %.1f s, %d frames traced; frame interval median %.1f / p95 %.1f / max %.1f ms", title, seconds,
                frames, at(times, 0.5), at(times, 0.95), at(times, 1));
        if (span.notches > 0) {
            line("   %d notches, scrolled %.0f px (%.0f px/s)", span.notches, span.scrolled, span.scrolled / seconds);
        }
        zones.forEach((name, sum) -> line("   zone %-32s n=%-6d total %.1f ms, max %.2f ms", name, sum[0],
                sum[1] / 1e6, sum[2] / 1e6));
        for (Map.Entry<String, Long> total : totals.entrySet()) {
            String name = total.getKey();
            if (name.startsWith("glyph.queueWaitUs")) {
                line("   %-42s peak %d", name, peaks.get(name));
            } else if (name.equals("glyph.msdfQueueDepth") || name.equals("glyph.warmPending")) {
                line("   %-42s peak %d", name, peaks.get(name));
            } else if (name.startsWith("glyph.") || name.startsWith("asyncCommit.") || name.endsWith(".held-incomplete")
                    || name.endsWith(".shown-degraded")) {
                line("   %-42s %d, in %d frames", name, total.getValue(), framesWith.getOrDefault(name, 0L));
            }
        }
        if (snapshot.droppedZones() > 0) line("   WARNING: %d zones dropped", snapshot.droppedZones());
    }

    private static double at(long[] sorted, double p) {
        if (sorted.length == 0) return 0;
        return sorted[Math.min(sorted.length - 1, (int) (sorted.length * p))] / 1e6;
    }

    private static void line(String format, Object... args) {
        System.out.println("[emoji-scroll] " + String.format(Locale.ROOT, format, args));
    }
}
