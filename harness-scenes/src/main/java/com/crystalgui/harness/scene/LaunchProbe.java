package com.crystalgui.harness.scene;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.app.crystaleditor.CrystalEditor;
import com.crystalgui.application.Application;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.LoadingView;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.application.FaultReport;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.dom.UIElement;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * {@code -Dcrystalgui.harness.desktop.launch=true}: Crystal Editor launched as a click on its button does, closed, and
 * launched again, three times. Prints one {@code [launch-probe]} line a launch: when its window showed, when the
 * application took its place, when it first had a picture, when it was all that is left, and the longest frames.
 * {@code .launch.clip=true} captures every frame as {@code launch<n>-<nnn>} instead of timing.
 * {@code .launch.states=true}, with {@code fixedDelta}, photographs what its loading view shows as time passes, as
 * {@code launch-<theme>-<state>}: opened before and for the first time, in a dark and a light theme, and small. Before
 * them, a tooltip in the editor and one on the taskbar: {@code launch-editor-tip}, {@code launch-taskbar-tip}.
 */
final class LaunchProbe {

    static final boolean CLIP = Boolean.getBoolean("crystalgui.harness.desktop.launch.clip");
    static final boolean STATES = Boolean.getBoolean("crystalgui.harness.desktop.launch.states");
    private static final int LAUNCHES = STATES ? 1 : 3, REST = 90, AFTER = STATES ? 360 : 40;

    private final Desktop desktop;
    private final DesktopApplicationHost host;
    private volatile int launch, rest = REST, quiet;
    private int frame;
    private long clicked, last;
    private boolean closing;
    private volatile float over;
    private float shown, onScreen, built, pictured;
    private long before;
    private final List<Float> frames = new ArrayList<>();
    private final StringBuilder slow = new StringBuilder();

    LaunchProbe(Desktop desktop) {
        this.desktop = desktop;
        this.host = desktop.applicationHost();
    }

    /** One host frame, begun at {@code now}, on the document's thread: the capture for it, or null. */
    @Nullable
    String frame(long now, long presented) {
        float ms = last == 0L ? 0f : (now - last) / 1e6f;
        last = now;
        if (rest > 0) {
            if (--rest > 0) return null;
            if (closing) {
                closing = false;
                if (!windows().isEmpty()) System.out.println("[launch-probe] the editor did not close");
            }
            if (launch == LAUNCHES) {
                if (STATES && !stated) rest = 1;
                return STATES && !stated ? state() : null;
            }
            launch++;
            frame = quiet = 0;
            shown = built = pictured = over = -1f;
            frames.clear();
            slow.setLength(0);
            onScreen = -1f;
            before = presented;
            clicked = System.nanoTime();
            host.launchBehindLoading(CrystalEditor.KIND, CgUiScreen.workspace());
            System.out.printf("[launch-probe] %d: the click itself took %.1f ms%n", launch, (System.nanoTime() - clicked) / 1e6f);
            return CLIP ? name() : null;
        }
        float at = (now - clicked) / 1e6f;
        frame++;
        frames.add(ms);
        if (ms > 25f) slow.append(String.format(" %.0f@%.0f", ms, at));
        List<WindowFrame> open = windows();
        WindowFrame app = null;
        boolean starter = false;
        for (WindowFrame each : open) {
            if (each.content().hasState(Desktop.LOADING_STATE)) starter = true;
            else app = each;
        }
        if (shown < 0f && !open.isEmpty()) shown = at;
        // The commit after the one under way as it was clicked is the first that holds the window
        if (onScreen < 0f && presented >= before + 2) onScreen = at;
        if (built < 0f && app != null) built = at;
        if (pictured < 0f && app != null) {
            ClientPortal portal = portal(app.content());
            if (portal != null && portal.picture() != null && portal.picture().hasPicture()) pictured = at;
        }
        if (over < 0f && app != null && !starter && !app.hasState(WindowFrame.HANDOVER_STATE)) over = at;
        if (STATES && over >= 0f && quiet < AFTER - 1) {
            quiet++;
            switch (quiet) {
                // the editor's second tool button
                case 100 -> point(Math.round(app.box().worldX()) + 20, Math.round(app.box().worldY()) + 102);
                case 200 -> point(924, 1046);     // Start
                case 330 -> point(960, 300);
                default -> { }
            }
            return quiet == 180 ? "launch-editor-tip" : quiet == 320 ? "launch-taskbar-tip" : quiet == AFTER - 1 ? "launch-as-it-closed" : null;
        }
        if (over >= 0f && ++quiet >= AFTER || at > 12_000f) {
            float[] sorted = new float[frames.size()];
            for (int i = 0; i < sorted.length; i++) sorted[i] = frames.get(i);
            Arrays.sort(sorted);
            System.out.printf("[launch-probe] %d: window %.0f, on screen %.0f, built %.0f, first picture %.0f, over %.0f ms; %d frames, median %.1f, worst %.1f; over 25 ms:%s%n",
                    launch, shown, onScreen, built, pictured, over, sorted.length, sorted[sorted.length / 2], sorted[sorted.length - 1], slow);
            for (Application each : desktop.applications().running(CrystalEditor.KIND)) {
                DesktopApplicationHost.mainOf(each).frame().requestClose();
            }
            closing = true;
            rest = REST;
        }
        return CLIP ? name() : null;
    }

    private String name() {
        return String.format("launch%d-%03d", launch, frame);
    }

    private void point(int x, int y) {
        desktop.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, -1L));
    }

    private boolean stated;
    private int at, set;
    private WindowFrame opening;

    /** One frame of the states: each set opens the window, waits out ten seconds of it, then fails. */
    @Nullable
    private String state() {
        String name = new String[] {"dark", "light-first", "light-small"}[set];
        int frame = at++;
        if (frame == 0) {
            if (set == 1) desktop.document().setTheme("crystalgui:crystal-light");
            opening = desktop.openLoadingWindow(CrystalEditor.KIND);
            if (set == 2) opening.resizeTo(420f, 260f);
        }
        LoadingView view = desktop.loadingView(CrystalEditor.KIND);
        if (frame == 90) view.says("Opening 12 files", 0.4f);
        if (frame == 640) view.failed(FaultReport.of(FaultReport.Kind.COULDNT_START, "Crystal Editor",
                new IllegalStateException("The project folder has moved")), List.of(new LoadingView.Choice("Try again", () -> { }),
                new LoadingView.Choice("Details", () -> { }), new LoadingView.Choice("Close", () -> { })));
        if (frame == 700) {
            desktop.endLoadingWindow(CrystalEditor.KIND, null);
            at = 0;
            if (++set == 3) stated = true;
        }
        return switch (frame) {
            case 6 -> "launch-" + name + "-first-frames";
            case 60 -> "launch-" + name + "-icon";
            case 160 -> "launch-" + name + "-slow";
            case 630 -> "launch-" + name + "-late";
            case 690 -> "launch-" + name + "-failed";
            default -> null;
        };
    }

    boolean done() {
        if (STATES) return stated;
        return launch == LAUNCHES && rest == 0 && over >= 0f && quiet >= AFTER;
    }

    private List<WindowFrame> windows() {
        List<WindowFrame> mine = new ArrayList<>();
        for (WindowFrame each : desktop.windowManager().registry().windows()) {
            if (each.application() == CrystalEditor.KIND) mine.add(each);
        }
        return mine;
    }

    @Nullable
    private static ClientPortal portal(UIElement in) {
        for (UIElement child : in.children()) {
            if (child instanceof ClientPortal portal) return portal;
            ClientPortal deeper = portal(child);
            if (deeper != null) return deeper;
        }
        return null;
    }
}
