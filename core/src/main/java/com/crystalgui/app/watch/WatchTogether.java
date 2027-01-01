package com.crystalgui.app.watch;

import com.crystalgui.application.ApplicationKind;

/**
 * Watch Together: paste a link and watch it, with everyone at a watch party's screen where one is near, and alone where
 * none is.
 *
 * <pre>{@code
 * WatchTogether.KIND.open().show();           // or the launcher's "Watch Together"
 * }</pre>
 */
public final class WatchTogether {

    public static final String ID = "crystalgui:watch-together";

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Watch Together")
            .icon("crystalgui:apps/watch-together")
            .keywords("video", "youtube", "watch", "party", "screen", "cinema", "media")
            // The floor is Chromium's picture-in-picture (284x160) under the 40px title bar
            .window(window -> window.size(1120, 720).minSize(284, 200))
            .content(app -> new WatchView(app.storage()))
            .build();

    private WatchTogether() {
    }
}
