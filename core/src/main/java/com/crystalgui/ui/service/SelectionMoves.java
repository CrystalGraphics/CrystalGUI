package com.crystalgui.ui.service;

import com.crystalgraphics.text.unicode.CgGraphemes;
import com.crystalgui.ui.dom.UserSelects;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.text.PageWords;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.TextLine;
import com.crystalgui.ui.dom.TextBlock;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.dom.TextReader;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a key takes the far end of a selection within {@code within}, as Chrome does it on Windows: a letter, a word,
 * a line, a paragraph or the whole. Each answers null where there is nowhere to go.
 */
final class SelectionMoves {

    /** A stretch of a block's string between line breaks, with nothing collapsible at its end. */
    private record Paragraph(TextBlock block, UIElement element, int from, int to) {
    }

    /** A line and where it is on the surface. */
    private record Line(TextLine line, float left, float top, float height, float zoom) {
    }

    private final UIElement within;
    @Nullable
    private List<Paragraph> paragraphs;
    @Nullable
    private List<Line> laid;

    SelectionMoves(UIElement within) {
        this.within = within;
    }

    @Nullable
    TextPlace character(TextPlace at, boolean forward) {
        int i = paragraphOf(at);
        if (i < 0) return null;
        Paragraph here = paragraphs().get(i);
        String all = here.block.text();
        int offset = here.block.offset(at);
        if (forward) {
            if (offset < here.to) return here.block.end(Math.min(here.to, CgGraphemes.next(all, offset)));
            return i + 1 < paragraphs().size() ? start(i + 1) : null;
        }
        if (offset > here.from) {
            int before = here.from;
            for (int next; (next = CgGraphemes.next(all, before)) < offset; ) before = next;
            return here.block.start(before);
        }
        return i > 0 ? end(i - 1) : null;
    }

    /** To the start of the next word, or of this one and then the one before. */
    @Nullable
    TextPlace word(TextPlace at, boolean forward) {
        int i = paragraphOf(at);
        if (i < 0) return null;
        Paragraph here = paragraphs().get(i);
        String all = here.block.text();
        int offset = here.block.offset(at);
        int found = -1;
        for (int boundary : PageWords.boundaries(all)) {
            if (boundary < here.from || boundary >= here.to || Character.isWhitespace(all.charAt(boundary))) continue;
            if (forward && boundary > offset) return here.block.start(boundary);
            if (!forward && boundary < offset) found = boundary;
        }
        if (forward) {
            // The last word's end is a stop of its own, before the next paragraph
            if (offset < here.to) return end(i);
            return i + 1 < paragraphs().size() ? start(i + 1) : null;
        }
        if (found >= 0) return here.block.start(found);
        return i > 0 ? end(i - 1) : null;
    }

    /** Into the next paragraph or the one before, keeping to the column: line by line until it's another. */
    @Nullable
    TextPlace paragraph(TextPlace at, boolean down, float x) {
        int from = paragraphOf(at);
        if (from < 0) return null;
        TextPlace place = at;
        for (int i = paragraphs().size() + lines().size(); i > 0; i--) {
            TextPlace next = vertical(place, down, x);
            if (next == null || next.equals(place)) break;
            place = next;
            if (paragraphOf(place) != from) break;
        }
        return place;
    }

    @Nullable
    TextPlace edge(boolean forward) {
        if (paragraphs().isEmpty()) return null;
        return forward ? end(paragraphs().size() - 1) : start(0);
    }

    @Nullable
    TextPlace lineEdge(TextPlace at, boolean forward) {
        Line line = lineOf(lines(), at);
        if (line == null) return null;
        if (!forward) return line.line.start();
        TextPlace end = line.line.end();
        // The space a line wraps at stays beyond its end
        if (end.node() instanceof TextPlace.Text text && end.offset() > 0 && end.offset() <= text.readText().length()
                && text.readText().charAt(end.offset() - 1) == ' ') {
            return TextPlace.of(end.node(), end.offset() - 1);
        }
        return end;
    }

    /** Where {@code at}'s caret is across the surface, which a run of moves up and down keeps to. */
    float across(TextPlace at) {
        Line line = lineOf(lines(), at);
        return line == null ? Float.NaN : line.left + (line.line.caretX(at) - line.line.x()) * line.zoom;
    }

    /** The place nearest {@code x} on the line below or above; past the last line, the end of the whole. */
    @Nullable
    TextPlace vertical(TextPlace at, boolean down, float x) {
        List<Line> lines = lines();
        Line here = lineOf(lines, at);
        if (here == null || Float.isNaN(x)) return null;
        float middle = here.top + here.height / 2f;
        float nearest = Float.MAX_VALUE;
        for (Line each : lines) {
            float away = down ? each.top + each.height / 2f - middle : middle - each.top - each.height / 2f;
            if (away > here.height / 2f) nearest = Math.min(nearest, away);
        }
        Line found = null;
        float best = Float.MAX_VALUE;
        for (Line each : lines) {
            float away = down ? each.top + each.height / 2f - middle : middle - each.top - each.height / 2f;
            if (away <= here.height / 2f || away > nearest + here.height / 2f) continue;
            float right = each.left + each.line.hits().width() * each.zoom;
            float across = Math.max(0f, Math.max(each.left - x, x - right));
            if (across < best) {
                best = across;
                found = each;
            }
        }
        if (found == null) return edge(down);
        return found.line.placeAt(found.line.x() + (x - found.left) / found.zoom, found.line.y());
    }

    private TextPlace start(int i) {
        Paragraph each = paragraphs().get(i);
        return each.block.start(each.from);
    }

    private TextPlace end(int i) {
        Paragraph each = paragraphs().get(i);
        return each.block.end(each.to);
    }

    /** Which paragraph {@code at} is in, or the first after it. */
    private int paragraphOf(TextPlace at) {
        List<Paragraph> all = paragraphs();
        UIElement element = TextBlock.blockOf(at.node());
        for (int i = 0; i < all.size(); i++) {
            Paragraph each = all.get(i);
            if (each.element != element || !(at.node() instanceof TextPlace.Text)) continue;
            int offset = each.block.offset(at);
            if (offset >= each.from && offset <= each.block.text().length()) {
                if (offset <= each.to) return i;
                int next = each.block.text().indexOf('\n', each.to);
                // Among the spaces at its end
                if (next < 0 || offset <= next) return i;
            }
        }
        for (int i = 0; i < all.size(); i++) {
            if (at.compareTo(end(i)) <= 0) return i;
        }
        return all.size() - 1;
    }

    private List<Paragraph> paragraphs() {
        if (paragraphs != null) return paragraphs;
        List<Paragraph> out = paragraphs = new ArrayList<>();
        Map<UIElement, TextBlock> blocks = new HashMap<>();
        TextReader.texts(TextPlace.of(within, 0), TextPlace.of(within, within.composedChildren().size()),
                (node, from, to) -> {
                    if (from >= to || UserSelects.used(node) == UserSelect.NONE) return;
                    UIElement element = TextBlock.blockOf(node);
                    TextBlock block = blocks.computeIfAbsent(element, key -> TextBlock.of(TextPlace.of(node, from)));
                    String all = block.text();
                    int at = block.offset(TextPlace.of(node, from)), end = block.offset(TextPlace.of(node, to));
                    while (at < end) {
                        int start = all.lastIndexOf('\n', at - 1) + 1;
                        int stop = all.indexOf('\n', at);
                        if (stop < 0) stop = all.length();
                        int trimmed = stop;
                        while (trimmed > start && all.charAt(trimmed - 1) == ' ') trimmed--;
                        Paragraph last = out.isEmpty() ? null : out.get(out.size() - 1);
                        if (trimmed > start && (last == null || last.element != element || last.from != start)) {
                            out.add(new Paragraph(block, element, start, trimmed));
                        }
                        at = stop + 1;
                    }
                });
        return out;
    }

    private List<Line> lines() {
        if (laid != null) return laid;
        List<Line> out = laid = new ArrayList<>();
        Box box = within.box();
        if (box != null) gather(box, out);
        return out;
    }

    private static void gather(Box box, List<Line> out) {
        UIElement node = box.node();
        if (node.generatedFor() == null && UserSelects.used(node) != UserSelect.NONE) {
            float scrolledX = TextLine.scrolls(box) ? box.scrollLeft() : 0f;
            float scrolledY = TextLine.scrolls(box) ? box.scrollTop() : 0f;
            TextLine.of(box, hit -> {
                if (!(hit instanceof TextLine line) || line.hits().start() >= line.hits().end()) return;
                Vector2f at = Transform2D.apply(box.localToWorld(), line.x() - scrolledX, line.y() - scrolledY);
                out.add(new Line(line, at.x, at.y, line.height() * box.zoom(), box.zoom()));
            });
        }
        for (Box child : box.children()) gather(child, out);
    }

    @Nullable
    private static Line lineOf(List<Line> lines, TextPlace at) {
        Line ending = null;
        for (Line each : lines) {
            if (Float.isNaN(each.line.caretX(at))) continue;
            // A place where a line wraps belongs to the line it begins
            if (!at.equals(each.line.end())) return each;
            ending = each;
        }
        return ending;
    }
}
