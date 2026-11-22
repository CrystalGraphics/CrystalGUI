package com.crystalgui.app.gamegallery;

import java.util.Locale;

/**
 * The Gallery's pages, in the order the sidebar lists them, each with the step that builds it. A page whose step has
 * not landed is listed greyed: the Gallery is also the progress view.
 */
public enum GalleryPage {
    CHECKS("Checks", "NR1", true),
    CUSTOM("Custom pictures", "NR1", true),
    ITEMS("Items", "NR2", false),
    TOOLTIPS("Tooltips", "NR3", false),
    CONTAINERS("Containers", "GS3", false),
    FLUIDS("Fluids", "GS4", false),
    ENTITIES("Entities", "NR4", false),
    BLOCKS("Blocks", "NR4", false),
    WORLD("In the world", "NR5", false),
    SCENES("Scenes", "NR6", false),
    PERFORMANCE("Performance", "NR2", false);

    private final String title, step;
    private final boolean built;

    GalleryPage(String title, String step, boolean built) {
        this.title = title;
        this.step = step;
        this.built = built;
    }

    public String title() {
        return title;
    }

    /** The plan step that builds it. */
    public String step() {
        return step;
    }

    /** Whether its step has landed: a page not built is listed greyed and shows nothing. */
    public boolean built() {
        return built;
    }

    /** Its checks' page id, as {@link GalleryChecks} files them. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
