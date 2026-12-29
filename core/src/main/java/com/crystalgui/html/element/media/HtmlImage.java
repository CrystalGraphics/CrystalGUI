package com.crystalgui.html.element.media;

import java.util.regex.Matcher;
import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgui.html.element.HtmlAttributes;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.widget.display.UIImage;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

/** {@code <img>}: the file its {@code <picture>}, {@code srcset} and {@code src} say, as big as it says or as the file is. */
public final class HtmlImage extends UIImage implements HtmlTag {

    private final HtmlAttributes html;
    private final HtmlHost host;
    /** Puts its words in its place, once. */
    @Nullable
    private Runnable failed;

    public HtmlImage(HtmlNode node, HtmlHost host) {
        super(HtmlAttributes.name(node.name()));
        html = new HtmlAttributes(this, node);
        this.host = host;
        attributesChanged();
    }

    /** Run once if its file turns out to be missing or no picture, on a frame. */
    public void onFailed(Runnable then) {
        failed = then;
    }

    // Asked each frame it is laid out
    @Override
    protected Size naturalSize() {
        if (!hasFailed()) return super.naturalSize();
        Runnable then = failed;
        failed = null;
        if (then != null && document() != null) document().scheduler().nextFrame(this, then);
        return Size.ZERO;
    }

    /** Nothing where it can't be read, as in a browser, and not the UI's mark for a missing file. */
    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        if (!hasFailed()) super.paintContent(ctx, box);
    }

    @Override
    public HtmlAttributes html() {
        return html;
    }

    /** What it shows, or null where it has no file to: its {@code alt} is shown then. */
    @Nullable
    public static String address(HtmlNode node, HtmlHost host) {
        String chosen = switch (node.name()) {
            case "video" -> node.attribute("poster");
            case "object" -> node.attribute("data");
            default -> HtmlSources.choose(node, host.screen());
        };
        return chosen == null ? null : host.picture(chosen);
    }

    /** Whether the {@code <object>} or {@code <embed>} {@code node} is of a picture, by its {@code type} or else its file's name. */
    public static boolean shows(HtmlNode node) {
        String type = node.attribute("type"), file = node.attribute(node.is("object") ? "data" : "src");
        if (file == null || file.isEmpty()) return false;
        if (type != null && !type.trim().isEmpty()) return HtmlSources.shows(type.trim().toLowerCase(Locale.ROOT));
        if (file.regionMatches(true, 0, "data:image/", 0, 11)) return true;
        Matcher extra = QUERY.matcher(file);
        return CgImageTypes.isPicture(extra.find() ? file.substring(0, extra.start()) : file);
    }

    private static final Pattern QUERY = Pattern.compile("[?#]");

    @Override
    public void attributesChanged() {
        String address = address(html.node(), host);
        src().set(address == null ? "" : address);
    }

    @Override
    @Nullable
    public String attributeText(String name) {
        return html.get(name);
    }

    /** One written with no value is there: {@code <details open>}. */
    @Override
    public boolean hasAttribute(String name) {
        return html.has(name);
    }
}
