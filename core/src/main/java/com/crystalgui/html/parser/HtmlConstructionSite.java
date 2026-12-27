package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Puts nodes where they belong in the tree, after Blink's {@code html_construction_site.cc} (BSD-2-Clause, © 2010 Google
 * Inc., 2011 Apple Inc.): inside what is open, or in front of the table it was written in where a table can't hold it.
 */
final class HtmlConstructionSite {

    /** Deeper than this, what is written inside goes beside. */
    private static final int DEEPEST = 512;

    final HtmlNode page;
    final HtmlElementStack open = new HtmlElementStack();
    final HtmlFormattingElements formatting = new HtmlFormattingElements();
    @Nullable
    HtmlNode head, form;
    /** Whether what a table can't hold goes in front of it. */
    boolean fostering;
    private HtmlToken token;

    HtmlConstructionSite(HtmlNode page) {
        this.page = page;
    }

    void reading(HtmlToken token) {
        this.token = token;
        open.reading(token);
    }

    HtmlNode current() {
        return open.top();
    }

    // ── Places ──────────────────────────────────────────────────────────────────

    private record Place(HtmlNode parent, @Nullable HtmlNode next) {
    }

    private static boolean tableish(HtmlNode node) {
        return node.is("table") || node.is("tr") || HtmlElementStack.section(node);
    }

    private Place place() {
        if (fostering && tableish(current())) return foster();
        HtmlNode parent = current();
        if (open.depth() > DEEPEST) parent = open.get(DEEPEST - 1);
        return inside(parent, null);
    }

    private static Place inside(HtmlNode parent, @Nullable HtmlNode next) {
        return parent.content() != null ? new Place(parent.content(), null) : new Place(parent, next);
    }

    private Place foster() {
        int template = open.topmost("template"), table = open.topmost("table");
        if (template >= 0 && template > table) return inside(open.get(template), null);
        if (table < 0) return inside(open.root(), null);
        HtmlNode held = open.get(table);
        return held.parent() != null ? new Place(held.parent(), held) : inside(open.get(table - 1), null);
    }

    // ── Insertions ──────────────────────────────────────────────────────────────

    HtmlNode create(HtmlNode.Space space, HtmlToken from) {
        HtmlNode made = HtmlNode.element(space, from.name, from.attributes);
        return from.from < 0 ? made : made.at(from.from, from.to);
    }

    private HtmlNode again(HtmlNode node) {
        HtmlNode made = HtmlNode.element(node.space(), node.name(), new ArrayList<>(node.attributes()));
        return node.from() < 0 ? made : made.at(token.from, token.from);
    }

    HtmlNode insert(HtmlToken token) {
        return insert(HtmlNode.Space.HTML, token);
    }

    /** Leaves it open. */
    HtmlNode insert(HtmlNode.Space space, HtmlToken token) {
        HtmlNode made = insertClosed(space, token);
        open.push(made);
        return made;
    }

    /** One that holds nothing. */
    HtmlNode insertClosed(HtmlNode.Space space, HtmlToken token) {
        HtmlNode made = create(space, token);
        Place place = place();
        place.parent.insert(made, place.next);
        return made;
    }

    void insertFormatting(HtmlToken token) {
        formatting.add(insert(token));
    }

    void text(String text) {
        if (text.isEmpty()) return;
        Place place = place();
        List<HtmlNode> beside = place.parent.children();
        int at = place.next == null ? beside.size() : beside.lastIndexOf(place.next);
        HtmlNode last = at > 0 ? beside.get(at - 1) : null;
        if (last != null && last.kind() == HtmlNode.Kind.TEXT) {
            last.appendText(text);
            last.at(last.from(), token.to);
        } else {
            place.parent.insert(HtmlNode.text(text).at(token.from, token.to), place.next);
        }
    }

    /** A comment, or an instruction. */
    void comment(HtmlToken token, @Nullable HtmlNode in) {
        HtmlNode made = (token.type == HtmlToken.Type.COMMENT ? HtmlNode.comment(token.data)
                : HtmlNode.instruction(token.name, token.data)).at(token.from, token.to);
        Place place = in == null ? place() : new Place(in, null);
        place.parent.insert(made, place.next);
    }

    void merge(HtmlToken token, HtmlNode into) {
        for (HtmlAttribute each : token.attributes) into.offer(each);
    }

    /** Before {@code node}'s table where {@code parent} is a part of one. */
    void insertParsed(HtmlNode parent, HtmlNode node) {
        Place place = tableish(parent) ? foster() : inside(parent, null);
        place.parent.insert(node, place.next);
    }

    // ── Elements that carry on ──────────────────────────────────────────────────

    /** Opens again each formatting element that something else closed. */
    void reconstruct() {
        int first = formatting.size();
        while (first > 0) {
            HtmlNode entry = formatting.get(first - 1);
            if (entry == null || open.contains(entry)) break;
            first--;
        }
        for (; first < formatting.size(); first++) {
            HtmlNode old = formatting.get(first), made = again(old);
            Place place = place();
            place.parent.insert(made, place.next);
            open.push(made);
            formatting.replace(old, made);
        }
    }

    /** One like {@code old}, in its place in both lists. */
    HtmlNode renew(HtmlNode old) {
        HtmlNode made = again(old);
        formatting.replace(old, made);
        open.replace(old, made);
        return made;
    }

    HtmlNode copy(HtmlNode old) {
        return again(old);
    }

    /** Closes what may be left open before {@code tag}'s end; null for before any. */
    void impliedEnds(@Nullable String except) {
        while (true) {
            HtmlNode node = current();
            if (!HtmlElementStack.html(node) || node.name().equals(except)) return;
            switch (node.name()) {
                case "dd", "dt", "li", "optgroup", "option", "p", "rb", "rp", "rt", "rtc" -> open.pop();
                default -> {
                    return;
                }
            }
        }
    }
}
