package com.crystalgui.widget.texteditor.part;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.text.PeerSelection;
import com.crystalgui.text.Selection;
import com.crystalgui.text.wrap.LineProjection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.TextEditor;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * Others editing the same text: a band for each selection, a caret and a name, in that peer's colour.
 *
 * <p>Ported in shape from {@code @codemirror/collab}'s example cursors and VS Code Live Share's presence.</p>
 */
public final class PeersPart extends EditorViewPart {

    private final DecorationPool bands;
    private final DecorationPool carets;
    private final DecorationPool names;

    public PeersPart(TextEditor editor) {
        super(editor);
        this.bands = new DecorationPool(editor::linesLayer, TextEditor.PEER_SELECTION_CLASS, false);
        this.carets = new DecorationPool(editor::linesLayer, TextEditor.PEER_CARET_CLASS, false);
        this.names = new DecorationPool(editor::linesLayer, TextEditor.PEER_NAME_CLASS, true);
    }

    @Override
    public void render(int firstViewLine, int lastViewLine) {
        bands.beginPass();
        carets.beginPass();
        names.beginPass();
        if (hasWindow(firstViewLine, lastViewLine)) {
            int length = editor.buffer().length();
            for (PeerSelection peer : editor.buffer().peers()) {
                for (Selection selection : peer.selections()) {
                    if (selection.end() > length) continue;
                    band(peer, selection, firstViewLine, lastViewLine);
                    caret(peer, selection.head(), firstViewLine, lastViewLine);
                }
            }
        }
        bands.endPass();
        carets.endPass();
        names.endPass();
    }

    private void band(PeerSelection peer, Selection selection, int firstViewLine, int lastViewLine) {
        if (selection.isEmpty()) return;
        int startView = editor.viewLineOf(selection.start(), LineProjection.Affinity.RIGHT);
        int endView = editor.viewLineOf(selection.end(), LineProjection.Affinity.LEFT);
        for (int viewLine = Math.max(firstViewLine, startView);
             viewLine <= Math.min(lastViewLine, endView); viewLine++) {
            if (viewLine < 0 || viewLine >= editor.viewLineCount()) continue;
            int from = Math.max(editor.viewLineStartOffset(viewLine), selection.start());
            int to = Math.min(editor.viewLineEndOffset(viewLine), selection.end());
            if (to < from) continue;
            float left = x(viewLine, from, LineProjection.Affinity.RIGHT);
            float width = Math.max(1f, x(viewLine, to, LineProjection.Affinity.LEFT) - left);
            place(coloured(bands, peer), left, editor.topOfViewLine(viewLine), width, editor.lineHeight());
        }
    }

    private void caret(PeerSelection peer, int offset, int firstViewLine, int lastViewLine) {
        int viewLine = editor.viewLineOf(offset, LineProjection.Affinity.LEFT);
        if (viewLine < firstViewLine || viewLine > lastViewLine || viewLine >= editor.viewLineCount()) return;
        float width = Math.max(1f, editor.getStyle().getGeneralGroup().caretWidth());
        float left = x(viewLine, offset, LineProjection.Affinity.LEFT) - width;
        float top = editor.topOfViewLine(viewLine);
        place(coloured(carets, peer), left, top, width, editor.lineHeight());

        UIElement name = coloured(names, peer);
        for (UIElement child : name.children()) {
            if (child instanceof UIText label) label.setText(peer.name());
        }
        // Above the caret, or below it on the first row
        float nameTop = viewLine == 0 ? top + editor.lineHeight() : top - editor.lineHeight() * 0.75f;
        StyleGroup.inlinePipeline(name.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(nameTop).widthAuto().heightAuto());
    }

    private static UIElement coloured(DecorationPool pool, PeerSelection peer) {
        UIElement element = pool.next();
        for (int i = 0; i < PeerSelection.COLORS; i++) {
            if (i != peer.color()) element.removeClass("peer-" + i);
        }
        return element.addClass("peer-" + peer.color());
    }

    private float x(int viewLine, int offset, LineProjection.Affinity affinity) {
        int rowStart = editor.buffer().document().lineStartOffset(editor.modelAt(viewLine).row());
        LineProjection.ViewPosition view = editor.projectionAt(viewLine)
                .toViewPosition(offset - rowStart, affinity);
        return editor.codeLeftPad() + editor.xOfView(viewLine, view.column());
    }

    private static void place(UIElement element, float left, float top, float width, float height) {
        StyleGroup.inlinePipeline(element.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(top).width(width).height(height));
    }
}
