package com.crystalgui.gauntlet;

import com.crystalgui.desktop.app.DesktopApplicationHost;

import com.crystalgui.desktop.app.AppWindow;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.gauntlet.CgGauntletCapture;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.application.Presentation;
import java.util.function.Function;

import com.crystalgui.app.gallery.Gallery;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryPanel;
import com.crystalgui.app.gallery.GalleryRoute;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;

/**
 * A gallery app's gauntlet test, one per gallery under the app's id ({@code crystalgui:game-gallery},
 * {@code crystalgui:effect-gallery}): the app opens on the desktop in a world, its every check runs (each on its page),
 * and every built page is photographed as {@code <test>-<page>.png}. Each check lands in the report as
 * {@code gallery.<id>}.
 *
 * <pre>{@code
 * CgGauntlet.register(GameGallery.ID, () -> new GalleryTest(GameGallery.KIND, GameGallery.GALLERY, GameGallery::panel));
 * -Dcrystalgraphics.gauntlet=crystalgui:effect-gallery
 * prism.py smoke <labels> --no-desktop --tests crystalgui:game-gallery,crystalgui:effect-gallery
 * }</pre>
 */
public final class GalleryTest extends DesktopRun {

    private final ApplicationKind kind;
    private final Gallery spec;
    private final Function<ApplicationView, GalleryPanel> panelOf;

    /** Frames after the open before the Gallery launches, and a page shows before its photograph. */
    private static final int OPEN_AFTER = 10, PAGE_SETTLE = 40;

    // Set on the shell's thread when the Gallery opens; read on the render thread
    private volatile ApplicationView gallery;
    // The Gallery's document thread owns these: each frame's step runs there, one at a time
    private GalleryChecks.Runner run;
    private final List<GalleryRoute> toShoot = new ArrayList<>();
    private int pageShownAt = -1;

    // Handed between the threads
    private volatile boolean stepping;
    private volatile String shootPage;
    private volatile boolean finished;

    // The render thread's: the photographs
    private CgGauntletCapture.Shot shot;
    private final List<CgGauntletCapture.Shot> shots = new ArrayList<>();
    private final List<String> shotPages = new ArrayList<>();

    /** {@code kind}'s test: its app, its gallery, and the panel of an opened view of it. */
    public GalleryTest(ApplicationKind kind, Gallery spec, Function<ApplicationView, GalleryPanel> panelOf) {
        super(true);
        this.kind = kind;
        this.spec = spec;
        this.panelOf = panelOf;
    }

    @Override
    protected int timeoutSeconds() {
        return 900;
    }

    @Override
    protected void onDesktopEnd() {
        CgUiScreen.holdHostPointer(false);
        super.onDesktopEnd();
    }

    // Render thread: photographs a page the step asked for, and posts the next step once the last one ran
    @Override
    protected void onDesktopFrame(int frame) {
        if (stepping) return;
        String page = shootPage;
        if (page != null) {
            shootPage = null;
            shot = capture(page);
            shots.add(shot);
            shotPages.add(page);
        }
        if (shot != null && !shot.done()) return;
        if (finished) {
            for (int i = 0; i < shots.size(); i++) {
                CgGauntletCapture.Shot s = shots.get(i);
                check("gallery.capture." + shotPages.get(i), s.written(), s.written() ? s.file().toString() : s.failure());
            }
            endTest();
            return;
        }
        ApplicationView open = gallery;
        if (open == null && frame < OPEN_AFTER) return;
        stepping = true;
        if (open == null) {
            open();
            return;
        }
        open.execute(() -> {
            try {
                step(panelOf.apply(open), frame);
            } finally {
                stepping = false;
            }
        });
    }

    // The Gallery opened as a client opens it; then, on the shell's thread, maximised and alone
    private void open() {
        kind.open().as(Presentation.WINDOW).show()
                .then(view -> CgUiScreen.execute(() -> {
                    try {
                        arrange(view);
                    } finally {
                        stepping = false;
                    }
                }))
                .onError(error -> {
                    fail("gallery.open", "the Gallery did not open: " + error);
                    stepping = false;
                });
    }

    private void arrange(ApplicationView opened) {
        Desktop desktop = CgUiScreen.desktop();
        // Maximised: a small game window shows a page whole, for its checks and its photograph
        AppWindow main = DesktopApplicationHost.mainOf(opened.application());
        main.maximise();
        // Alone: a window an earlier test left, pinned above every other, would take the checks' clicks
        WindowFrame own = main.frame();
        // The checks drive the pointer: the real cursor over a tiled client's window would move it between their events
        CgUiScreen.holdHostPointer(true);
        for (WindowFrame w : new ArrayList<>(desktop.windowManager().windows())) if (w != own) w.minimize();
        gallery = opened;
    }

    // On the Gallery's document thread: run the checks a frame at a time, then show each built page for its photograph
    private void step(GalleryPanel panel, int frame) {
        if (run == null) {
            run = new GalleryChecks.Runner(spec.allChecks());
            for (GalleryRoute page : spec.pages()) if (page.built()) toShoot.add(page);
            return;
        }
        if (!run.done()) {
            stepChecks(panel);
            return;
        }
        if (toShoot.isEmpty()) {
            finished = true;
            return;
        }
        GalleryRoute page = toShoot.get(0);
        if (panel.shown() != page) {
            panel.show(page);
            pageShownAt = frame;
            return;
        }
        if (frame < pageShownAt + PAGE_SETTLE) return;
        toShoot.remove(0);
        shootPage = page.id();
    }

    // The run's check, on its page, a frame at a time; each landed result into the report
    private void stepChecks(GalleryPanel panel) {
        GalleryChecks.Check current = run.current();
        panel.stepRun(run);
        if (current != null && run.current() != current) report(current);
    }

    private void report(GalleryChecks.Check check) {
        GalleryChecks.Result r = GalleryChecks.result(check.id());
        String name = "gallery." + check.id();
        if (r == null) {
            check(name, false, "no result");
        } else if (r.status() == GalleryChecks.Status.SKIPPED) {
            skip(name, r.value());
        } else {
            check(name, r.status() == GalleryChecks.Status.PASS, r.value());
        }
    }
}
