package com.crystalgui.app.effectgallery;

import com.crystalgui.app.gallery.GalleryRoute;
import com.crystalgui.ui.dom.UIElement;

/** Where each page comes from, and its checks: the Effect Gallery's {@code Gallery}. */
final class EffectPages {

    private EffectPages() {
    }

    /** Every page's checks: once, by the shell, before any run. */
    static void register() {
        KindsPage.checks();
        StrokesPage.checks();
        ShadowsPage.checks();
        PaintsPage.checks();
        PicturesPage.checks();
        AnimatedPage.checks();
        StationsPage.checks();
        PerformancePage.checks();
    }

    static UIElement build(GalleryRoute route) {
        return switch ((EffectPage) route) {
            case KINDS -> new KindsPage();
            case STROKES -> new StrokesPage();
            case SHADOWS -> new ShadowsPage();
            case PAINTS -> new PaintsPage();
            case PICTURES -> new PicturesPage();
            case ANIMATED -> new AnimatedPage();
            case CSS -> new CssPage();
            case STATIONS -> new StationsPage();
            case PERFORMANCE -> new PerformancePage();
            case CHECKS -> null;
        };
    }
}
