package com.crystalgui.harness.scene;

import java.util.Locale;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgui.app.gallery.Gallery;
import com.crystalgui.app.gallery.GalleryPanel;
import com.crystalgui.app.gallery.GalleryRoute;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.screen.CgUiScreen;

/**
 * A gallery app (the Game Gallery, the Effect Gallery) over an empty world, on the stand-in pictures host: everything
 * above the draw point as in game, each Minecraft object a coloured square. Opens on a page and runs the gallery's
 * every check, which log as {@code gallery.<id>}.
 *
 * <pre>
 * --mode=game-gallery -Dcrystalgui.gallery.page=checks   // the page shown, by its name; the gallery's first by default
 * --mode=effect-gallery -Dcrystalgui.gallery.page=pictures
 * -Dcrystalgui.gallery.run=false                         // open it without running the checks
 * -Dcrystalgui.gallery.maximised=true                    // its window maximised: every page whole in a capture
 * -Dcrystalgui.gallery.exit=true                         // the harness exits once every check has answered
 * </pre>
 */
public final class GalleryScene implements InteractiveSceneLifecycle {

    private final ApplicationKind kind;
    private final Gallery gallery;
    private final Function<ApplicationView, GalleryPanel> panelOf;
    private final boolean exit = Boolean.getBoolean("crystalgui.gallery.exit");
    @Nullable
    private volatile GalleryPanel panel;

    public GalleryScene(ApplicationKind kind, Gallery gallery, Function<ApplicationView, GalleryPanel> panelOf) {
        this.kind = kind;
        this.gallery = gallery;
        this.panelOf = panelOf;
    }

    @Override
    public void init(HarnessContext ctx) {
        ctx.getCamera3D().moveCamera(0f, 4f, 14f);
        ctx.getCamera3D().setPitch(-8f);
        GalleryRoute page = page(System.getProperty("crystalgui.gallery.page"));
        boolean run = !"false".equals(System.getProperty("crystalgui.gallery.run"));
        boolean maximised = Boolean.getBoolean("crystalgui.gallery.maximised");
        ctx.getUi().openAtStart(() -> {
            Desktop desktop = CgUiScreen.desktop();
            if (desktop == null) return;
            if (desktop.applications().byId(kind.id()) == null) desktop.applications().install(kind);
            // Answered on the gallery's own thread, on its page
            kind.open().as(Presentation.WINDOW).at(page).show().then(view -> {
                GalleryPanel shown = panelOf.apply(view);
                panel = shown;
                if (run) shown.runChecks();
                if (maximised) CgUiScreen.execute(() -> DesktopApplicationHost.mainOf(view.application()).maximise());
            });
        });
    }

    // A page by its enum name, as the property writes it
    private GalleryRoute page(String name) {
        if (name == null) return gallery.first();
        for (GalleryRoute p : gallery.pages()) {
            if (p instanceof Enum<?> e && e.name().equalsIgnoreCase(name.replace('-', '_').toUpperCase(Locale.ROOT))) return p;
        }
        throw new IllegalArgumentException(gallery.title() + " has no page " + name);
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        HarnessWorld.fire(ctx, ctx.getCamera3D().getViewMatrix(), ctx.getProjection());
    }

    @Override public void dispose() { }
    @Override public boolean isRunning() {
        GalleryPanel p = panel;
        return !(exit && p != null && p.checksFinished());
    }
    @Override public boolean uses3DCamera() { return true; }
    @Override public boolean shouldShutdownOnComplete() { return exit; }
}
