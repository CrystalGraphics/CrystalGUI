package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlNode;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The elements still open, the innermost last, after Blink's {@code html_element_stack.cc} (BSD-2-Clause, © 2010 Google
 * Inc., 2011 Apple Inc.). Its bottom is {@code html}, or the fragment being filled.
 */
final class HtmlElementStack {

    private final List<HtmlNode> open = new ArrayList<>();
    /** The {@code body}, while it is open. */
    @Nullable
    HtmlNode body;
    /** The tag being read: what closes now ends before it, or after it where it is its end tag. */
    private String closing = "";
    private int before, after;

    void reading(HtmlToken token) {
        closing = token.type == HtmlToken.Type.END ? token.name : "";
        before = token.from;
        after = token.to;
    }

    private void closed(HtmlNode node) {
        if (node.from() >= 0) node.at(node.from(), node.name().equals(closing) ? after : before);
        if (node == body) body = null;
    }

    static boolean root(HtmlNode node) {
        return node.kind() == HtmlNode.Kind.FRAGMENT || node.is("html");
    }

    static boolean html(HtmlNode node) {
        return node.space() == HtmlNode.Space.HTML;
    }

    // ── What a search for an open element stops at ──────────────────────────────

    private static boolean foreignMarker(HtmlNode node) {
        return textIntegration(node) || node.space() == HtmlNode.Space.MATHML && node.name().equals("annotation-xml")
                || svgIntegration(node);
    }

    static boolean scope(HtmlNode node) {
        if (!html(node)) return foreignMarker(node);
        return switch (node.name()) {
            case "caption", "applet", "html", "marquee", "object", "table", "td", "template", "th", "select" -> true;
            default -> node.kind() == HtmlNode.Kind.FRAGMENT;
        };
    }

    private static boolean listScope(HtmlNode node) {
        return scope(node) || node.is("ol") || node.is("ul");
    }

    private static boolean buttonScope(HtmlNode node) {
        return scope(node) || node.is("button");
    }

    static boolean tableScope(HtmlNode node) {
        return root(node) || node.is("table") || node.is("template");
    }

    static boolean bodyScope(HtmlNode node) {
        return root(node) || section(node) || node.is("template");
    }

    static boolean rowScope(HtmlNode node) {
        return root(node) || node.is("tr") || node.is("template");
    }

    static boolean section(HtmlNode node) {
        return node.is("tbody") || node.is("thead") || node.is("tfoot");
    }

    static boolean heading(HtmlNode node) {
        return html(node) && node.name().length() == 2 && node.name().charAt(0) == 'h' && node.name().charAt(1) >= '1'
                && node.name().charAt(1) <= '6';
    }

    /** Where MathML holds HTML's text. */
    static boolean textIntegration(HtmlNode node) {
        if (node.space() != HtmlNode.Space.MATHML) return false;
        return switch (node.name()) {
            case "mi", "mo", "mn", "ms", "mtext" -> true;
            default -> false;
        };
    }

    private static boolean svgIntegration(HtmlNode node) {
        if (node.space() != HtmlNode.Space.SVG) return false;
        return switch (node.name()) {
            case "foreignObject", "desc", "title" -> true;
            default -> false;
        };
    }

    /** Where SVG or MathML holds a page of its own. */
    static boolean htmlIntegration(HtmlNode node) {
        if (node.space() == HtmlNode.Space.MATHML && node.name().equals("annotation-xml")) {
            String encoding = node.attribute("encoding");
            return encoding != null && (encoding.equalsIgnoreCase("text/html") || encoding.equalsIgnoreCase("application/xhtml+xml"));
        }
        return svgIntegration(node);
    }

    /** Whether an end tag that closes by name stops looking here. */
    static boolean special(HtmlNode node) {
        if (!html(node)) return foreignMarker(node);
        return switch (node.name()) {
            case "address", "applet", "area", "article", "aside", "base", "basefont", "bgsound", "blockquote", "body", "br",
                 "button", "caption", "center", "col", "colgroup", "dd", "details", "dir", "div", "dl", "dt", "embed", "fieldset",
                 "figcaption", "figure", "footer", "form", "frame", "frameset", "h1", "h2", "h3", "h4", "h5", "h6", "head",
                 "header", "hgroup", "hr", "html", "iframe", "img", "input", "keygen", "li", "link", "listing", "main",
                 "marquee", "menu", "meta", "nav", "noembed", "noframes", "noscript", "object", "ol", "p", "param", "plaintext",
                 "pre", "script", "search", "section", "select", "source", "style", "summary", "table", "tbody", "td",
                 "template", "textarea", "tfoot", "th", "thead", "title", "tr", "track", "ul", "wbr", "xmp" -> true;
            default -> node.kind() == HtmlNode.Kind.FRAGMENT;
        };
    }

    // ── The stack ───────────────────────────────────────────────────────────────

    boolean isEmpty() {
        return open.isEmpty();
    }

    int depth() {
        return open.size();
    }

    HtmlNode top() {
        return open.get(open.size() - 1);
    }

    /** By place, 0 for the root. */
    HtmlNode get(int place) {
        return open.get(place);
    }

    HtmlNode root() {
        return open.get(0);
    }

    void push(HtmlNode node) {
        if (body == null && node.is("body")) body = node;
        open.add(node);
    }

    HtmlNode pop() {
        HtmlNode gone = open.remove(open.size() - 1);
        closed(gone);
        return gone;
    }

    int indexOf(HtmlNode node) {
        for (int i = open.size() - 1; i >= 0; i--) if (open.get(i) == node) return i;
        return -1;
    }

    boolean contains(HtmlNode node) {
        return indexOf(node) >= 0;
    }

    void remove(HtmlNode node) {
        int at = indexOf(node);
        if (at < 0) return;
        open.remove(at);
        closed(node);
    }

    void replace(HtmlNode old, HtmlNode made) {
        open.set(indexOf(old), made);
    }

    void insertAbove(HtmlNode node, HtmlNode below) {
        open.add(indexOf(below) + 1, node);
    }

    /** The innermost {@code tag} that is open, or -1. */
    int topmost(String tag) {
        for (int i = open.size() - 1; i >= 0; i--) if (open.get(i).is(tag)) return i;
        return -1;
    }

    void popUntil(Predicate<HtmlNode> here) {
        while (open.size() > 1 && !here.test(top())) pop();
    }

    void popUntilPopped(String tag) {
        popUntil(node -> node.is(tag));
        pop();
    }

    void popUntilPopped(HtmlNode node) {
        popUntil(each -> each == node);
        pop();
    }

    void popToForeignMarker() {
        popUntil(node -> html(node) || textIntegration(node) || htmlIntegration(node));
    }

    private boolean in(Predicate<HtmlNode> wanted, Predicate<HtmlNode> marker) {
        for (int i = open.size() - 1; i >= 0; i--) {
            HtmlNode node = open.get(i);
            if (wanted.test(node)) return true;
            if (marker.test(node)) return false;
        }
        return false;
    }

    boolean inScope(String tag) {
        return in(node -> node.is(tag), HtmlElementStack::scope);
    }

    boolean inScope(HtmlNode node) {
        return in(each -> each == node, HtmlElementStack::scope);
    }

    boolean headingInScope() {
        return in(HtmlElementStack::heading, HtmlElementStack::scope);
    }

    boolean inListScope(String tag) {
        return in(node -> node.is(tag), HtmlElementStack::listScope);
    }

    boolean inButtonScope(String tag) {
        return in(node -> node.is(tag), HtmlElementStack::buttonScope);
    }

    boolean inTableScope(String tag) {
        return in(node -> node.is(tag), HtmlElementStack::tableScope);
    }

    boolean sectionInTableScope() {
        return in(HtmlElementStack::section, HtmlElementStack::tableScope);
    }

    /** The outermost special element inside {@code formatting}; null for none. */
    @Nullable
    HtmlNode furthestBlock(HtmlNode formatting) {
        for (int i = indexOf(formatting) + 1; i < open.size(); i++) if (special(open.get(i))) return open.get(i);
        return null;
    }
}
