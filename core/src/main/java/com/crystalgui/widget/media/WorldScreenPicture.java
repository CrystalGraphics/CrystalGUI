package com.crystalgui.widget.media;

import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaScreen;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.viewport.CgUiViewport;

import javax.annotation.Nullable;

/**
 * A film as a {@link UIVideo} shows it, for a screen in the world: its subtitles laid out as in a window, with no bar.
 * Drawn at a size of its own, so no window showing the same player changes it.
 *
 * <pre>{@code
 * CgPlatform.provide(CgScreenPictures.SERVICE, WorldScreenPicture::new);
 * }</pre>
 */
public final class WorldScreenPicture implements CgMediaScreen.Picture {

    private static final int WIDTH = 1280, HEIGHT = 720;
    /* Past 720 lines of film, drawn at 1080 with the same layout */
    private static final float SHARP = 1.5f;

    private final CgMediaPlayer player;
    private final UIDocument document = new UIDocument();
    private final UIVideo video = new UIVideo();
    private final CgUiViewport viewport;
    private final CgUiViewport.Content content;
    @Nullable
    private CgCanvasFrame last;
    @Nullable
    private CgTexture picture;
    private long version;

    public WorldScreenPicture(CgMediaPlayer player) {
        this.player = player;
        UiThemeManager themes = UiThemeManager.getInstance();
        themes.installInto(document.styles());
        themes.followUserSettings();
        video.viewOnly().controls(false);
        video.layout(layout -> layout.widthPercent(100).heightPercent(100));
        video.follow(player, null);
        document.append(video);
        viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "world screen");
        viewport.presenter().composites(false);
        content = CgUiViewport.Content.whole(document);
    }

    @Override
    @Nullable
    public CgTexture draw(CgStageFrame stage) {
        // Until the film has a picture, it shows itself
        if (!player.hasVideo()) return null;
        float zoom = player.videoHeight() > HEIGHT ? SHARP : 1f;
        viewport.run(() -> document.styles().setZoom(zoom, zoom));
        viewport.frame(stage, viewport.advance(), Math.round(WIDTH * zoom), Math.round(HEIGHT * zoom), content);
        CgCanvasFrame shown = viewport.presenter().presented();
        CgTexture now = shown == null ? null : shown.picture();
        if (shown != last || now != picture) version++;
        last = shown;
        picture = now;
        return now;
    }

    @Override
    public long version() {
        return version;
    }

    @Override
    public void close() {
        viewport.run(() -> video.follow(null, null));
        viewport.close();
    }
}
