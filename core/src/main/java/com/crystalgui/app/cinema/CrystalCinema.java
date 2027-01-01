package com.crystalgui.app.cinema;

import com.crystalgui.application.ApplicationKind;

/**
 * Crystal Cinema: paste a link and watch it, with everyone at a watch party's screen where one is near, and alone where
 * none is.
 *
 * <pre>{@code
 * CrystalCinema.KIND.open().show();           // or the launcher's "Crystal Cinema"
 * }</pre>
 */
public final class CrystalCinema {

    public static final String ID = "crystalgui:crystal-cinema";

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Crystal Cinema")
            .icon("crystalgui:apps/crystal-cinema")
            .keywords("video", "youtube", "watch", "party", "screen", "cinema", "media")
            // The floor is Chromium's picture-in-picture (284x160) under the 40px title bar
            .window(window -> window.size(1120, 720).minSize(284, 200))
            .content(app -> new CinemaView(app.storage()))
            .build();

    private CrystalCinema() {
    }
}
