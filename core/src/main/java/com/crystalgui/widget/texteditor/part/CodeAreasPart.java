package com.crystalgui.widget.texteditor.part;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.text.Rope;
import com.crystalgui.text.syntax.CodeAreas;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.texteditor.TextEditor;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * The areas behind a text's blocks, as {@link CodeAreas} has them: {@code .editor-area}, {@code :state(quote)} for a quote,
 * and {@code :state(first)} and {@code :state(last)} for the ends whose corners are round.
 *
 * <p>IntelliJ's {@code MarkdownBackgroundRenderer} (Apache 2.0) decides the shape: as far as the right edge, and stepping out
 * where a line of a quote starts further left.</p>
 */
public final class CodeAreasPart extends EditorViewPart {

    private static final String QUOTE = "quote", FIRST = "first", LAST = "last";
    /** Between an area and the editor's scrollbar. */
    private static final float RIGHT_GAP = 12f;

    private final DecorationPool areas;

    public CodeAreasPart(TextEditor editor) {
        super(editor);
        this.areas = new DecorationPool(editor::textViewport, TextEditor.AREA_CLASS, false);
    }

    @Override
    public void render(int firstViewLine, int lastViewLine) {
        areas.beginPass();
        CodeAreas source = editor.tokenizer().as(CodeAreas.class);
        if (source != null && hasWindow(firstViewLine, lastViewLine)) {
            Rope text = editor.buffer().document();
            int first = text.offsetToPoint(editor.viewLineStartOffset(firstViewLine)).row();
            int last = text.offsetToPoint(editor.viewLineStartOffset(lastViewLine)).row();
            int from = text.lineStartOffset(first), to = text.lineStartOffset(last) + editor.buffer().line(last).length();
            for (CodeAreas.Area each : source.areasIn(from, to)) place(text, each, first, last);
        }
        areas.endPass();
    }

    private void place(Rope text, CodeAreas.Area area, int firstShown, int lastShown) {
        int start = text.offsetToPoint(area.from()).row(), end = text.offsetToPoint(Math.min(area.to(), text.length())).row();
        float x = editor.xOfView(editor.projections().firstViewLineOfRow(start), area.from() - text.lineStartOffset(start));
        // A row past each end of what shows, so that a cut one's corners stay out of sight
        int row = Math.max(start, firstShown - 1), until = Math.min(end, lastShown + 1);
        while (row <= until) {
            float left = area.kind() == CodeAreas.Kind.QUOTE ? Math.min(x, textStart(row)) : x;
            int next = row + 1;
            while (next <= until && (area.kind() == CodeAreas.Kind.CODE || Math.min(x, textStart(next)) == left)) next++;
            place(area.kind(), row, next - 1, left, row == start, next - 1 == end);
            row = next;
        }
    }

    private float textStart(int row) {
        String line = editor.buffer().line(row);
        int column = 0;
        while (column < line.length() && (line.charAt(column) == ' ' || line.charAt(column) == '\t')) column++;
        return editor.xOfView(editor.projections().firstViewLineOfRow(row), column);
    }

    private void place(CodeAreas.Kind kind, int first, int last, float x, boolean starts, boolean ends) {
        float top = editor.screenTopOfViewLine(editor.projections().firstViewLineOfRow(first));
        float bottom = editor.screenTopOfViewLine(editor.projections().firstViewLineOfRow(last)
                + editor.projections().projectionOf(last).viewLineCount());
        float left = editor.codeLeftPad() + x - editor.scrollLeft();
        float width = editor.textViewportWidth() - RIGHT_GAP - left;
        if (bottom <= top || width <= 0f) return;
        UIElement area = areas.next();
        area.setState(QUOTE, kind == CodeAreas.Kind.QUOTE);
        area.setState(FIRST, starts);
        area.setState(LAST, ends);
        StyleGroup.defaultPipeline(area.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(top).width(width).height(bottom - top));
    }
}
