package com.crystalgui.html.element.media;

import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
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
 */
public final class HtmlMedia extends HtmlElement {

    private final HtmlHost host;
    private final UIMedia media;
    /** The play button over a video that waits to be started. */
    private final UIElement start = new UIElement();

    public HtmlMedia(HtmlNode node, HtmlHost host) {
        super(node);
        this.host = host;
        media = node.is("video") ? new UIVideo() : new UIAudio().waveform(false);
        media.addClass("html-player");
        ShadowRoot shadow = attachShadow();
        shadow.append(media);
        if (media instanceof UIVideo) {
            start.addClass("html-player-start");
            start.append(new UIElement().addClass("media-bar-mark"));
            shadow.append(start);
        }
        whileConnected(() -> {
            UIDocument document = document();
            if (document == null) return () -> { };
            StyleEngine styles = document.styles();
            styles.addStylesheet(StyleSheet.DEFAULT, shadow);
            return () -> styles.removeStylesheet(StyleSheet.DEFAULT, shadow);
        });
        attributesChanged();
    }

    @Override
    public void attributesChanged() {
        String address = address(source());
        media.src(address == null ? "" : address);
        media.controls(hasAttribute("controls"));
        media.loop(hasAttribute("loop"));
        tracks();
        String title = attribute("title");
        media.titled(title == null ? "" : title, "");
        boolean autoplays = hasAttribute("autoplay") && host.autoplay();
        media.autoplay(autoplays);
        start.setDisplayed(!autoplays);
        media.silenced(hasAttribute("muted"));
        if (media instanceof UIVideo video) {
            String poster = address(attribute("poster"));
            video.poster(poster == null ? "" : poster);
        }
    }

    private void tracks() {
        for (HtmlNode each : html().node().children()) {
            if (!each.is("track")) continue;
            String kind = each.attribute("kind"), file = address(each.attribute("src"));
            if (file == null || kind != null && !kind.equals("subtitles") && !kind.equals("captions")) continue;
            media.addTrack(file, each.attribute("srclang"), each.attribute("label"), each.attribute("default") != null);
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
