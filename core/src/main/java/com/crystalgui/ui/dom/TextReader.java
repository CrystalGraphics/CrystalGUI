package com.crystalgui.ui.dom;

import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.property.visual.table.TableDisplay;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyFloat;
import dev.vfyjxf.taffy.style.TaffyPosition;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The text a browser copies from between two places. A newline before and after each block, a blank line after a
 * {@code <p>}, a tab between a row's cells; a float and an absolutely placed box add none; what {@code user-select: none}
 * covers and what is hidden is left out; generated words are never taken.
 *
 * <pre>{@code
 * String page = TextReader.read(TextPlace.of(view, 0), TextPlace.of(view, view.composedChildren().size()));
 * }</pre>
 *
 * <p>It reads styles and the tree, never boxes, so it answers for a page's far blocks too. Styles must be up to date:
 * {@code document.update(w, h)} first where no frame has run. Ported in its rules from Chromium's {@code TextIterator}
 * (BSD-3-Clause).</p>
 */
public final class TextReader {

    private final StringBuilder out = new StringBuilder();
    private final TextPlace from, to;
    private boolean started, stopped;
    /** Whether a text has been met, taken or not: a block's end says nothing before the first. */
    private boolean sawText;
    /** The last character the line has, taken or not, which a space after it collapses into. */
    private char last = '\n';
    /** A space waiting for a character to follow it on its line. */
    private boolean space;

    private TextReader(TextPlace from, TextPlace to) {
        this.from = from;
        this.to = to;
    }

    /** What is between {@code from} and {@code to}; {@code from} must not be after {@code to}. */
    public static String read(TextPlace from, TextPlace to) {
        UIElement common = from.node();
        while (common.composedParent() != null && !holds(common, to.node())) common = common.composedParent();
        TextReader reader = new TextReader(from, to);
        reader.walk(common);
        return reader.out.toString();
    }

    private static boolean holds(UIElement outer, UIElement inner) {
        for (UIElement at = inner; at != null; at = at.composedParent()) {
            if (at == outer) return true;
        }
        return false;
    }

    private void walk(UIElement node) {
        if (stopped) return;
        ComputedStyle style = node.computedStyle();
        if (style.get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) {
            // A place inside it still begins or ends the range
            if (!started && holds(node, from.node())) started = true;
            if (holds(node, to.node())) stopped = true;
            return;
        }
        if (node.generatedFor() != null) return;
        String tag = tag(node);
        // A picture or a control is no words of the page, and the spaces on its two sides don't collapse into one
        if ("input".equals(tag) || "textarea".equals(tag) || "img".equals(tag)) {
            if (started) atomic();
            return;
        }
        if (node instanceof TextPlace.Text text) {
            text(node, text.readText());
            return;
        }
        Kind kind = kind(node);
        if (started) enter(kind);
        List<UIElement> children = node.composedChildren();
        for (int i = 0; i <= children.size() && !stopped; i++) {
            if (!started && node == from.node() && i >= from.offset()) started = true;
            if (node == to.node() && i >= to.offset()) stopped = true;
            if (stopped || i == children.size()) break;
            walk(children.get(i));
        }
        if (started && !stopped) exit(node, kind);
    }

    private void text(UIElement node, String text) {
        int start = 0, end = text.length();
        if (!started) {
            if (node != from.node()) return;
            started = true;
            start = Math.min(end, from.offset());
        }
        if (node == to.node()) {
            end = Math.max(start, Math.min(end, to.offset()));
            stopped = true;
        }
        sawText = true;
        boolean taken = UserSelect.used(node) != UserSelect.NONE
                && node.computedStyle().get(StylePropertyRegistry.VISIBILITY) == Visibility.VISIBLE;
        String mode = node.computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE);
        boolean kept = mode.equals("preserve") || mode.equals("break-spaces");
        for (int i = 0; i < text.length() && i < end; i++) {
            char c = text.charAt(i);
            boolean collapses = !kept && c == ' ';
            if (collapses && (last == ' ' || last == '\n')) continue;
            boolean here = i >= start && taken;
            if (collapses) {
                last = ' ';
                space = here;
                continue;
            }
            // A line that ends here drops the space before it
            if (c == '\n') space = false;
            if (space) out.append(' ');
            space = false;
            last = c;
            if (here) out.append(c);
        }
        // A space the range ends with is taken: the drag went over it
        if (stopped && space) out.append(' ');
    }

    private void atomic() {
        if (space) out.append(' ');
        space = false;
        last = '\uFFFC';
    }

    private void enter(Kind kind) {
        if (kind == Kind.INLINE || kind == Kind.OUT_OF_FLOW) return;
        space = false;
        boolean emitted = out.length() > 0 && out.charAt(out.length() - 1) != '\n';
        if (emitted) out.append(kind == Kind.CELL ? '\t' : '\n');
        last = '\n';
    }

    private void exit(UIElement node, Kind kind) {
        if (kind != Kind.BLOCK && kind != Kind.PARAGRAPH) {
            if (kind == Kind.CELL) space = false;
            return;
        }
        space = false;
        last = '\n';
        // Nothing follows the last block of a document, so nothing separates it
        if (!sawText || out.length() == 0 || !followed(node)) return;
        if (out.charAt(out.length() - 1) != '\n') out.append('\n');
        else if (kind != Kind.PARAGRAPH) return;
        if (kind == Kind.PARAGRAPH) out.append('\n');
    }

    /** Whether anything rendered comes after {@code node}. */
    private static boolean followed(UIElement node) {
        for (UIElement at = node; at.composedParent() != null; at = at.composedParent()) {
            List<UIElement> siblings = at.composedParent().composedChildren();
            for (int i = siblings.indexOf(at) + 1; i > 0 && i < siblings.size(); i++) {
                if (siblings.get(i).computedStyle().get(LayoutProperties.DISPLAY) != TaffyDisplay.NONE) return true;
            }
        }
        return false;
    }

    private enum Kind { INLINE, BLOCK, PARAGRAPH, CELL, OUT_OF_FLOW }

    private static Kind kind(UIElement node) {
        ComputedStyle style = node.computedStyle();
        TableDisplay table = style.get(StylePropertyRegistry.TABLE_DISPLAY);
        if (table == TableDisplay.CELL) return Kind.CELL;
        if (table == TableDisplay.ROW) return Kind.BLOCK;
        TaffyPosition position = style.get(LayoutProperties.POSITION);
        if (position == TaffyPosition.ABSOLUTE || style.get(LayoutProperties.FLOAT) != TaffyFloat.NONE) return Kind.OUT_OF_FLOW;
        String tag = tag(node);
        UIElement parent = node.composedParent();
        InlineDisplay level = style.get(StylePropertyRegistry.INLINE_DISPLAY);
        boolean item = parent != null && blockifies(parent);
        boolean inline = level == InlineDisplay.INLINE || level == InlineDisplay.INLINE_BLOCK || level == InlineDisplay.RUBY
                || !style.isSet(LayoutProperties.DISPLAY) && level == InlineDisplay.NONE && node.isTextNode();
        if (inline && !item) return Kind.INLINE;
        return "p".equals(tag) ? Kind.PARAGRAPH : Kind.BLOCK;
    }

    /** A flex or grid container makes blocks of its items; a table's cell is one to the layout alone. */
    private static boolean blockifies(UIElement parent) {
        ComputedStyle style = parent.computedStyle();
        TaffyDisplay display = style.get(LayoutProperties.DISPLAY);
        return (display == TaffyDisplay.FLEX || display == TaffyDisplay.GRID)
                && style.get(StylePropertyRegistry.TABLE_DISPLAY) == TableDisplay.NONE;
    }

    @Nullable
    private static String tag(UIElement node) {
        return node instanceof HtmlTag html ? html.html().tag() : null;
    }
}
