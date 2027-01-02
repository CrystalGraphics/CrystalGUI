package com.crystalgui.app.cinema;

import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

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
            .launch(app -> new Running(new CinemaView(app.storage())))
            .build();

    /*
     * The application holds the playback, not its view: a view moved to a panel or a screen is detached for a moment,
     * and the video has to play through it.
     */
    private static final class Running implements Application {
        private final CinemaView view;
        private boolean quit;

        Running(CinemaView view) {
            this.view = view;
            CinemaPlayback.SHARED.hold();
        }

        @Override
        public UIElement content() {
            return view;
        }

        @Override
        public void dispose() {
            if (quit) return;
            quit = true;
            CinemaPlayback.SHARED.release();
        }
    }

    private CrystalCinema() {
    }
}
