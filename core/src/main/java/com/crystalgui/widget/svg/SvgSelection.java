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
import com.crystalgraphics.svg.render.SvgPainter;
import com.crystalgraphics.svg.render.SvgTextLayout;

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

    /** Sets both ends to the caret nearest the point. False where the document holds no text to select. */
    boolean press(float x, float y) {
        texts.clear();
        collect(document);
        anchor = focus = nearest(x, y);
        return anchor != null;
    }

    /** Moves the far end to the caret nearest the point. */
    void drag(float x, float y) {
        if (anchor != null) focus = nearest(x, y);
    }

    /** Selects {@code count} characters of {@code text} from its {@code from}th; false where the document has no such text. */
    boolean range(SvgText text, int from, int count) {
        texts.clear();
        collect(document);
        int t = texts.indexOf(text);
        if (t < 0) return false;
        anchor = new Caret(t, from);
        focus = new Caret(t, from + count);
        return true;
    }

    /** The word round the caret, as a double press takes it. */
    void word() {
        if (anchor == null) return;
        List<SvgTextLayout.Glyph> glyphs = glyphs(anchor.text());
        int from = Math.min(anchor.at(), glyphs.size() - 1), to = from;
        while (from > 0 && inWord(glyphs.get(from - 1))) from--;
        while (to < glyphs.size() && inWord(glyphs.get(to))) to++;
        focus = new Caret(anchor.text(), to);
        anchor = new Caret(anchor.text(), from);
    }

    /** The whole of the text the caret is in: {@code user-select: all}. */
    void all() {
        if (anchor == null) return;
        focus = new Caret(anchor.text(), glyphs(anchor.text()).size());
        anchor = new Caret(anchor.text(), 0);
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

    private static boolean inWord(SvgTextLayout.Glyph glyph) {
        return Character.isLetterOrDigit(glyph.text().codePointAt(0));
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

    /** The caret by the character nearest the point, its own line preferred. */
    @Nullable
    private Caret nearest(float x, float y) {
        Caret found = null;
        float best = Float.MAX_VALUE;
        for (int t = 0; t < texts.size(); t++) {
            float[] at = SvgGeometry.fromDocument(texts.get(t), x, y);
            for (SvgTextLayout.Glyph g : glyphs(t)) {
                float cos = (float) Math.cos(g.rotate()), sin = (float) Math.sin(g.rotate());
                float dx = at[0] - g.x(), dy = at[1] - g.y();
                float along = dx * cos + dy * sin, across = dy * cos - dx * sin - (g.top() + g.height() / 2f);
                float middle = (g.left() + g.width() / 2f) * g.scale();
                float away = Math.abs(along - middle) + 4f * Math.max(0f, Math.abs(across) - g.height() / 2f);
                if (away < best) {
                    best = away;
                    found = new Caret(t, g.index() + (along > middle ? 1 : 0));
                }
            }
        }
        return found;
    }
}
