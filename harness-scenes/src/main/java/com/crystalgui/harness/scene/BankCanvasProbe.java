package com.crystalgui.harness.scene;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.app.bank.BankExample;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.page.ScriptCanvas;
import com.crystalgui.application.page.ScriptedPage;

/**
 * {@code -Dcrystalgui.harness.desktop.bank.canvas=true}: the bank's scripted chart over steady frames and one change of
 * its data. Prints {@code [bank-canvas]} lines: over 120 steady frames, how many paints drew the chart and how many
 * script calls ran (none of either is the claim: its box's segment is replayed); then the same over 120 frames after
 * the history grew by one line (one call, one paint).
 */
final class BankCanvasProbe {

    private final ApplicationRegistry registry;
    private final Application app;
    private int frame;
    private long[] steady, changed;

    BankCanvasProbe(ApplicationRegistry registry, Application app) {
        this.registry = registry;
        this.app = app;
    }

    /** One presented frame; true once it has printed. */
    boolean frame() {
        frame++;
        ApplicationDocument document = registry.documentOf(app);
        AppContext context = registry.contextOf(app);
        if (document == null || context == null) return false;
        switch (frame) {
            case 1 -> document.document().execute(() -> context.nav().push("history"));
            case 120 -> steady = snapshot(document);
            case 240 -> {
                long[] now = snapshot(document);
                print("steady", steady, now);
                changed = now;
                context.state(BankExample.ACCOUNT_KEY).fixture(Map.of("gold", 40, "carried", 60,
                        "history", List.of("+50", "-10", "+25")));
            }
            case 360 -> {
                print("after one change", changed, snapshot(document));
                return true;
            }
            default -> {
            }
        }
        return false;
    }

    private static long[] snapshot(ApplicationDocument document) {
        ScriptCanvas chart = chart(document);
        return new long[] {chart == null ? -1 : chart.paintedCount(), ScriptedPage.invocations(), chart == null ? -1 : chart.shapeCount()};
    }

    @Nullable
    private static ScriptCanvas chart(ApplicationDocument document) {
        return document.document().getElementById("chart") instanceof ScriptCanvas c ? c : null;
    }

    private static void print(String phase, long[] from, long[] to) {
        System.out.println("[bank-canvas] " + phase + " over 120 frames: chart painted " + (to[0] - from[0])
                + ", script calls " + (to[1] - from[1]) + ", shapes " + to[2]);
    }
}
