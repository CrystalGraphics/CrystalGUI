package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.editor.BinaryFileView;
import com.crystalgui.widget.media.MediaBar;
import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.widget.media.UIVideo;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * A film or a sound, for a hover: a film plays muted and over, a sound waits to be played. The player goes when the
 * card closes.
 */
final class MediaCard extends UIElement {

    static final String CLASS = "media-card";

    private final UIMedia media;
    private final UIText info = new UIText("");
    private final String about;

    /** @param open gives the player its file: {@code src} or {@code source} */
    MediaCard(UIMedia media, Consumer<UIMedia> open, String extension, int bytes) {
        this.media = media;
        addClass(PictureCard.CLASS);
        addClass(CLASS);
        info.addClass(PictureCard.INFO_CLASS);
        about = extension.toUpperCase(Locale.ROOT) + (bytes > 0 ? "   " + BinaryFileView.size(bytes) : "");
        info.setText(about);
        if (media instanceof UIVideo video) {
            video.silenced(true);
            video.autoplay(true).loop(true).controls(false);
        }
        open.accept(media);
        append(media, info);
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, delta -> tell());
        });
    }

    private void tell() {
        CgMediaPlayer player = media.player();
        double length = player == null ? Double.NaN : player.duration();
        if (player == null || !(length > 0)) return;
        String size = player.videoWidth() > 0 ? player.videoWidth() + " × " + player.videoHeight() + "   " : "";
        String now = size + MediaBar.clock((long) (length * 1000), -1) + "   " + about;
        if (!now.equals(info.getText())) info.setText(now);
    }
}
