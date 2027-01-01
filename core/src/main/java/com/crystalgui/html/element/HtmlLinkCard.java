package com.crystalgui.html.element;

import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.link.LinkPreview;
import com.crystalgui.widget.link.UILinkCard;

import javax.annotation.Nullable;

/**
 * {@code <linkcard href title author thumbnail>}, and an {@code <iframe>} that points at a web page: a
 * {@link UILinkCard}, as a page here has no browser to run the frame in. An embed's address is turned back into its
 * page's, so a pasted YouTube embed shows that video.
 *
 * <p>The card is in a shadow tree of the tag's: the built-in styles dress it, and the page's sheets don't reach it.
 * The addresses it loads are what {@link HtmlHost#picture} answers, as a picture's are.</p>
 */
public final class HtmlLinkCard extends HtmlElement {

    private final HtmlHost host;
    private final UILinkCard card = new UILinkCard();

    HtmlLinkCard(HtmlNode node, HtmlHost host) {
        super(node);
        this.host = host;
        ShadowRoot shadow = attachShadow();
        shadow.append(card);
        card.onLinkHovered.connect(host::over);
        whileConnected(() -> {
            UIDocument document = document();
            if (document == null) return () -> { };
            StyleEngine styles = document.styles();
            styles.addStylesheet(StyleSheet.DEFAULT, shadow);
            return () -> styles.removeStylesheet(StyleSheet.DEFAULT, shadow);
        });
        addClass("-html-link-card");
        attributesChanged();
    }

    /** The web page an {@code <iframe>}'s {@code src} points at, or null where it points at none. */
    @Nullable
    static String framed(HtmlNode node) {
        String src = node.attribute("src");
        if (src == null) return null;
        String address = src.trim().startsWith("//") ? "https:" + src.trim() : src.trim();
        return WebLink.of(address) == null ? null : LinkPreview.pageOf(address);
    }

    @Override
    public void attributesChanged() {
        boolean frame = html().node().is("iframe");
        String href = frame ? framed(html().node()) : attribute("href");
        card.href(href == null ? "" : loaded(href));
        if (frame) return;
        card.title(written("title"));
        card.author(written("author"));
        String picture = written("thumbnail");
        card.thumbnail(picture.isEmpty() ? "" : loaded(picture));
    }

    private String written(String name) {
        String value = attribute(name);
        return value == null ? "" : value;
    }

    private String loaded(String address) {
        String found = host.picture(address.trim());
        return found == null ? "" : found;
    }
}
