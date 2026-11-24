package com.crystalgui.gauntlet;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.gauntlet.CgGauntletCapture;
import com.crystalgui.app.gamegallery.GalleryChecks;
import com.crystalgui.app.gamegallery.GalleryPage;
import com.crystalgui.app.gamegallery.GalleryPanel;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;

/**
 * {@code crystalgui:game-gallery}: the Game Gallery opens on the desktop in a world, every check runs (each on its
 * page), and every built page is photographed as {@code crystalgui-game-gallery-<page>.png}. Each check lands in the
 * report as {@code gallery.<id>}.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:game-gallery
 * prism.py smoke <labels> --no-desktop --tests crystalgui:game-gallery
 * }</pre>
 */
public final class GameGalleryTest extends DesktopRun {

    public static final String ID = GameGallery.ID;

    /** Frames after the open before the Gallery launches, and a page shows before its photograph. */
    private static final int OPEN_AFTER = 10, PAGE_SETTLE = 40;

    // Set on the shell's thread when the Gallery opens; read on the render thread
    private volatile GameGallery.Instance gallery;
    // The Gallery's document thread owns these: each frame's step runs there, one at a time
    private GalleryChecks.Runner run;
    private final List<GalleryPage> toShoot = new ArrayList<>();
    private int pageShownAt = -1;

    // Handed between the threads
    private volatile boolean stepping;
    private volatile String shootPage;
    private volatile boolean finished;

    // The render thread's: the photographs
    private CgGauntletCapture.Shot shot;
    private final List<CgGauntletCapture.Shot> shots = new ArrayList<>();
    private final List<String> shotPages = new ArrayList<>();

    public GameGalleryTest() {
        super(true);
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
        GameGallery.Instance open = gallery;
        if (open == null && frame < OPEN_AFTER) return;
        stepping = true;
        if (open == null) {
            CgUiScreen.run(() -> {
                try {
                    open();
                } finally {
                    stepping = false;
                }
            });
            return;
        }
        open.withPanel(panel -> {
            try {
                step(panel, frame);
            } finally {
                stepping = false;
            }
        });
    }

    // On the shell's thread: the Gallery, maximised and alone
    private void open() {
        Desktop desktop = CgUiScreen.desktop();
        GameGallery.Instance opened = desktop == null ? null : GameGallery.openOn(desktop);
        if (opened == null) {
            fail("gallery.open", desktop == null ? "no desktop" : "the Gallery did not launch");
            return;
        }
        // Maximised: a small game window shows a page whole, for its checks and its photograph
        opened.mainWindow().maximise();
        // Alone: a window an earlier test left, pinned above every other, would take the checks' clicks
        WindowFrame own = opened.mainWindow().frame();
        // The checks drive the pointer: the real cursor over a tiled client's window would move it between their events
        CgUiScreen.holdHostPointer(true);
        for (WindowFrame w : new ArrayList<>(desktop.windowManager().windows())) if (w != own) w.minimize();
        gallery = opened;
    }

    // On the Gallery's document thread: run the checks a frame at a time, then show each built page for its photograph
    private void step(GalleryPanel panel, int frame) {
        if (run == null) {
            run = new GalleryChecks.Runner(GalleryChecks.all());
            for (GalleryPage page : GalleryPage.values()) if (page.built()) toShoot.add(page);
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
        GalleryPage page = toShoot.get(0);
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
        if (current != null) {
            for (GalleryPage page : GalleryPage.values()) {
                if (page.id().equals(current.page()) && panel.shown() != page) panel.show(page);
            }
        }
        run.frame();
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
