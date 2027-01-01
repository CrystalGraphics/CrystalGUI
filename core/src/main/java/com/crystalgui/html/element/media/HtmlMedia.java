package com.crystalgui.html.element.media;

import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.media.CgVideoStills;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.media.UIAudio;
import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.widget.media.UIVideo;

import javax.annotation.Nullable;

/**
 * {@code <video>} and {@code <audio>}: a {@link UIVideo} or {@link UIAudio} filling the tag's own box, told what the
 * tag's {@code src} or {@code <source>}, {@code poster}, {@code controls}, {@code loop}, {@code muted} and
 * {@code autoplay} say.
 *
 * <p>The widget is in a shadow tree of the tag's, as a browser's controls are: the built-in styles dress it, and the
 * page's sheets don't reach it.</p>
 *
 * <p>A video that is not to play by itself is only its {@code poster}, or a frame of it where it has none, and a play
 * button; the player is made at the first press.</p>
 */
public final class HtmlMedia extends HtmlElement {

    private final HtmlHost host;
    private final ShadowRoot shadow;
    /** Null while a video waits to be started. */
    @Nullable
    private UIMedia media;
    /** A waiting video's picture. */
    private final UIImage waiting = new UIImage();
    /** The video a frame was asked of, and where that frame was put; empty until then. */
    private String stillOf = "", still = "";
    /** The play button over a video that waits to be started. */
    private final UIElement start = new UIElement();

    public HtmlMedia(HtmlNode node, HtmlHost host) {
        super(node);
        this.host = host;
        shadow = attachShadow();
        if (node.is("video")) {
            waiting.addClass("html-player-still");
            start.addClass("html-player-start");
            start.append(new UIElement().addClass("media-bar-mark"));
            shadow.append(waiting);
            shadow.append(start);
            onMouseDown.connect(event -> {
                if (event.getButtonId() == 0 && media == null) build().play();
            });
        } else {
            media = new UIAudio().waveform(false);
            media.addClass("html-player");
            shadow.append(media);
        }
        whileConnected(() -> {
            UIDocument document = document();
            if (document == null) return () -> { };
            if (media == null) UIVideo.warmUp(this);
            StyleEngine styles = document.styles();
            styles.addStylesheet(StyleSheet.DEFAULT, shadow);
            return () -> styles.removeStylesheet(StyleSheet.DEFAULT, shadow);
        });
        attributesChanged();
    }

    private UIMedia build() {
        media = new UIVideo();
        media.addClass("html-player");
        waiting.removeSelf();
        shadow.insertAt(0, media);
        configure(media);
        return media;
    }

    @Override
    public void attributesChanged() {
        boolean autoplays = hasAttribute("autoplay") && host.autoplay();
        if (media != null) {
            configure(media);
        } else if (autoplays) {
            build();
        } else {
            showWaiting();
        }
    }

    private void configure(UIMedia player) {
        String address = address(source());
        player.src(address == null ? "" : address);
        player.controls(hasAttribute("controls"));
        player.loop(hasAttribute("loop"));
        tracks(player);
        String title = attribute("title");
        player.titled(title == null ? "" : title, "");
        boolean autoplays = hasAttribute("autoplay") && host.autoplay();
        player.autoplay(autoplays);
        start.setDisplayed(!autoplays);
        player.silenced(hasAttribute("muted"));
        if (player instanceof UIVideo video) video.poster(picture(address));
    }

    /* The poster, or the frame standing for it; empty until there is one */
    private String picture(@Nullable String video) {
        String poster = address(attribute("poster"));
        if (poster != null) return poster;
        return video != null && video.equals(stillOf) ? still : "";
    }

    private void showWaiting() {
        String video = address(source());
        waiting.src().set(picture(video));
        // A server's video is fetched only through the server, and only to be played
        if (video == null || video.equals(stillOf) || address(attribute("poster")) != null || CgWeb.isOfServer(video)) {
            return;
        }
        stillOf = video;
        still = "";
        CgVideoStills.of(video).then(made -> {
            if (!video.equals(stillOf) || made == null) return;
            still = made.toString();
            if (media == null) waiting.src().set(picture(video));
        });
    }

    private void tracks(UIMedia player) {
        for (HtmlNode each : html().node().children()) {
            if (!each.is("track")) continue;
            String kind = each.attribute("kind"), file = address(each.attribute("src"));
            if (file == null || kind != null && !kind.equals("subtitles") && !kind.equals("captions")) continue;
            player.addTrack(file, each.attribute("srclang"), each.attribute("label"), each.attribute("default") != null);
        }
    }

    /** Its {@code src}, or its first {@code <source>}'s: every format is read, so the first will do. */
    @Nullable
    private String source() {
        String own = attribute("src");
        if (own != null) return own;
        for (HtmlNode each : html().node().children()) {
            if (each.is("source") && each.attribute("src") != null) return each.attribute("src");
        }
        return null;
    }

    @Nullable
    private String address(@Nullable String written) {
        return written == null || written.trim().isEmpty() ? null : host.picture(written.trim());
    }
}
