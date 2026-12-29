package com.crystalgui.ui.dom;

import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.FlowDisplay;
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
import java.util.Set;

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
    @Nullable
    private Part parts;
    private boolean started, stopped;
    /** Whether a text has been met, taken or not: a block's end says nothing before the first. */
    private boolean sawText;
    /** The last character the line has, taken or not, which a space after it collapses into. */
    private char last = '\n';
    /** A space waiting for a character to follow it on its line. */
    private boolean space;
    /** Whether a picture or a control was passed since the last line break, which counts as something on the line. */
    private boolean replaced;

    private TextReader(TextPlace from, TextPlace to) {
        this.from = from;
        this.to = to;
    }

    /** What is between {@code from} and {@code to}; {@code from} must not be after {@code to}. */
    public static String read(TextPlace from, TextPlace to) {
        UIElement common = from.node();
        while (common.composedParent() != null && !holds(common, to.node())) common = common.composedParent();
        // From the block, so what comes before decides whether a space at the start collapses
        while (common.composedParent() != null && inline(common)) common = common.composedParent();
        TextReader reader = new TextReader(from, to);
        reader.walk(common, followed(common));
        return reader.out.toString();
    }

    private static boolean holds(UIElement outer, UIElement inner) {
        for (UIElement at = inner; at != null; at = at.composedParent()) {
            if (at == outer) return true;
        }
        return false;
    }

    /** The part of each text between {@code from} and {@code to}, in order. */
    public static void texts(TextPlace from, TextPlace to, Part each) {
        UIElement common = from.node();
        while (common.composedParent() != null && !holds(common, to.node())) common = common.composedParent();
        TextReader reader = new TextReader(from, to);
        reader.parts = each;
        reader.walk(common, false);
    }

    /** {@code from} to {@code to} of {@code node}'s {@link TextPlace.Text#readText()}. */
    public interface Part {
        void take(UIElement node, int from, int to);

        /** A picture the range runs over. */
        default void picture(UIElement node) {
        }
    }

    /** Whether nothing of {@code node} is ever selected or copied. */
    static boolean absent(UIElement node) {
        if (node.computedStyle().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE || node.generatedFor() != null) return true;
        return atomicTag(node);
    }

    /** Whether {@code node} is a control or a replaced element, whose inside is no text of the page. */
    public static boolean atomicTag(UIElement node) {
        String tag = tag(node);
        return tag != null && ATOMIC.contains(tag);
    }

    /** Controls and replaced elements: nothing inside one is copied, not even what a browser without it would show. */
    private static final Set<String> ATOMIC = Set.of("input", "textarea", "img", "select", "optgroup", "option",
            "iframe", "video", "audio", "canvas", "object", "math");

    static boolean outOfFlow(UIElement node) {
        return kind(node) == Kind.OUT_OF_FLOW;
    }

    /** The next thing rendered after {@code node} beside it, or null. */
    @Nullable
    static UIElement next(UIElement node) {
        UIElement parent = node.composedParent();
        if (parent == null) return null;
        List<UIElement> siblings = parent.composedChildren();
        for (int i = siblings.indexOf(node) + 1; i > 0 && i < siblings.size(); i++) {
            if (rendered(siblings.get(i))) return siblings.get(i);
        }
        return null;
    }

    /** Whether anything of it is seen: the line ends of a file's markup are not. */
    private static boolean rendered(UIElement node) {
        if (node.computedStyle().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) return false;
        return !(node instanceof TextPlace.Text text) || !text.readText().trim().isEmpty();
    }

    /** Whether {@code node} is words of the block around it. */
    static boolean inline(UIElement node) {
        if (node instanceof TextPlace.Text text) return !text.isBlock() && kind(node) != Kind.BLOCK;
        Kind kind = kind(node);
        return kind == Kind.INLINE || kind == Kind.ATOM;
    }

    /** @param followed whether anything rendered comes after {@code node}; only copying asks */
    private void walk(UIElement node, boolean followed) {
        if (stopped) return;
        ComputedStyle style = node.computedStyle();
        if (style.get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) {
            // A place inside it still begins or ends the range
            if (!started && holds(node, from.node())) started = true;
            if (holds(node, to.node())) stopped = true;
            return;
        }
        if (node.generatedFor() != null) return;
        // A picture or a control is no words of the page, and the spaces on its two sides don't collapse into one
        if (atomicTag(node)) {
            if (started) {
                Kind laid = kind(node);
                // One laid as a block ends the line its neighbours are on, with no line break of its own
                if (laid == Kind.INLINE || laid == Kind.ATOM) {
                    atomic();
                } else {
                    boundary();
                    replaced = true;
                    dropLoneBreak();
                }
                if (parts != null && "img".equals(tag(node))) parts.picture(node);
            }
            return;
        }
        if (node instanceof TextPlace.Text text) {
            if (text.isBlock()) {
                block(node, text, followed);
                return;
            }
            // An app's label in a column is a block of its own, as a flex item is
            Kind own = kind(node);
            if (started) enter(own);
            text(node, text.readText());
            if (started && !stopped) exit(own, followed);
            return;
        }
        Kind kind = kind(node);
        if (started && style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE) dropLoneBreak();
        if (started) enter(kind);
        List<UIElement> children = node.composedChildren();
        // Marking needs nothing before the start, so it goes straight there: a long page's earlier paragraphs are not walked
        for (int i = parts == null || started ? 0 : first(node, children); i <= children.size() && !stopped; i++) {
            if (!started && node == from.node() && i >= from.offset()) started = true;
            if (node == to.node() && i >= to.offset()) stopped = true;
            if (stopped || i == children.size()) break;
            walk(children.get(i), followed || parts == null && anyRendered(children, i + 1));
        }
        // A block with a height is something on the page, empty or where the range starts: its line break is copied
        if (parts == null && started && !stopped && (node == from.node() || !anyRendered(children, 0))
                && node.box() != null && node.box().height() > 0) {
            sawText = true;
        }
        // A paragraph with nothing in it puts no second blank line
        if (started && !stopped) exit(kind == Kind.PARAGRAPH && !anyRendered(children, 0) ? Kind.BLOCK : kind, followed);
    }

    private static boolean followedInLine(UIElement node) {
        for (UIElement at = node; at.composedParent() != null; at = at.composedParent()) {
            if (next(at) != null) return true;
            if (!inline(at.composedParent())) return false;
        }
        return false;
    }

    private void text(UIElement node, String text) {
        int start = 0, end = text.length();
        if (!started) {
            if (node != from.node()) {
                if (!text.isEmpty()) last = text.charAt(text.length() - 1);
                return;
            }
            started = true;
            start = Math.min(end, from.offset());
        }
        if (node == to.node()) {
            end = Math.max(start, Math.min(end, to.offset()));
            stopped = true;
        }
        if (parts != null) {
            parts.take(node, start, end);
            return;
        }
        boolean visible = node.computedStyle().get(StylePropertyRegistry.VISIBILITY) == Visibility.VISIBLE;
        // What is not seen puts no line break after its block
        sawText |= visible;
        boolean taken = visible && UserSelects.used(node) != UserSelect.NONE;
        // A <br> with nothing after it ends its block's line and starts no other
        UIElement line = node.composedParent();
        if (line != null && "br".equals(tag(line)) && !followedInLine(line)) return;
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

    /** A drawing's text: its own lines, between those around it. */
    private void block(UIElement node, TextPlace.Text text, boolean followed) {
        int start = 0, end = text.readText().length();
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
        if (parts != null) {
            parts.take(node, start, end);
            return;
        }
        enter(Kind.BLOCK);
        if (UserSelects.used(node) != UserSelect.NONE) out.append(text.textBetween(start, end));
        if (!stopped) exit(Kind.BLOCK, followed);
    }

    private void atomic() {
        if (space) out.append(' ');
        space = false;
        last = '\uFFFC';
        replaced = true;
    }

    /**
     * A range that starts at a line's end starts, to a browser, at what follows: the break is not copied before a block
     * picture or a positioned box.
     */
    private void dropLoneBreak() {
        if (out.length() == 1 && out.charAt(0) == '\n') out.setLength(0);
    }

    private void boundary() {
        space = false;
        last = '\n';
    }

    private void enter(Kind kind) {
        if (parts != null) return;
        if (kind == Kind.INLINE || kind == Kind.OUT_OF_FLOW) return;
        if (kind == Kind.ATOM) {
            // Its words are a line of their own, within the line it sits in
            if (space) out.append(' ');
            boundary();
            return;
        }
        space = false;
        boolean emitted = replaced || out.length() > 0 && out.charAt(out.length() - 1) != '\n'
                // From a cell's end with nothing of it taken, the next cell's tab is copied
                || kind == Kind.CELL && sawText && out.length() == 0;
        replaced = false;
        if (emitted) out.append(kind == Kind.CELL ? '\t' : '\n');
        last = '\n';
    }

    private void exit(Kind kind, boolean followed) {
        if (parts != null) return;
        if (kind == Kind.ATOM) {
            space = false;
            last = '\uFFFC';
            return;
        }
        if (kind != Kind.BLOCK && kind != Kind.PARAGRAPH) {
            if (kind == Kind.CELL) space = false;
            return;
        }
        space = false;
        last = '\n';
        // A picture alone on a block's line ends that line, after a break already there too
        boolean pictured = replaced;
        replaced = false;
        // Nothing follows the last block of a document, so nothing separates it
        // Even with nothing taken yet: a range that starts at a block's end copies its line break
        if (!sawText && !pictured || !followed) return;
        // From a paragraph's end with nothing of it taken, one break alone
        if (out.length() == 0) {
            out.append('\n');
            return;
        }
        if (out.charAt(out.length() - 1) != '\n' || pictured) out.append('\n');
        else if (kind != Kind.PARAGRAPH) return;
        if (kind == Kind.PARAGRAPH) out.append('\n');
    }

    /** Whether anything rendered comes after {@code node}. */
    private static boolean followed(UIElement node) {
        for (UIElement at = node; at.composedParent() != null; at = at.composedParent()) {
            if (next(at) != null) return true;
        }
        return false;
    }

    /** Which of {@code node}'s children leads to the start, or 0. */
    private int first(UIElement node, List<UIElement> children) {
        if (node == from.node()) return Math.min(from.offset(), children.size());
        for (UIElement at = from.node(); at.composedParent() != null; at = at.composedParent()) {
            if (at.composedParent() == node) return Math.max(0, children.indexOf(at));
        }
        return 0;
    }

    private static boolean anyRendered(List<UIElement> nodes, int from) {
        for (int i = from; i < nodes.size(); i++) {
            if (rendered(nodes.get(i))) return true;
        }
        return false;
    }

    private enum Kind { INLINE, ATOM, BLOCK, PARAGRAPH, CELL, OUT_OF_FLOW }

    private static Kind kind(UIElement node) {
        ComputedStyle style = node.computedStyle();
        TableDisplay table = style.get(StylePropertyRegistry.TABLE_DISPLAY);
        if (table == TableDisplay.CELL) return Kind.CELL;
        if (table == TableDisplay.ROW) return Kind.BLOCK;
        TaffyPosition position = style.get(LayoutProperties.POSITION);
        if (position == TaffyPosition.ABSOLUTE || style.get(LayoutProperties.FLOAT) != TaffyFloat.NONE) return Kind.OUT_OF_FLOW;
        String tag = tag(node);
        // Its children are laid where it stands, and a ruby's reading runs on from its words
        if (style.get(LayoutProperties.FLOW_DISPLAY) == FlowDisplay.CONTENTS || "rt".equals(tag)) return Kind.INLINE;
        UIElement parent = node.composedParent();
        while (parent != null && parent.computedStyle().get(LayoutProperties.FLOW_DISPLAY) == FlowDisplay.CONTENTS) {
            parent = parent.composedParent();
        }
        InlineDisplay level = style.get(StylePropertyRegistry.INLINE_DISPLAY);
        // A page's loose words in a flex box are no item with a line of their own
        boolean loose = node.isTextNode() && parent instanceof HtmlTag;
        boolean item = !loose && parent != null && blockifies(parent);
        if (level == InlineDisplay.INLINE_BLOCK && !item) return Kind.ATOM;
        boolean inline = level == InlineDisplay.INLINE || level == InlineDisplay.RUBY || level == InlineDisplay.RUBY_TEXT
                // Words of no display of their own share a line only where their container lays lines
                || !style.isSet(LayoutProperties.DISPLAY) && level == InlineDisplay.NONE && node.isTextNode()
                        && parent != null && (loose || laysLines(parent));
        if (inline && !item) return Kind.INLINE;
        return "p".equals(tag) ? Kind.PARAGRAPH : Kind.BLOCK;
    }

    private static boolean laysLines(UIElement parent) {
        ComputedStyle style = parent.computedStyle();
        InlineDisplay level = style.get(StylePropertyRegistry.INLINE_DISPLAY);
        TableDisplay table = style.get(StylePropertyRegistry.TABLE_DISPLAY);
        return level == InlineDisplay.INLINE || level == InlineDisplay.RUBY || table == TableDisplay.CELL
                || table == TableDisplay.CAPTION
                || (style.isSet(LayoutProperties.DISPLAY) || style.webDefaults())
                        && style.get(LayoutProperties.DISPLAY) == TaffyDisplay.BLOCK;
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
