package com.crystalgui.app.gamegallery;

import javax.annotation.Nullable;

import com.crystalgui.app.gallery.GalleryRoute;
import com.crystalgui.ui.dom.UIElement;

/** Where each built page comes from, and its checks: the Game Gallery's {@code Gallery}. */
final class GalleryPages {

    private GalleryPages() {
    }

    /** Every built page's checks: once, by the shell, before any run, so the Checks page lists them all. */
    static void register() {
        CustomPicturesPage.checks();
        ItemsPage.checks();
        PerformancePage.checks();
        TooltipsPage.checks();
        ContainersPage.checks();
        EntitiesPage.checks();
        BlocksPage.checks();
        ScenesPage.checks();
        AppsFit.checks();
    }

    @Nullable
    static UIElement build(GalleryRoute route) {
        return switch ((GalleryPage) route) {
            case CUSTOM -> new CustomPicturesPage();
            case ITEMS -> new ItemsPage();
            case PERFORMANCE -> new PerformancePage();
            case TOOLTIPS -> new TooltipsPage();
            case CONTAINERS -> new ContainersPage();
            case ENTITIES -> new EntitiesPage();
            case BLOCKS -> new BlocksPage();
            case SCENES -> new ScenesPage();
            default -> null;
        };
    }
}
