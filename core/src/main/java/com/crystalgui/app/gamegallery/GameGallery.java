package com.crystalgui.app.gamegallery;

import com.crystalgui.desktop.app.AppWindows;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.AppContext;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.app.WindowSpec;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;

/**
 * <b>The Game Gallery</b>: every feature of Minecraft's own objects in CrystalGUI, on real Minecraft objects, each page
 * with the checks that prove it. A page per feature, greyed until its step builds it; the Checks page shows every claim
 * green, red or grey. Runs the same in the harness (on a stand-in host) and in every client.
 *
 * <pre>{@code
 * GameGallery.openOn(desktop);                       // or the launcher's "Game Gallery"
 * GameGallery.openOn(desktop).withPanel(panel -> panel.show(GalleryPage.CUSTOM));
 * }</pre>
 *
 * <p>It runs in a document of its own, so its zoom (Ctrl + / - / 0) is its own: reach the panel through
 * {@link Instance#withPanel}, which runs on that document's thread.</p>
 *
 * <p>{@code crystalgui:game-gallery} opens it in a world, visits every built page, runs every check and photographs
 * each page.</p>
 */
public final class GameGallery {

    public static final String ID = "crystalgui:game-gallery";
    private static final String WINDOW_KEY = ID;

    public static final ApplicationKind KIND = ApplicationKind.of(ID, "Game Gallery")
            .keywords("minecraft", "items", "entities", "blocks", "tooltips", "pictures", "gallery", "checks")
            .singleInstance()
            // It needs no server: it shows what this client draws
            .standalone()
            .separateDocument()
            .launch(Instance::new);

    private GameGallery() {
    }

    /** The desktop the running Gallery is on: what its checks open other applications on. */
    @Nullable
    private static volatile Desktop desktop;

    @Nullable
    static Desktop desktop() {
        return desktop;
    }

    /** Opens the Gallery on {@code desktop}, or brings the one there forward; null where it could not launch. */
    @Nullable
    public static Instance openOn(Desktop desktop) {
        if (desktop.applications().byId(KIND.id()) == null) desktop.applications().install(KIND);
        Application running = desktop.applications().launch(KIND, (WorkspaceClient) null);
        return running instanceof Instance gallery ? gallery : null;
    }

    /** One running Gallery. */
    public static final class Instance implements Application {

        private final GalleryPanel panel;
        private final AppWindow window;
        @Nullable
        private final AppDocument document;

        Instance(AppContext app) {
            AppWindows windows = AppWindows.of(app);
            document = windows.application();
            desktop = windows.desktop();
            panel = new GalleryPanel();
            window = windows.open(WindowSpec.titled("Game Gallery").key(WINDOW_KEY).content(panel));
        }

        /** Runs {@code work} with the panel on the Gallery's document thread: at once when already there. */
        public void withPanel(Consumer<GalleryPanel> work) {
            if (document == null) work.accept(panel);
            else document.execute(() -> work.accept(panel));
        }

        @Override
        public ApplicationKind kind() {
            return KIND;
        }

        @Override
        public AppWindow mainWindow() {
            return window;
        }

        @Override
        public boolean open(Resource resource) {
            return false;
        }

        @Override
        public void activate() {
            window.activate();
        }

        @Override
        public void dispose() {
            window.destroy();
        }
    }
}
