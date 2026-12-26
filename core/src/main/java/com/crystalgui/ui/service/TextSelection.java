package com.crystalgui.ui.service;

import com.crystalgui.ui.input.FocusPolicy;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.command.ClipboardCommands;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.ui.box.Box;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;

/**
 * The one text selection of a document: from a caret in one {@link SelectableText} to a caret in the same or another,
 * with everything drawn between them. A drag makes it, the copy command takes it.
 *
 * <pre>{@code
 * // Text is selectable where CSS says: .lore { user-select: text; }
 * String taken = document.selection().text();   // a line for each element
 * document.selection().clear();
 * }</pre>
 *
 * <ul>
 *   <li>Order is the order of the box tree, so what is not rendered is never part of it.</li>
 *   <li>{@code user-select: all} takes its element whole on one press; {@code contain} keeps a drag inside it.</li>
 * </ul>
 */
public final class TextSelection {

    /** How far a press may wander and still be a click. */
    private static final float STILL_PX = 2f;

    private final UIDocument document;
    @Nullable
    private SelectableText anchor, focus;
    private int anchorAt, focusAt;
    /** What currently draws a part of it. */
    private final List<SelectableText> shown = new ArrayList<>();

    public TextSelection(UIDocument document) {
        this.document = document;
        ClipboardCommands.register();
        // A press anywhere else ends it; a selectable element's own listener then begins another
        document.events.getGroup(MouseEvent.Down.class).attachListener((el, event) -> {
            if (event.getButtonId() == CgMouseCodes.LEFT_BUTTON) clear();
        }, true, false);
    }

    /** A left press on {@code on}: a caret, or a word on the second press and everything on the third; a drag extends. */
    public void press(SelectableText on, MouseEvent.Down event) {
        if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || !on.selectsText()) return;
        UIElement element = on.element();
        UserSelect select = element.computedStyle().get(StylePropertyRegistry.USER_SELECT);
        // Focus first: what was focused losing it may clear, and the copy command goes to the focused element
        element.setFocusPolicy(FocusPolicy.CLICK);
        document.focus().requestPointerFocus(element);
        float x = event.getPosition().x(), y = event.getPosition().y();
        if (select == UserSelect.ALL || event.getDetail() > 2) {
            set(on, 0, on, on.textLength());
        } else if (event.getDetail() == 2) {
            int[] word = on.wordAt(on.caretAt(x, y));
            set(on, word[0], on, word[1]);
        } else {
            int at = on.caretAt(x, y);
            set(on, at, on, at);
        }
        if (select == UserSelect.ALL) return;
        // A word or the whole, taken by a second or third press, stays until the pointer leaves where it was pressed
        boolean whole = event.getDetail() > 1;
        boolean[] moved = {false};
        // Until it has moved a little it's a click, which whatever the text is in may be waiting for
        Drag.start(element, x, y, CgMouseCodes.LEFT_BUTTON, null, STILL_PX, (toX, toY, startX, startY, dx, dy) -> {
            Box box = element.box();
            moved[0] |= Math.abs(dx) + Math.abs(dy) > STILL_PX;
            if (box == null || anchor != on || whole && !moved[0]) return;
            // A drag answers in the source's own space
            Vector2f at = Transform2D.apply(box.localToWorld(), toX, toY);
            drag(select == UserSelect.CONTAIN ? on : null, at.x(), at.y());
        });
    }

    /** Moves the far end to the caret nearest the point: within {@code only}, or in whatever text is nearest. */
    private void drag(@Nullable SelectableText only, float x, float y) {
        SelectableText nearest = only;
        float best = Float.MAX_VALUE;
        if (nearest == null) {
            for (SelectableText each : all()) {
                float away = away(each.element(), x, y);
                if (away < best) {
                    best = away;
                    nearest = each;
                }
            }
        }
        if (nearest != null) set(anchor, anchorAt, nearest, nearest.caretAt(x, y));
    }

    /** How far the point is from the element's box, a line above or below counting for more than the same across. */
    private static float away(UIElement element, float x, float y) {
        Box box = element.box();
        if (box == null) return Float.MAX_VALUE;
        Vector2f at = element.toLocal(x, y);
        float across = Math.max(0f, Math.max(-at.x(), at.x() - box.width()));
        float down = Math.max(0f, Math.max(-at.y(), at.y() - box.height()));
        return across + 4f * down;
    }

    /** Selects from a caret to another; either order. */
    public void set(SelectableText from, int fromAt, SelectableText to, int toAt) {
        anchor = from;
        anchorAt = fromAt;
        focus = to;
        focusAt = toAt;
        show();
    }

    public void clear() {
        anchor = focus = null;
        show();
    }

    public boolean isEmpty() {
        return anchor == null || anchor == focus && anchorAt == focusAt;
    }

    /** Whether it starts in {@code on}: that element holds the focus and answers the copy command. */
    public boolean startsIn(SelectableText on) {
        return anchor == on && !isEmpty();
    }

    /** The selected characters, a line for each element. */
    public String text() {
        StringBuilder out = new StringBuilder();
        for (Part part : parts()) {
            if (out.length() > 0) out.append('\n');
            out.append(part.on.textBetween(part.from, part.to));
        }
        return out.toString();
    }

    private record Part(SelectableText on, int from, int to) {
    }

    /** What each element holds of it, in order. */
    private List<Part> parts() {
        if (isEmpty()) return List.of();
        List<SelectableText> all = anchor == focus ? List.of(anchor) : all();
        int a = all.indexOf(anchor), f = all.indexOf(focus);
        if (a < 0 || f < 0) return List.of();
        boolean forward = a < f || a == f && anchorAt <= focusAt;
        int first = forward ? a : f, last = forward ? f : a;
        int start = forward ? anchorAt : focusAt, end = forward ? focusAt : anchorAt;
        List<Part> parts = new ArrayList<>(last - first + 1);
        for (int i = first; i <= last; i++) {
            SelectableText on = all.get(i);
            int length = on.textLength();
            int from = i == first ? Math.min(start, length) : 0, to = i == last ? Math.min(end, length) : length;
            if (to > from) parts.add(new Part(on, from, to));
        }
        return parts;
    }

    private void show() {
        List<Part> parts = parts();
        for (SelectableText each : shown) {
            boolean still = false;
            for (Part part : parts) still |= part.on == each;
            if (!still) each.showSelection(0, 0);
        }
        shown.clear();
        for (Part part : parts) {
            part.on.showSelection(part.from, part.to);
            shown.add(part.on);
        }
    }

    private List<SelectableText> all() {
        List<SelectableText> out = new ArrayList<>();
        collect(document.box(), out);
        return out;
    }

    private static void collect(@Nullable Box box, List<SelectableText> out) {
        if (box == null) return;
        if (box.node() instanceof SelectableText text && text.selectsText()) out.add(text);
        for (Box child : box.children()) collect(child, out);
    }

    /** Copy alone: selected text is read, never written. */
    public ClipboardActions clipboard() {
        return clipboard;
    }

    private final ClipboardActions clipboard = new ClipboardActions() {
        @Override
        public boolean canCut() {
            return false;
        }

        @Override
        public void cut() {
        }

        @Override
        public boolean canCopy() {
            return !isEmpty();
        }

        @Override
        public void copy() {
            String copied = text();
            if (!copied.isEmpty()) CgHostThread.CLIENT.run(() -> CgClipboard.set(copied));
        }

        @Override
        public boolean canPaste() {
            return false;
        }

        @Override
        public void paste() {
        }
    };
}
