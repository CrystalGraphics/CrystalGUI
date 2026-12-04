package com.crystalgui.app.effectgallery;

import java.util.Arrays;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgraphics.render.ui.CgUiRecorder;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.util.trace.CgChannels;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.core.trace.FrameStats;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * A page of many effects: {@value #LABELS} labels in the demo's seventeen styles, and what the window's frame costs with
 * them on screen: its interval, and the draws the canvas records in it, read from the trace while the page shows.
 */
final class PerformancePage extends UIElement {

    static final int LABELS = 170;
    /** Frames each sample window holds. */
    private static final int WINDOW = 120;

    @Nullable
    private static volatile PerformancePage shown;

    private final UIText interval = GalleryKit.text("-", "gg-stat-value"), draws = GalleryKit.text("-", "gg-stat-value"),
            labels = GalleryKit.text(String.valueOf(LABELS), "gg-stat-value");
    /** The last {@link #WINDOW} frames' intervals in ms and recorded draws, newest at {@code at - 1}. */
    final float[] intervals = new float[WINDOW];
    final long[] frameDraws = new long[WINDOW];
    int at, filled;

    PerformancePage() {
        addClass("gg-page");
        Samples s = new Samples("performance", this);
        UIElement stats = GalleryKit.row("gg-stats", stat(interval, "Frame, ms (median)"),
                stat(draws, "Draws recorded a frame (median)"), stat(labels, "Labels"));
        UIElement live = GalleryKit.card("Live", "Over the last " + WINDOW + " frames: a still page's labels are kept"
                + " from their first paint, so a frame records only what changed");
        live.append(stats);
        UIElement grid = GalleryKit.card(LABELS + " labels", "Each a demo style from CSS, at 28 px");
        UIElement cells = GalleryKit.element("eg-grid");
        for (int i = 0; i < LABELS; i++) {
            String[] station = EffectStations.STATIONS[i % EffectStations.STATIONS.length];
            UIText label = s.styled(new UIText(station[0]), station[1] + " font-size: 28px;");
            cells.append(label);
        }
        grid.append(cells);
        append(GalleryKit.header(EffectPage.PERFORMANCE), live, grid);
        // The trace's frame counters, the draw count's channel among them, only while the page is up
        whileConnected(() -> {
            FrameStats trace = FrameStats.compositor();
            trace.hold();
            boolean switched = !CgTrace.isEnabled(CgChannels.GL);
            CgTrace.setEnabled(CgChannels.GL, true);
            return () -> {
                if (switched) CgTrace.setEnabled(CgChannels.GL, false);
                trace.release();
            };
        });
        onConnected(() -> {
            shown = this;
            UIDocument d = document();
            if (d != null) d.animation().every(this, dt -> {
                Integer recorded = FrameStats.compositor().counts().get(CgUiRecorder.DRAWS);
                intervals[at] = dt * 1000f;
                frameDraws[at] = recorded == null ? 0 : recorded;
                at = (at + 1) % WINDOW;
                filled = Math.min(WINDOW, filled + 1);
                interval.setText(String.format(Locale.ROOT, "%.2f", median(intervals)));
                draws.setText(String.format(Locale.ROOT, "%.0f", medianOf(frameDraws)));
                return true;
            });
        });
    }

    private static UIElement stat(UIText value, String label) {
        return GalleryKit.row("gg-stat", value, GalleryKit.text(label, "gg-stat-label"));
    }

    float median(float[] values) {
        if (filled == 0) return 0f;
        float[] v = Arrays.copyOf(values, filled);
        Arrays.sort(v);
        return v[v.length / 2];
    }

    float medianOf(long[] values) {
        if (filled == 0) return 0f;
        long[] v = Arrays.copyOf(values, filled);
        Arrays.sort(v);
        return v[v.length / 2];
    }

    /** The most draws one frame of the window recorded. */
    long most() {
        long m = 0;
        for (int i = 0; i < filled; i++) m = Math.max(m, frameDraws[i]);
        return m;
    }

    static void checks() {
        GalleryChecks.add("effects.performance.frame", EffectPage.PERFORMANCE.id(),
                LABELS + " effect labels on screen hold the frame under 33 ms (median of " + WINDOW + " frames)", frame -> {
                    PerformancePage p = shown;
                    if (p == null) return frame < 300 ? null : Result.fail("the page never showed");
                    if (frame < WINDOW + 60) return null;
                    float ms = p.median(p.intervals);
                    String v = String.format(Locale.ROOT, "%.2f ms a frame; draws recorded a frame: %.0f median, %d at"
                            + " most", ms, p.medianOf(p.frameDraws), p.most());
                    return ms < 33.3f ? Result.pass(v) : Result.fail(v);
                });
    }
}
