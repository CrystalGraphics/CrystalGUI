package com.crystalgui.html.element;

import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Makes a page's elements show the next version of it, and keeps every element whose part of the page is the same.
 *
 * <pre>{@code
 * HtmlPatch.apply(factory, body, before, after);     // both <body>, before being what factory made body from
 * }</pre>
 *
 * <p>What is kept keeps its state: a {@code <details>} the reader opened, a scrolled table, a picture playing.</p>
 */
public final class HtmlPatch {

    /** More pairs than this is a page pasted over another, and is made again. */
    private static final long MOST_COMPARED = 250_000;

    private HtmlPatch() {
    }

    /** Whether one can become the other by its children alone. */
    public static boolean alike(HtmlNode a, HtmlNode b) {
        return a.kind() == HtmlNode.Kind.ELEMENT && b.kind() == a.kind() && a.space() == b.space() && a.name().equals(b.name())
                && a.attributes().equals(b.attributes());
    }

    /** {@link #alike}, or but for its {@code id}: a heading's is made of its words, so each letter typed in one changes it. */
    private static boolean nearly(HtmlNode a, HtmlNode b) {
        if (alike(a, b)) return true;
        return a.kind() == HtmlNode.Kind.ELEMENT && b.kind() == a.kind() && a.space() == b.space() && a.name().equals(b.name())
                && a.attribute("id") != null && b.attribute("id") != null && withoutId(a).equals(withoutId(b));
    }

    private static List<HtmlAttribute> withoutId(HtmlNode node) {
        List<HtmlAttribute> rest = new ArrayList<>(node.attributes());
        rest.removeIf(each -> each.qualified().equals("id"));
        return rest;
    }

    /** {@code element} was made of {@code before}, which is {@link #alike} {@code after}. */
    public static void apply(HtmlElementFactory factory, HtmlElement element, HtmlNode before, HtmlNode after) {
        List<HtmlNode> old = before.children(), next = after.children();
        int head = 0, tail = 0, most = Math.min(old.size(), next.size());
        while (head < most && old.get(head).same(next.get(head))) keep(factory, old.get(head), next.get(head++));
        while (tail < most - head && old.get(old.size() - 1 - tail).same(next.get(next.size() - 1 - tail))) {
            tail++;
            keep(factory, old.get(old.size() - tail), next.get(next.size() - tail));
        }
        List<HtmlNode> gone = old.subList(head, old.size() - tail), come = next.subList(head, next.size() - tail);
        int[] partner = match(factory, gone, come);
        int at = after(factory, element, next, head), from = 0;
        for (int i = 0; i < come.size(); i++) {
            HtmlNode node = come.get(i);
            if (partner[i] < 0) {
                UIElement made = factory.create(node);
                if (made != null) element.insertAt(at++, made);
                continue;
            }
            while (from < partner[i]) drop(factory, element, gone.get(from++));
            HtmlNode was = gone.get(from++);
            UIElement kept = factory.made(was);
            if (was.same(node)) {
                keep(factory, was, node);
            } else if (kept instanceof UIText words) {
                factory.moved(was, node);
                words.setText(node.text());
            } else {
                factory.moved(was, node);
                ((HtmlElement) kept).attribute("id", node.attribute("id"));
                apply(factory, (HtmlElement) kept, was, node);
            }
            if (kept != null) at = element.children().indexOf(kept) + 1;
        }
        while (from < gone.size()) drop(factory, element, gone.get(from++));
        boolean text = false;
        for (UIElement each : element.children()) text |= each.isTextNode();
        element.holdsText(text);
    }

    /** For each of {@code come}, the one of {@code gone} it is the next version of, or -1: in order, as many as can be, the same ones first. */
    private static int[] match(HtmlElementFactory factory, List<HtmlNode> gone, List<HtmlNode> come) {
        int[] partner = new int[come.size()];
        Arrays.fill(partner, -1);
        int rows = gone.size(), columns = come.size();
        if (rows == 0 || columns == 0 || (long) rows * columns > MOST_COMPARED) return partner;
        int[][] worth = new int[rows][columns], best = new int[rows + 1][columns + 1];
        for (int r = rows - 1; r >= 0; r--) {
            for (int c = columns - 1; c >= 0; c--) {
                worth[r][c] = worth(factory, gone.get(r), come.get(c));
                best[r][c] = Math.max(best[r + 1][c], best[r][c + 1]);
                if (worth[r][c] > 0) best[r][c] = Math.max(best[r][c], worth[r][c] + best[r + 1][c + 1]);
            }
        }
        for (int r = 0, c = 0; r < rows && c < columns; ) {
            if (worth[r][c] > 0 && best[r][c] == worth[r][c] + best[r + 1][c + 1]) partner[c++] = r++;
            else if (best[r][c] == best[r + 1][c]) r++;
            else c++;
        }
        return partner;
    }

    private static int worth(HtmlElementFactory factory, HtmlNode was, HtmlNode node) {
        if (was.same(node)) return 3;
        if (was.kind() == HtmlNode.Kind.TEXT && node.kind() == HtmlNode.Kind.TEXT) return factory.made(was) instanceof UIText ? 1 : 0;
        return nearly(was, node) && factory.made(was) instanceof HtmlElement element && opens(element, was, node) ? 2 : 0;
    }

    /** Whether its children in the page are the elements of its nodes, one for one, and none of them is held apart. */
    private static boolean opens(HtmlElement element, HtmlNode before, HtmlNode after) {
        if (element.getClass() == HtmlElement.class) return !before.is("br") && !before.is("textarea");
        if (!(element instanceof HtmlDetails)) return false;
        HtmlNode a = summary(before), b = summary(after);
        return a != null && b != null && a.same(b);
    }

    private static HtmlNode summary(HtmlNode details) {
        for (HtmlNode each : details.children()) if (each.is("summary")) return each;
        return null;
    }

    /** Where the next element goes: after that of the last node before {@code index} that has one. */
    private static int after(HtmlElementFactory factory, HtmlElement element, List<HtmlNode> nodes, int index) {
        for (int i = index - 1; i >= 0; i--) {
            UIElement made = factory.made(nodes.get(i));
            if (made != null) return element.children().indexOf(made) + 1;
        }
        return 0;
    }

    private static void drop(HtmlElementFactory factory, HtmlElement element, HtmlNode node) {
        UIElement made = factory.made(node);
        factory.forget(node);
        if (made != null) element.remove(made);
    }

    /** The two are the same page, written elsewhere. */
    private static void keep(HtmlElementFactory factory, HtmlNode before, HtmlNode after) {
        factory.moved(before, after);
        for (int i = 0; i < before.children().size(); i++) keep(factory, before.children().get(i), after.children().get(i));
    }
}
