package com.crystalgui.widget.texteditor.part;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.text.Rope;
import com.crystalgui.text.wrap.ProjectedLines;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.texteditor.GutterMark;
import com.crystalgui.widget.texteditor.TextEditor;
import dev.vfyjxf.taffy.style.TaffyPosition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** The {@link GutterMark}s, in a column of their own between the numbers and the fold arrows. */
public final class GutterMarksPart extends EditorViewPart {

    /** Of the row's height, as IntelliJ's are. */
    private static final float SIZE = 0.8f;

    private static final class Slot {
        final UIElement element = new UIElement();
        final Tooltip tooltip = Tooltip.attach(element, "");
        @Nullable GutterMark mark;

        void show(@Nullable GutterMark next) {
            if (mark == next) return;
            if (mark != null) element.setState(mark.state(), false);
            if (next != null) {
                element.setState(next.state(), true);
                tooltip.setText(next.tooltip());
            }
            mark = next;
        }
    }

    private final CgJobKey key = CgJobKey.of(this, "gutter-marks");
    private final List<Slot> slots = new ArrayList<>();

    @Nullable private Function<String, List<GutterMark>> source;
    /** The text {@link #marks} were asked for. */
    @Nullable private Rope read;
    private Map<Integer, GutterMark> marks = Map.of();

    public GutterMarksPart(TextEditor editor) {
        super(editor);
    }

    public void setSource(@Nullable Function<String, List<GutterMark>> source) {
        this.source = source;
        read = null;
        marks = Map.of();
    }

    /** The column's width: there whenever marks may be, so the text doesn't move as one comes and goes. */
    public float width() {
        return source == null ? 0f : editor.lineHeight() * SIZE;
    }

    @Override
    public void render(int firstViewLine, int lastViewLine) {
        int used = 0;
        if (source != null && editor.isGutterVisible()) {
            ask();
            int last = Math.min(lastViewLine, editor.viewLineCount() - 1);
            for (int viewLine = Math.max(0, firstViewLine); viewLine <= last && !marks.isEmpty(); viewLine++) {
                ProjectedLines.ModelPosition model = editor.modelAt(viewLine);
                GutterMark mark = model.viewLineInRow() == 0 ? marks.get(model.row()) : null;
                if (mark != null) place(slot(used++), mark, viewLine);
            }
        }
        for (int i = used; i < slots.size(); i++) {
            slots.get(i).show(null);
            DecorationPool.hide(slots.get(i).element);
        }
    }

    private void ask() {
        Rope text = editor.buffer().document();
        if (text == read) return;
        read = text;
        Function<String, List<GutterMark>> asked = source;
        JobScheduler.shared()
                .<List<GutterMark>>job(key, CgJobLane.LATENCY, context -> asked.apply(text.toString()))
                .onDone(found -> {
                    if (asked != source || found == null) return;
                    Map<Integer, GutterMark> byRow = new HashMap<>();
                    for (GutterMark mark : found) byRow.put(mark.row(), mark);
                    marks = byRow;
                })
                .submit();
    }

    private void place(Slot slot, GutterMark mark, int viewLine) {
        slot.show(mark);
        DecorationPool.show(slot.element);
        final float size = width();
        final float top = editor.topOfViewLine(viewLine) + (editor.lineHeight() - size) / 2f;
        StyleGroup.defaultPipeline(slot.element.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).left(0f).top(top).width(size).height(size));
    }

    private Slot slot(int index) {
        while (slots.size() <= index) {
            Slot slot = new Slot();
            slot.element.addClass(TextEditor.GUTTER_MARK_CLASS);
            slot.element.onMouseDown.attachListener((element, event) -> {
                if (slot.mark != null && event.getButtonId() == CgMouseCodes.LEFT_BUTTON) slot.mark.onPress().run();
                event.stopPropagation();
            }, false, false);
            // The fold column's layer: the gutter's own takes no presses
            editor.foldLayer().append(slot.element);
            slots.add(slot);
        }
        return slots.get(index);
    }
}
