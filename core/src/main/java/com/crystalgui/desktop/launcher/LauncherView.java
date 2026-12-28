package com.crystalgui.desktop.launcher;

import java.util.Locale;

/** How the launcher's <em>All apps</em> is shown: in folders, or from A to Z as icons or as a list. */
public enum LauncherView {

    CATEGORY("Category"),
    GRID("Grid"),
    LIST("List");

    private final String label;

    LauncherView(String label) {
        this.label = label;
    }

    /** What its choice says. */
    public String label() {
        return label;
    }

    /** What is saved. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@link #CATEGORY} for one there isn't. */
    public static LauncherView of(String id) {
        for (LauncherView view : values()) if (view.id().equals(id)) return view;
        return CATEGORY;
    }
}
