package com.crystalgui.ui.box;

import com.crystalgraphics.text.layout.CgTextHits;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.dom.UIElement;

import java.util.List;
import java.util.function.Consumer;

/**
 * One line of text as it is laid out: where it is in its box, and which letters of which elements are where on it. What
 * a press, a drag and the selection's colour read, for a label and for a paragraph of many alike.
 *
 * <pre>{@code
 * TextLine.of(box, line -> {                                   // box's own lines, not its children's
 *     if (line.distance(x, y) < best) { nearest = line; ... }  // x, y in the box's space
 * });
 * TextPlace caret = nearest.placeAt(x, y);
 * nearest.spans(label, from, to, (x0, x1) -> canvas.fill(x0, nearest.y(), x1 - x0, nearest.height(), colour));
 * }</pre>
 *
 * <ul>
 *   <li>Coordinates are the box's CSS pixels, of what it scrolls: add its scroll to a point of its own space first.</li>
 * </ul>
 */
public record TextLine(Box box, float x, float y, float height, CgTextHits hits, List<Piece> pieces)
        implements TextHit {

    /** An element's words in the line's string: where the first of its {@link TextPlace.Text#readText()} falls. */
    public record Piece(UIElement node, int at, int length) {
    }

    /** What lays its own lines out, being no part of a paragraph of its container's. */
    public interface Lines {
        void textLines(Box box, Consumer<TextHit> out);
    }

    /** The lines of {@code box}'s own text, not its children's. */
    public static void of(Box box, Consumer<TextHit> out) {
        if (box.inlineRuns != null) box.inline.lines(box, out);
        if (box.node() instanceof Lines lines) lines.textLines(box, out);
    }

    /** Whether lines of {@code box} move with its scroll: a paragraph's in its container do. */
    public static boolean scrolls(Box box) {
        return box.inlineRuns != null;
    }

    @Override
    public float distance(float px, float py) {
        float down = Math.max(0f, Math.max(y - py, py - (y + height)));
        float across = Math.max(0f, Math.max(x - px, px - (x + hits.width())));
        return down * 10000f + across;
    }

    @Override
    public TextPlace placeAt(float px, float py) {
        return place(hits.caretAt(px - x));
    }

    private TextPlace place(int offset) {
        Piece last = null;
        for (Piece piece : pieces) {
            // A gap before a piece, such as generated words, belongs to its start
            if (offset <= piece.at + piece.length) {
                return TextPlace.of(piece.node, Math.max(0, Math.min(piece.length, offset - piece.at)));
            }
            last = piece;
        }
        return last == null ? null : TextPlace.of(last.node, last.length);
    }

    /** The place before its first letter. */
    public TextPlace start() {
        return place(hits.start());
    }

    /** The place after its last. */
    public TextPlace end() {
        return place(hits.end());
    }

    /** Where {@code at}'s caret is across the box, or NaN where it isn't on this line. */
    public float caretX(TextPlace at) {
        for (Piece piece : pieces) {
            if (piece.node != at.node()) continue;
            int offset = piece.at + at.offset();
            if (offset < hits.start() || offset > hits.end()) continue;
            float[] edges = hits.edges(offset);
            if (edges != null) return x + edges[0];
            edges = hits.edges(offset - 1);
            return x + (edges != null ? edges[1] : 0f);
        }
        return Float.NaN;
    }

    /** Where the letters {@code from} to {@code to} of {@code node}'s text are on this line. */
    public void spans(UIElement node, int from, int to, CgTextHits.Spans out) {
        for (Piece piece : pieces) {
            if (piece.node != node) continue;
            hits.spans(piece.at + Math.max(0, from), piece.at + Math.min(piece.length, to),
                    (x0, x1) -> out.span(x + x0, x + x1));
        }
    }
}
