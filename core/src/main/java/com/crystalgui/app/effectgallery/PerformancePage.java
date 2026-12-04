package com.crystalgui.app.effectgallery;

import java.util.Arrays;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * A page of many effects: {@value #LABELS} labels in the demo's seventeen styles, and the frame the gallery's document
 * runs at with them on screen. Those painted with a material paint every frame, their time running.
 */
final class PerformancePage extends UIElement {

    static final int LABELS = 170;
    /** Frames each sample window holds. */
    private static final int WINDOW = 120;

    @Nullable
    private static volatile PerformancePage shown;

    private final UIText interval = GalleryKit.text("-", "gg-stat-value"),
            labels = GalleryKit.text(String.valueOf(LABELS), "gg-stat-value");
    /** The last {@link #WINDOW} frames' intervals in ms, newest at {@code at - 1}. */
    final float[] intervals = new float[WINDOW];
    int at, filled;

    PerformancePage() {
        addClass("gg-page");
        Samples s = new Samples("performance", this);
        UIElement stats = GalleryKit.row("gg-stats", stat(interval, "Frame, ms (median)"), stat(labels, "Labels"));
        UIElement live = GalleryKit.card("Live", "Over the last " + WINDOW + " frames: labels without a material are"
                + " kept from their first paint; those with one paint every frame");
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
        onConnected(() -> {
            shown = this;
            UIDocument d = document();
            if (d != null) d.animation().every(this, dt -> {
                intervals[at] = dt * 1000f;
                at = (at + 1) % WINDOW;
                filled = Math.min(WINDOW, filled + 1);
                interval.setText(String.format(Locale.ROOT, "%.2f", median(intervals)));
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

    static void checks() {
        GalleryChecks.add("effects.performance.frame", EffectPage.PERFORMANCE.id(),
                LABELS + " effect labels on screen hold the frame under 33 ms (median of " + WINDOW + " frames)", frame -> {
                    PerformancePage p = shown;
                    if (p == null) return frame < 300 ? null : Result.fail("the page never showed");
                    if (frame < WINDOW + 60) return null;
                    float ms = p.median(p.intervals);
                    String v = String.format(Locale.ROOT, "%.2f ms a frame", ms);
                    return ms < 33.3f ? Result.pass(v) : Result.fail(v);
                });
    }
}
