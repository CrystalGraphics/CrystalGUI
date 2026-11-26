package com.crystalgui.app.gamegallery;

import javax.annotation.Nullable;

import com.crystalgui.ui.dom.UIElement;

/** Where each built page comes from, and its checks registered once. */
final class GalleryPages {

    private static boolean registered;

    private GalleryPages() {
    }

    /** Every built page's checks, once: before any run, so the Checks page lists them all. */
    static synchronized void register() {
        if (registered) return;
        registered = true;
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
    static UIElement build(GalleryPage page) {
        return switch (page) {
            case CHECKS -> new ChecksPage();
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
