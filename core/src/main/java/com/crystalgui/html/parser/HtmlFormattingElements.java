package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlNode;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * The {@code <b>}s and {@code <a>}s that carry on into the next block when nothing closed them, after Blink's
 * {@code html_formatting_element_list.cc} (BSD-2-Clause, © 2010 Google Inc.). A marker keeps those before it out of a table's
 * cell.
 */
final class HtmlFormattingElements {

    /** As many alike as are kept. */
    private static final int ALIKE = 3;

    /** A marker is null. */
    private final List<HtmlNode> entries = new ArrayList<>();

    int size() {
        return entries.size();
    }

    @Nullable
    HtmlNode get(int at) {
        return entries.get(at);
    }

    int indexOf(HtmlNode node) {
        for (int i = entries.size() - 1; i >= 0; i--) if (entries.get(i) == node) return i;
        return -1;
    }

    boolean contains(HtmlNode node) {
        return indexOf(node) >= 0;
    }

    /** The last {@code tag} since the last marker. */
    @Nullable
    HtmlNode closest(String tag) {
        for (int i = entries.size() - 1; i >= 0 && entries.get(i) != null; i--) if (entries.get(i).is(tag)) return entries.get(i);
        return null;
    }

    void add(HtmlNode node) {
        int alike = 0;
        for (int i = entries.size() - 1; i >= 0 && entries.get(i) != null; i--) {
            HtmlNode each = entries.get(i);
            if (each.name().equals(node.name()) && each.space() == node.space() && each.attributes().size() == node.attributes().size()
                    && new HashSet<>(each.attributes()).equals(new HashSet<>(node.attributes())) && ++alike == ALIKE) {
                entries.remove(i);
                break;
            }
        }
        entries.add(node);
    }

    void insert(int at, HtmlNode node) {
        entries.add(at, node);
    }

    void replace(HtmlNode old, HtmlNode made) {
        entries.set(indexOf(old), made);
    }

    void remove(HtmlNode node) {
        int at = indexOf(node);
        if (at >= 0) entries.remove(at);
    }

    void mark() {
        entries.add(null);
    }

    void clearToMarker() {
        while (!entries.isEmpty() && entries.remove(entries.size() - 1) != null) {
        }
    }
}
