package com.crystalgui.widget.texteditor.part;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.text.wrap.LineProjection;
import com.crystalgui.text.wrap.ProjectedLines;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.texteditor.TextEditor;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * A square of the colour before each colour written in the text, as VS Code's colour decorators are.
 *
 * <p>It stands in the room {@link ColorSwatches#ROOM} leaves in the line, so nothing is drawn over.</p>
 */
public final class ColorSwatchesPart extends EditorViewPart {

    /** VS Code's: a square of 0.8em with 0.1em before it. */
    private static final float SIZE = 0.8f, BEFORE = 0.1f;

    private final DecorationPool pool;

    public ColorSwatchesPart(TextEditor editor) {
        super(editor);
        this.pool = new DecorationPool(editor::linesLayer, TextEditor.COLOR_SWATCH_CLASS, false);
    }

    @Override
    public void render(int firstViewLine, int lastViewLine) {
        if (!hasWindow(firstViewLine, lastViewLine)) {
            pool.hideAll();
            return;
        }
        float em = editor.getStyle().getGeneralGroup().fontSize();
        float size = Math.round(em * SIZE);
        float pad = editor.codeLeftPad();
        pool.beginPass();
        for (int viewLine = Math.max(0, firstViewLine); viewLine <= Math.min(lastViewLine, editor.viewLineCount() - 1); viewLine++) {
            ProjectedLines.ModelPosition model = editor.modelAt(viewLine);
            LineProjection projection = editor.projectionAt(viewLine);
            int from = projection.viewLineStart(model.viewLineInRow()), to = projection.viewLineEnd(model.viewLineInRow());
            for (ColorSwatches.Swatch each : editor.colorSwatches().on(model.row())) {
                if (each.column() < from || each.column() >= to) continue;
                float room = editor.roomBefore(model.row(), each.column());
                float x = pad + editor.xOfView(viewLine, projection.toViewPosition(each.column(), LineProjection.Affinity.RIGHT).column());
                float left = Math.round(x - room + em * BEFORE);
                float top = Math.round(editor.topOfViewLine(viewLine) + (editor.lineHeight() - size) / 2f);
                UIElement square = pool.next();
                StyleGroup.defaultPipeline(square.getStyle().getLayoutGroup(),
                        l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(top).width(size).height(size));
                square.generalStyle(g -> g.backgroundColor(each.argb()));
            }
        }
        pool.endPass();
    }
}
