package com.crystalgui.screen;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.media.UIVideo;

/*
 * Full screen asked for on a wall: the player's own screen shows another view of the video, and the wall plays on.
 * Only a video has a second view; anything else fills its panel.
 */
final class WallFullScreen {

    private WallFullScreen() {
    }

    /* The application's thread */
    static boolean take(UIElement wanted) {
        if (!(wanted instanceof UIVideo source)) return false;
        CgUiScreen.execute(() -> show(source));
        return true;
    }

    /* The desktop's */
    private static void show(UIVideo source) {
        boolean opened = !CgUiScreen.isOpen();
        if (opened) CgUiScreen.open();
        UIDocument desktop = CgUiScreen.document();
        UIVideo view = source.mirror();
        desktop.append(view);
        view.fullScreen(true);
        desktop.scheduler().every(view, (delta, self) -> {
            if (view.isFullScreen()) {
                view.keepUpWith(source);
                return;
            }
            self.disconnect();
            view.follow(null, null);
            view.removeSelf();
            if (opened) CgUiScreen.close();
        });
    }
}
