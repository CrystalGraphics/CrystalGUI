package com.crystalgui.widget.svg;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.svg.render.SvgTextLayout;
import com.crystalgui.text.PageWords;

/**
 * The text of an {@code svg} a player has selected: from one caret to another, a caret being a {@code text} and the number
 * of its characters before it. Positions are in the {@code svg}'s viewBox units.
 */
final class SvgSelection {

    private record Caret(int text, int at) {
    }

    private final SvgDocument document;
    private final List<SvgText> texts = new ArrayList<>();
    @Nullable
    private Caret anchor, focus;

    SvgSelection(SvgDocument document) {
        this.document = document;
    }

    /** The characters of every {@code text} in turn: offsets count through them. */
    int length() {
        gather();
        int length = 0;
        for (int t = 0; t < texts.size(); t++) length += glyphs(t).size();
        return length;
    }

    /** One character for each that offsets count, for their number: a ligature's first. */
    String characters() {
        gather();
        StringBuilder out = new StringBuilder();
        for (int t = 0; t < texts.size(); t++) {
            for (SvgTextLayout.Glyph glyph : glyphs(t)) out.append(glyph.text().isEmpty() ? ' ' : glyph.text().charAt(0));
        }
        return out.toString();
    }

    /** The caret nearest a point: its offset, its text, and how far the point is from that character. */
    record Near(int offset, SvgText text, float across, float down) {
    }

    @Nullable
    Near near(float x, float y) {
        gather();
        Near found = null;
        float best = Float.MAX_VALUE;
        int before = 0;
        for (int t = 0; t < texts.size(); t++) {
            float[] at = SvgGeometry.fromDocument(texts.get(t), x, y);
            List<SvgTextLayout.Glyph> glyphs = glyphs(t);
            for (SvgTextLayout.Glyph g : glyphs) {
                float cos = (float) Math.cos(g.rotate()), sin = (float) Math.sin(g.rotate());
                float dx = at[0] - g.x(), dy = at[1] - g.y();
                float along = dx * cos + dy * sin, off = dy * cos - dx * sin - (g.top() + g.height() / 2f);
                float middle = (g.left() + g.width() / 2f) * g.scale();
                float across = Math.max(0f, Math.abs(along - middle) - g.width() * g.scale() / 2f);
                float down = Math.max(0f, Math.abs(off) - g.height() / 2f);
                float away = down * 10000f + Math.abs(along - middle);
                if (away < best) {
                    best = away;
                    found = new Near(before + g.index() + (along > middle ? 1 : 0), texts.get(t), across, down);
                }
            }
            before += glyphs.size();
        }
        return found;
    }

    /** The characters from one offset to another. */
    String between(int from, int to) {
        Caret a = anchor, f = focus;
        show(from, to);
        String text = text();
        anchor = a;
        focus = f;
        return text;
    }

    /** Selects from one offset to another; nothing where {@code to} is not past {@code from}. */
    void show(int from, int to) {
        gather();
        anchor = to > from ? caretOf(from, false) : null;
        focus = to > from ? caretOf(to, true) : null;
    }

    /** The offset {@code count} from the start of {@code text}, or -1 where the document does not draw it. */
    int offsetOf(SvgText text, int count) {
        gather();
        int before = 0;
        for (int t = 0; t < texts.size(); t++) {
            if (texts.get(t) == text) return before + Math.min(count, glyphs(t).size());
            before += glyphs(t).size();
        }
        return -1;
    }

    /** The word round {@code offset}, within its own {@code text}. */
    int[] wordAt(int offset) {
        gather();
        int before = 0;
        for (int t = 0; t < texts.size(); t++) {
            List<SvgTextLayout.Glyph> glyphs = glyphs(t);
            if (offset > before + glyphs.size() && t < texts.size() - 1) {
                before += glyphs.size();
                continue;
            }
            if (glyphs.isEmpty()) break;
            // Words are of the characters, offsets of the glyphs that draw them
            StringBuilder line = new StringBuilder();
            int[] starts = new int[glyphs.size()];
            for (int i = 0; i < starts.length; i++) {
                starts[i] = line.length();
                line.append(glyphs.get(i).text());
            }
            int[] word = PageWords.wordAt(line, starts[Math.max(0, Math.min(offset - before, starts.length - 1))]);
            int from = 0, to = starts.length;
            while (from + 1 < starts.length && starts[from + 1] <= word[0]) from++;
            while (to > 0 && starts[to - 1] >= word[1]) to--;
            return new int[] {before + from, before + to};
        }
        return new int[] {0, 0};
    }

    /** An offset as a caret: at a join of two texts, the start of the later one unless it ends a selection. */
    private Caret caretOf(int offset, boolean end) {
        int before = 0;
        for (int t = 0; t < texts.size(); t++) {
            int size = glyphs(t).size();
            if (offset < before + size || end && offset == before + size || t == texts.size() - 1) {
                return new Caret(t, Math.max(0, Math.min(size, offset - before)));
            }
            before += size;
        }
        return new Caret(0, 0);
    }

    private void gather() {
        texts.clear();
        collect(document);
    }

    void clear() {
        anchor = focus = null;
    }

    boolean isEmpty() {
        return anchor == null || anchor.equals(focus);
    }

    /** The selected characters, a line for each {@code text}. */
    String text() {
        if (isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        for (int t = first().text(); t <= last().text(); t++) {
            if (t > first().text()) out.append('\n');
            for (SvgTextLayout.Glyph glyph : glyphs(t)) if (holds(t, glyph.index())) out.append(glyph.text());
        }
        return out.toString();
    }

    /** Draws the boxes of {@code text}'s selected characters, the canvas in its units. */
    void paint(CgCanvas canvas, SvgText text, int color) {
        if (isEmpty()) return;
        int t = texts.indexOf(text);
        if (t < first().text() || t > last().text()) return;
        for (SvgTextLayout.Glyph g : glyphs(t)) {
            if (!holds(t, g.index())) continue;
            float cos = (float) Math.cos(g.rotate()), sin = (float) Math.sin(g.rotate());
            float left = g.left() * g.scale(), right = left + g.width() * g.scale(), top = g.top(), bottom = top + g.height();
            CgVectorPath.Builder box = CgVectorPath.builder().moveTo(g.x() + cos * left - sin * top, g.y() + sin * left + cos * top);
            box.lineTo(g.x() + cos * right - sin * top, g.y() + sin * right + cos * top);
            box.lineTo(g.x() + cos * right - sin * bottom, g.y() + sin * right + cos * bottom);
            box.lineTo(g.x() + cos * left - sin * bottom, g.y() + sin * left + cos * bottom).close();
            canvas.fill(box.build(), color);
        }
    }

    private Caret first() {
        return before(anchor, focus) ? anchor : focus;
    }

    private Caret last() {
        return before(anchor, focus) ? focus : anchor;
    }

    private static boolean before(Caret a, Caret b) {
        return a.text() < b.text() || a.text() == b.text() && a.at() <= b.at();
    }

    private boolean holds(int text, int index) {
        Caret from = first(), to = last();
        return (text > from.text() || index >= from.at()) && (text < to.text() || index < to.at());
    }

    private void collect(SvgNode from) {
        for (SvgNode child : from.children()) {
            if (!child.drawn() || child.svgStyle().hidden()) continue;
            if (child instanceof SvgText text) texts.add(text);
            else collect(child);
        }
    }

    private List<SvgTextLayout.Glyph> glyphs(int text) {
        float[] box = document.viewBox();
        return SvgTextLayout.of(texts.get(text), SvgNode::svgStyle, box == null ? 0f : box[2], box == null ? 0f : box[3]);
    }

}
