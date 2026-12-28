package com.crystalgui.app.gamegallery;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import com.crystalgui.app.gallery.Gallery;
import com.crystalgui.app.gallery.GalleryPanel;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.ui.dom.UIElement;

import com.crystalgui.desktop.app.AppWindows;


import javax.annotation.Nullable;

import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.fs.client.WorkspaceClient;

/**
 * <b>The Game Gallery</b>: every feature of Minecraft's own objects in CrystalGUI, on real Minecraft objects, each page
 * with the checks that prove it. A page per feature, greyed until its step builds it; the Checks page shows every claim
 * green, red or grey. Runs the same in the harness (on a stand-in host) and in every client.
 *
 * <pre>{@code
 * GameGallery.KIND.open().show();                               // or the launcher's "Game Gallery"
 * GameGallery.KIND.open().at(GalleryPage.CUSTOM).show();        // on a page
 * }</pre>
 *
 * <p>Each page is a route, a {@link GalleryPage}: selecting one in its rail is a step in its history, so Back and
 * Forward move between them. It runs in a document of its own, so its zoom (Ctrl + / - / 0) is its own: reach the
 * panel through the opened {@code ApplicationView}'s {@code execute}, on that document's thread.</p>
 *
 * <p>{@code crystalgui:game-gallery} opens it in a world, visits every built page, runs every check and photographs
 * each page.</p>
 */
public final class GameGallery {

    public static final String ID = "crystalgui:game-gallery";

    /** The Game Gallery to the gallery shell: its brand, its pages and their checks. */
    public static final Gallery GALLERY = Gallery.of("Game Gallery", "Minecraft, drawn in CrystalGUI", "minecraft:emerald",
            List.of(GalleryPage.values()), GalleryPage.ITEMS, GalleryPage.CHECKS, GalleryPages::build,
            GalleryPages::register);
    private static final String WINDOW_KEY = ID;

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Game Gallery")
            .icon("crystalgui:apps/game-gallery").startFolder("Game")
            .keywords("minecraft", "items", "entities", "blocks", "tooltips", "pictures", "gallery", "checks")
            // It needs no server: it shows what this client draws
            .routes(r -> r.page(GalleryPage.class, (app, page) -> panelOf(app).showing(page)))
            .start(GalleryPage.ITEMS)
            .launch(Instance::new).build();

    /** Each running Gallery's one panel: every page route shows it, on that page. */
    // Threads: each Gallery's own document thread; weak, so a quit Gallery is not kept.
    private static final Map<AppContext, GalleryPanel> PANELS = Collections.synchronizedMap(new WeakHashMap<>());

    private static GalleryPanel panelOf(AppContext app) {
        return PANELS.computeIfAbsent(app, a -> new GalleryPanel(GALLERY));
    }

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

    /** The panel of {@code view}, an opened Gallery. On its thread. */
    public static GalleryPanel panel(ApplicationView view) {
        return panelOf(view.app());
    }

    /** One running Gallery. */
    public static final class Instance implements Application {

        private final AppContext app;

        Instance(AppContext app) {
            this.app = app;
            desktop = AppWindows.of(app).desktop();
        }

        @Override
        public UIElement content() {
            return app.nav();
        }
    }
}
