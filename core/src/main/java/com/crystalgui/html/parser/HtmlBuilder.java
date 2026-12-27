package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;

import java.util.List;

/**
 * Makes a page from tags instead of text, for a format that is shown as HTML, with pieces of real HTML wherever it has them.
 * It ends up as the text would have been read, so a tag a piece opens can hold what comes after it.
 *
 * <pre>{@code
 * HtmlBuilder page = new HtmlBuilder();
 * page.html("<div align=center>", 0);
 * page.start("p").text("Five wolves").end("p");
 * page.html("</div>", 60);
 * HtmlNode tree = page.finish();            // html, its body, and the p inside the div
 * }</pre>
 *
 * <p>{@link #at} says where in its own text what comes next was written; each node remembers it.</p>
 */
public final class HtmlBuilder {

    private final HtmlNode page = HtmlNode.of(HtmlNode.Kind.DOCUMENT);
    private final HtmlTreeBuilder tree;
    private int from = -1, to = -1;
    private char last = '\n';

    public HtmlBuilder() {
        tree = new HtmlTreeBuilder(new HtmlTokenizer(""), page, null, false);
        tree.take(HtmlToken.doctype("html"));
    }

    /** Where what is added next was written: from an offset of the source to one past its end. */
    public HtmlBuilder at(int from, int to) {
        this.from = from;
        this.to = to;
        return this;
    }

    public HtmlBuilder start(String tag, HtmlAttribute... attributes) {
        HtmlToken token = HtmlToken.start(tag);
        token.attributes.addAll(List.of(attributes));
        return take(token, '>');
    }

    public HtmlBuilder end(String tag) {
        return take(HtmlToken.end(tag), '>');
    }

    /** Characters, as they are: {@code <} and {@code &} mean nothing. */
    public HtmlBuilder text(String text) {
        if (text.isEmpty()) return this;
        HtmlToken token = new HtmlToken(HtmlToken.Type.TEXT);
        token.data = text;
        return take(token, text.charAt(text.length() - 1));
    }

    /** HTML as it is written, which starts at {@code from} of the source. */
    public HtmlBuilder html(String text, int from) {
        if (text.isEmpty()) return this;
        tree.take(new HtmlTokenizer(text, from));
        last = text.charAt(text.length() - 1);
        return this;
    }

    /** Ends the line, unless one has just ended. */
    public HtmlBuilder line() {
        return last == '\n' ? this : text("\n");
    }

    private HtmlBuilder take(HtmlToken token, char last) {
        token.from = from;
        token.to = to;
        tree.take(token);
        this.last = last;
        return this;
    }

    /** The whole page, and nothing can be added after. */
    public HtmlNode finish() {
        HtmlToken end = new HtmlToken(HtmlToken.Type.EOF);
        end.from = end.to = to;
        tree.finish(end);
        return page;
    }
}
