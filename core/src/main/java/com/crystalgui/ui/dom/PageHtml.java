package com.crystalgui.ui.dom;

import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.FontStyle;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A range of a page as HTML, for the clipboard beside the text {@link TextReader#read} gives: headings, lists, tables,
 * code and links where the page was made of them, and bold, italic and line breaks for any UI.
 *
 * <pre>{@code
 * String html = PageHtml.of(TextPlace.of(view, 0), TextPlace.of(view, view.composedChildren().size()));
 * }</pre>
 *
 * <p>Like {@link TextReader} it reads styles and the tree, so styles must be up to date. An address that means nothing
 * outside the page is left out of a link or a picture.</p>
 */
public final class PageHtml implements TextReader.Part {

    /** The elements a copy keeps as themselves. */
    private static final Set<String> KEPT = Set.of("h1", "h2", "h3", "h4", "h5", "h6", "p", "blockquote", "pre",
            "code", "ul", "ol", "li", "table", "tr", "td", "th", "a", "b", "strong", "i", "em", "u", "s", "del");

    private final StringBuilder out = new StringBuilder();
    private final List<UIElement> open = new ArrayList<>();
    private final List<String> openTags = new ArrayList<>();

    private PageHtml() {
    }

    /** What is between {@code from} and {@code to}; {@code from} must not be after {@code to}. */
    public static String of(TextPlace from, TextPlace to) {
        PageHtml html = new PageHtml();
        TextReader.texts(from, to, html);
        html.closeTo(0);
        return html.out.toString();
    }

    @Override
    public void take(UIElement node, int from, int to) {
        if (to <= from || !(node instanceof TextPlace.Text text)) return;
        enter(node);
        if ("br".equals(tag(node))) {
            out.append("<br>");
            return;
        }
        String run = escape(text.readText().substring(from, to));
        // A widget's line breaks are its own; markup's collapse as they did on the page
        if (!openTags.contains("pre") && !(node instanceof HtmlTag) && !inMarkup(node)) run = run.replace("\n", "<br>");
        var style = node.computedStyle();
        boolean bold = style.get(StylePropertyRegistry.FONT_WEIGHT).value() >= 600 && !headed();
        boolean italic = style.get(StylePropertyRegistry.FONT_STYLE) == FontStyle.ITALIC
                && !openTags.contains("i") && !openTags.contains("em");
        if (bold) out.append("<b>");
        if (italic) out.append("<i>");
        out.append(run);
        if (italic) out.append("</i>");
        if (bold) out.append("</b>");
    }

    @Override
    public void picture(UIElement node) {
        if (!(node instanceof HtmlTag html)) return;
        String src = html.html().get("src");
        if (src == null || !absolute(src)) return;
        enter(node);
        String alt = html.html().get("alt");
        out.append("<img src=\"").append(escape(src)).append("\" alt=\"").append(alt == null ? "" : escape(alt)).append("\">");
    }

    private boolean headed() {
        for (String tag : openTags) {
            if (tag.equals("b") || tag.equals("strong") || tag.equals("th") || tag.matches("h[1-6]")) return true;
        }
        return false;
    }

    private static boolean inMarkup(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            if (at instanceof HtmlTag) return true;
        }
        return false;
    }

    /** Closes and opens so that the open elements are those around {@code node}. */
    private void enter(UIElement node) {
        List<UIElement> around = new ArrayList<>();
        List<String> tags = new ArrayList<>();
        boolean blocked = false;
        for (UIElement at = node; at != null; at = at.composedParent()) {
            String tag = tag(at);
            if (tag != null && KEPT.contains(tag)) {
                around.add(0, at);
                tags.add(0, tag);
                blocked |= !TextReader.inline(at);
            } else if (!blocked && !TextReader.inline(at)) {
                // The line this run is on, where no kept element stands for it
                around.add(0, at);
                tags.add(0, "div");
                blocked = true;
            }
        }
        int same = 0;
        while (same < open.size() && same < around.size() && open.get(same) == around.get(same)) same++;
        closeTo(same);
        for (int i = same; i < around.size(); i++) {
            open.add(around.get(i));
            openTags.add(tags.get(i));
            out.append('<').append(tags.get(i));
            if (tags.get(i).equals("a")) {
                String href = ((HtmlTag) around.get(i)).html().get("href");
                if (href != null && absolute(href)) out.append(" href=\"").append(escape(href)).append('"');
            }
            out.append('>');
        }
    }

    private void closeTo(int depth) {
        while (open.size() > depth) {
            open.remove(open.size() - 1);
            out.append("</").append(openTags.remove(openTags.size() - 1)).append('>');
        }
    }

    @Nullable
    private static String tag(UIElement node) {
        return node instanceof HtmlTag html ? html.html().tag() : null;
    }

    private static boolean absolute(String address) {
        return address.startsWith("https://") || address.startsWith("http://") || address.startsWith("mailto:");
    }

    /** As HTML text, or an attribute's value. */
    public static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
