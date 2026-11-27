package com.crystalgui.harness.scene;

import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.app.DesktopApplicationHost;

import java.util.Locale;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgui.app.gamegallery.GalleryPage;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.screen.CgUiScreen;

/**
 * The Game Gallery over an empty world, on the stand-in pictures host: everything above the draw point as in game, each
 * object a coloured square. Opens on a page and runs every check, which log as {@code gallery.<id>}.
 *
 * <pre>
 * --mode=game-gallery -Dcrystalgui.gallery.page=checks   // the page shown; custom by default
 * -Dcrystalgui.gallery.run=false                         // open it without running the checks
 * -Dcrystalgui.gallery.maximised=true                    // its window maximised: every page whole in a capture
 * </pre>
 */
public final class GameGalleryScene implements InteractiveSceneLifecycle {

    @Override
    public void init(HarnessContext ctx) {
        ctx.getCamera3D().moveCamera(0f, 4f, 14f);
        ctx.getCamera3D().setPitch(-8f);
        GalleryPage page = GalleryPage.valueOf(System.getProperty("crystalgui.gallery.page", "custom").toUpperCase(Locale.ROOT));
        boolean run = !"false".equals(System.getProperty("crystalgui.gallery.run"));
        boolean maximised = Boolean.getBoolean("crystalgui.gallery.maximised");
        ctx.getUi().openAtStart(() -> {
            Desktop desktop = CgUiScreen.desktop();
            if (desktop == null) return;
            if (desktop.applications().byId(GameGallery.KIND.id()) == null) desktop.applications().install(GameGallery.KIND);
            // Answered on the Gallery's own thread, on its page
            GameGallery.KIND.open().as(Presentation.WINDOW).at(page).show().then(view -> {
                if (run) GameGallery.panel(view).runChecks();
                if (maximised) CgUiScreen.execute(() -> DesktopApplicationHost.mainOf(view.application()).maximise());
            });
        });
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        HarnessWorld.fire(ctx, ctx.getCamera3D().getViewMatrix(), ctx.getProjection());
    }

    @Override public void dispose() { }
    @Override public boolean isRunning() { return true; }
    @Override public boolean uses3DCamera() { return true; }
    @Override public boolean shouldShutdownOnComplete() { return false; }
}
