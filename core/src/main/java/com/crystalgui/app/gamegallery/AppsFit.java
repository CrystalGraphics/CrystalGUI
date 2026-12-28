package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.desktop.app.AppDocument;

import com.crystalgui.application.Presentation;

import com.crystalgui.application.ApplicationFrame;

import com.crystalgui.desktop.app.DesktopApplicationHost;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.annotation.Nullable;

import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.screen.UiScale;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * The check that no installed application's window scrolls because a region in it spills ({@code checks.apps-fit}):
 * each is opened at 150 % and 200 %, asked {@link AppWindow#overflowing()}, and closed again where this opened it. A
 * new application is covered by installing it; one that cannot open here (it needs a world, a workspace) is named.
 */
final class AppsFit implements GalleryChecks.Run {

    private static final float[] ZOOMS = {1.5f, 2f};
    /** Frames a window is given at a zoom before it is asked: open, cascade, lay out, settle. */
    private static final int SETTLE_FRAMES = 30;

    static void checks() {
        GalleryChecks.addInGame("checks.apps-fit", GalleryPage.CHECKS.id(),
                "No application scrolls because a region in it spills, in a window at 150 % and 200 % and as a screen",
                new AppsFit());
    }

    private final List<ApplicationKind> kinds = new ArrayList<>();
    private final List<String> spills = new ArrayList<>(), refused = new ArrayList<>();
    private int kind, zoom, waited;
    private float before;
    private boolean opened;
    /** The shell's answer to a launch: the application, or a string saying why there is none. */
    private final AtomicReference<Object> launched = new AtomicReference<>();
    /** The application's thread's answer to {@code overflowing()}: "" for nothing. */
    private final AtomicReference<String> answer = new AtomicReference<>();
    private boolean asked;
    /** Asked in a window at every zoom; now as a screen, at the last. */
    private boolean asScreen;

    @Override
    @Nullable
    public GalleryChecks.Result step(int frame) {
        Desktop desktop = GameGallery.desktop();
        if (desktop == null) return GalleryChecks.Result.skip("no desktop");
        // ITS HOME: a screen this check opens may have the desktop suspended for a frame or two.
        UIDocument shell = desktop.home();
        if (frame == 0) {
            kinds.clear();
            kinds.addAll(desktop.applications().installed());
            spills.clear();
            refused.clear();
            kind = 0;
            begin(shell, desktop);
            return null;
        }
        if (kind >= kinds.size()) return judge();
        ApplicationKind k = kinds.get(kind);
        Object app = launched.get();
        if (app == null) return null;
        if (app instanceof String why) {
            refused.add(k.id() + " (" + why + ")");
            next(shell, desktop, null);
            return null;
        }
        Application running = (Application) app;
        if (++waited < SETTLE_FRAMES) return null;
        if (!asked) {
            asked = true;
            ApplicationFrame shownIn = DesktopApplicationHost.frameOf(running);
            Runnable ask = () -> {
                UIElement spill = shownIn == null ? null : shownIn.overflowing();
                answer.set(spill == null ? "" : spill + " in " + spill.parentElement());
            };
            if (desktop.applications().documentOf(running) instanceof AppDocument own) own.execute(ask);
            else shell.execute(ask);
            return null;
        }
        String said = answer.get();
        if (said == null) return null;
        if (!said.isEmpty()) {
            spills.add(k.id() + (asScreen ? " as a screen" : "") + " at " + Math.round(ZOOMS[zoom] * 100) + " %: " + said);
        }
        if (asScreen) {
            // BACK TO A WINDOW before it closes: a screen over the desktop took the desktop's place.
            shell.execute(() -> desktop.applicationHost().present(running, Presentation.WINDOW));
            next(shell, desktop, running);
            return null;
        }
        if (++zoom >= ZOOMS.length) {
            // EVERY HOST: the same instance moved to a screen, at the last zoom
            zoom = ZOOMS.length - 1;
            asScreen = true;
            waited = 0;
            asked = false;
            answer.set(null);
            shell.execute(() -> desktop.applicationHost().present(running, Presentation.SCREEN));
            return null;
        }
        if (zoom < ZOOMS.length) {
            setZoom(k, ZOOMS[zoom]);
            waited = 0;
            asked = false;
            answer.set(null);
            return null;
        }
        next(shell, desktop, running);
        return null;
    }

    // Opens the current kind at the first zoom, on the shell's thread
    private void begin(UIDocument shell, Desktop desktop) {
        launched.set(null);
        answer.set(null);
        zoom = 0;
        waited = 0;
        asked = false;
        asScreen = false;
        if (kind >= kinds.size()) return;
        ApplicationKind k = kinds.get(kind);
        before = UiScale.zoom(k.id());
        setZoom(k, ZOOMS[0]);
        shell.execute(() -> {
            boolean wasRunning = false;
            for (Application a : desktop.applications().running()) wasRunning |= desktop.applications().kindOf(a) == k;
            opened = !wasRunning;
            Application app;
            try {
                app = desktop.applications().launch(k, (WorkspaceClient) null);
            } catch (RuntimeException e) {
                launched.set(e.getClass().getSimpleName());
                return;
            }
            launched.set(app == null || DesktopApplicationHost.mainOf(app) == null ? "did not open a window here" : app);
        });
    }

    // Closes what this opened, puts the zoom back, and moves to the next kind
    private void next(UIDocument shell, Desktop desktop, @Nullable Application running) {
        ApplicationKind k = kinds.get(kind);
        setZoom(k, before);
        if (running != null && opened) shell.execute(() -> desktop.applicationHost().close(running));
        kind++;
        begin(shell, desktop);
    }

    private static void setZoom(ApplicationKind k, float zoom) {
        UserSettings.update(p -> p.withZoom(k.id(), zoom));
    }

    private GalleryChecks.Result judge() {
        String checked = (kinds.size() - refused.size()) + " of " + kinds.size() + " applications at 150 % and 200 %"
                + (refused.isEmpty() ? "" : "; not openable here: " + String.join(", ", refused));
        if (kinds.size() == refused.size()) return GalleryChecks.Result.skip("no application opened: " + checked);
        return spills.isEmpty() ? GalleryChecks.Result.pass("no window scrolls for a spill, " + checked)
                : GalleryChecks.Result.fail(String.join("; ", spills));
    }
}
