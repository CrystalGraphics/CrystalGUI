package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlNode;

/**
 * Reads HTML into a tree exactly as a browser does, missing and misplaced tags included.
 *
 * <pre>{@code
 * HtmlNode page = HtmlParser.document("<title>Wolves</title><p>One<p>Two");
 * page.first("body").children().size();                  // 2: the second <p> closed the first
 *
 * // A piece of a page, as it would be read inside a <div>
 * HtmlNode piece = HtmlParser.fragment("<b>bold</b> text");
 * piece.children().size();                               // 2
 *
 * // Rows alone only mean something inside a table
 * HtmlParser.fragment("<tr><td>1", HtmlNode.element("tbody"));
 * }</pre>
 *
 * <ul>
 *   <li>Any text at all is a page: nothing is thrown for a broken one.</li>
 *   <li>No script runs, so what {@code <noscript>} holds is part of the page.</li>
 *   <li>Any thread, and no document needed.</li>
 * </ul>
 */
public final class HtmlParser {

    private HtmlParser() {
    }

    /** A whole page: always an {@code html} with its {@code head} and {@code body}, written or not. */
    public static HtmlNode document(String text) {
        return parse(text, null, false);
    }

    /** What {@code text} makes inside a {@code <div>}. */
    public static HtmlNode fragment(String text) {
        return fragment(text, HtmlNode.element("div"));
    }

    /** What {@code text} makes inside {@code context}, which is not changed. */
    public static HtmlNode fragment(String text, HtmlNode context) {
        return parse(text, context, false);
    }

    static HtmlNode parse(String text, HtmlNode context, boolean scripting) {
        HtmlNode page = HtmlNode.of(context == null ? HtmlNode.Kind.DOCUMENT : HtmlNode.Kind.FRAGMENT);
        HtmlTokenizer tokens = new HtmlTokenizer(text);
        tokens.skipByteOrderMark();
        new HtmlTreeBuilder(tokens, page, context, scripting).build();
        return page;
    }
}
