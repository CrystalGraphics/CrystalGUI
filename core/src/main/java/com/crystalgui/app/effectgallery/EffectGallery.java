package com.crystalgui.app.effectgallery;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgui.app.gallery.Gallery;
import com.crystalgui.app.gallery.GalleryPanel;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.ui.dom.UIElement;

/**
 * <b>The Effect Gallery</b>: everything CSS paints around a shape, shown and checked. Strokes, shadows, glows,
 * gradients and materials on text and on pictures (a file, an icon, an item and an entity Minecraft draws), each sample
 * with its CSS under it; CrystalGraphics' seventeen text styles from their Java and from CSS, the same step by step; and
 * what a page of effects costs. The Game Gallery's sibling, in the same shell, and like it the same in the harness and
 * every client.
 *
 * <pre>{@code
 * EffectGallery.KIND.open().show();                                // or the launcher's "Effect Gallery"
 * EffectGallery.KIND.open().at(EffectPage.PICTURES).show();        // on a page
 * EffectGallery.KIND.open().show().then(view -> EffectGallery.panel(view).runChecks());
 * }</pre>
 *
 * <p>{@code crystalgui:effect-gallery} opens it in a world, runs every check and photographs each page.</p>
 */
public final class EffectGallery {

    public static final String ID = "crystalgui:effect-gallery";

    /** The Effect Gallery to the gallery shell: its brand, its pages and their checks. */
    public static final Gallery GALLERY = Gallery.of("Effect Gallery", "Strokes, glows and shadows in CrystalGUI",
            "minecraft:blaze_powder", List.of(EffectPage.values()), EffectPage.KINDS, EffectPage.CHECKS,
            EffectPages::build, EffectPages::register);

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Effect Gallery")
            .icon(CgItemStack.of("minecraft:blaze_powder", 1))
            .keywords("effects", "stroke", "shadow", "glow", "gradient", "material", "css", "gallery", "checks")
            // It needs no server: it shows what this client draws
            .routes(r -> r.page(EffectPage.class, (app, page) -> panelOf(app).showing(page)))
            .start(EffectPage.KINDS)
            .launch(Instance::new).build();

    // Threads: each Gallery's own document thread; weak, so a quit Gallery is not kept
    private static final Map<AppContext, GalleryPanel> PANELS = Collections.synchronizedMap(new WeakHashMap<>());

    private EffectGallery() {
    }

    private static GalleryPanel panelOf(AppContext app) {
        return PANELS.computeIfAbsent(app, a -> new GalleryPanel(GALLERY));
    }

    /** The panel of {@code view}, an opened Effect Gallery. On its thread. */
    public static GalleryPanel panel(ApplicationView view) {
        return panelOf(view.app());
    }

    /** One running Effect Gallery. */
    public static final class Instance implements Application {

        private final AppContext app;

        Instance(AppContext app) {
            this.app = app;
        }

        @Override
        public UIElement content() {
            return app.nav();
        }
    }
}
