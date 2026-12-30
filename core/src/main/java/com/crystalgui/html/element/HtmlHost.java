package com.crystalgui.html.element;

import com.crystalgui.html.view.HtmlView;
import com.crystalgui.style.sheet.MediaQuery;
import com.crystalgui.style.sheet.StyleSheet;
import org.jetbrains.annotations.Nullable;

/**
 * What a page asks of whatever shows it: where its files are, and what a click on a link does.
 *
 * <pre>{@code
 * HtmlHost beside = new HtmlHost() {
 *     public String picture(String address) { return address.contains(":") ? address : "mymod:docs/" + address; }
 *     public void open(String address)      { pages.show(address); }
 * };
 * HtmlView view = new HtmlView(beside);
 * }</pre>
 *
 * <p>The default answers show pictures the page names in full, and do nothing on a link.</p>
 */
public interface HtmlHost {

    HtmlHost NONE = new HtmlHost() {
    };

    /** What to load for a picture the page calls {@code address}, as {@code UIImage.src} takes it; null for none, which shows its {@code alt}. */
    @Nullable
    default String picture(String address) {
        return address;
    }

    /** The text of a stylesheet the page links to, or null. */
    @Nullable
    default String stylesheet(String address) {
        return null;
    }

    /**
     * The stylesheet itself, or null for none. For a host that keeps each one it has read, as a page asks again whenever it
     * is shown: {@link HtmlView#sheet} reads one, on any thread.
     */
    @Nullable
    default StyleSheet parsedStylesheet(String address) {
        String css = stylesheet(address);
        return css == null ? null : HtmlView.sheet(css, address);
    }

    /** A click on a link to {@code address}, as it is written. A link inside the page is not asked about. */
    default void open(String address) {
    }

    /**
     * The pointer came onto a link to {@code address}, as it is written, or left it: null. For showing where it goes, as
     * {@link com.crystalgui.html.view.LinkBubble} does.
     */
    default void over(@Nullable String address) {
    }

    /**
     * Whether a page's {@code autoplay} is honoured; true unless the host says not, as a preview of a file does. A video
     * that does not autoplay shows a play button over it.
     */
    default boolean autoplay() {
        return true;
    }

    /** What a {@code <source>}'s {@code media} and {@code srcset} are chosen for. */
    default MediaQuery.Screen screen() {
        return new MediaQuery.Screen(1280f, 720f, 1f, true);
    }
}
