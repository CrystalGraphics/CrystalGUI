package com.crystalgui.widget.collection.list;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.motion.SlotSlides;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.FrameScheduler;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Rows of a list that are dragged into a new order, as a music player's queue is: the row held follows the pointer,
 * the others slide aside as it passes them, its scroller scrolls at the edges, and Escape puts it back. The list may be
 * one column or a grid.
 *
 * <pre>{@code
 * DragReorder reorder = new DragReorder(queue, panel);          // queue's children are the rows; panel scrolls
 * row.onMouseDown.connect(e -> reorder.press(row, e.getPosition().x(), e.getPosition().y(),
 *         (from, to) -> model.move(from, to)));
 * row.onMouseUp.connect(e -> { if (!reorder.swallowClick()) play(row); });
 * }</pre>
 *
 * <p>A row dragged in from elsewhere: a copy of it takes a place in the list while the source stays.</p>
 *
 * <pre>{@code
 * reorder.lend(result, x, y, () -> rowFor(video), (px, py) -> overTheQueue(px, py), at -> model.insert(at, video));
 * }</pre>
 *
 * <ul>
 *   <li>A press that never moves stays a click; {@link #swallowClick} tells the two apart.</li>
 *   <li>Rows are already in their new order when the callback runs: rebuild from the model without moving them, or
 *       keep them as they are. Leave the list's rows alone while {@link #isDragging}.</li>
 *   <li>The held row has {@code :state(held)}, and {@code :state(outside)} where letting go would not add it. Style
 *       its lift there; the slide is {@code --motion-move-fast}.</li>
 *   <li>A change of order from anywhere else slides too, made through {@link #rearrange}.</li>
 * </ul>
 */
public final class DragReorder {

    /** On the row being dragged. */
    public static final String HELD_STATE = "held";
    /** On a lent row while letting go would drop it. */
    public static final String OUTSIDE_STATE = "outside";

    private static final float EDGE = 40f, SCROLL_PER_SECOND = 600f;

    /** A row of the list moved from one place to another. */
    public interface Moved {
        void moved(int from, int to);
    }

    private final UIElement list, scroller;
    private final SlotSlides slides = new SlotSlides();

    @Nullable
    private UIElement held, source;
    @Nullable
    private Supplier<UIElement> copy;
    @Nullable
    private BiPredicate<Float, Float> zone;
    @Nullable
    private Moved moved;
    @Nullable
    private IntConsumer dropped;

    private boolean live, swallow, outside;
    private int from;
    private float grabX, grabY, offsetX, offsetY;
    private int stillFrames;

    private final FrameScheduler.StoppingHook before = (delta, self) -> {
        if (live) follow(delta);
        else self.disconnect();
    };
    private final FrameScheduler.StoppingHook after = this::afterLayout;

    public DragReorder(UIElement list, UIElement scroller) {
        this.list = list;
        this.scroller = scroller;
    }

    /** From a left press on a row of the list. */
    public void press(UIElement row, float surfaceX, float surfaceY, Moved then) {
        if (!arm(row, surfaceX, surfaceY)) return;
        held = row;
        moved = then;
        start(surfaceX, surfaceY);
    }

    /**
     * From a left press on {@code from}, something outside the list: dragging it brings {@code row}'s copy, which joins
     * the list where it is let go if {@code accepts} that point (surface coordinates).
     */
    public void lend(UIElement from, float surfaceX, float surfaceY, Supplier<UIElement> row,
                     BiPredicate<Float, Float> accepts, IntConsumer then) {
        if (!arm(from, surfaceX, surfaceY)) return;
        copy = row;
        zone = accepts;
        dropped = then;
        start(surfaceX, surfaceY);
    }

    public boolean isDragging() {
        return live;
    }

    /** True once, for the release of a press that became a drag. */
    public boolean swallowClick() {
        boolean was = swallow;
        swallow = false;
        return was;
    }

    /** Runs {@code change}, which reorders or removes rows, and slides what it moved. */
    public void rearrange(Runnable change) {
        slides.follow(list.children(), held);
        change.run();
        keepSliding();
    }

    private boolean arm(UIElement pressed, float surfaceX, float surfaceY) {
        swallow = false;
        if (live || pressed.box() == null) return false;
        source = pressed;
        held = null;
        copy = null;
        zone = null;
        moved = null;
        dropped = null;
        Vector2f at = pressed.toLocal(surfaceX, surfaceY);
        grabX = at.x;
        grabY = at.y;
        return true;
    }

    private void start(float surfaceX, float surfaceY) {
        Drag.start(source, surfaceX, surfaceY, CgMouseCodes.LEFT_BUTTON, this, Drag.DEFAULT_THRESHOLD_PX,
                new Drag.Listener() {
                    @Override
                    public void onDragUpdate(float x, float y, float startX, float startY, float dx, float dy) {
                        if (!live) begin();
                    }

                    @Override
                    public void onDragEnd(float x, float y) {
                        if (live) finish(false);
                    }

                    @Override
                    public void onDragCancel() {
                        if (live) finish(true);
                    }
                });
    }

    private void begin() {
        live = true;
        swallow = true;
        outside = false;
        offsetX = offsetY = 0;
        slides.follow(list.children(), held);
        if (copy != null) {
            held = copy.get();
            list.append(held);
        }
        from = list.children().indexOf(held);
        held.setState(HELD_STATE, true);
        keepSliding();
        UIDocument document = list.document();
        if (document != null) document.scheduler().everyIfAbsent(list, before);
    }

    private void finish(boolean cancelled) {
        live = false;
        UIElement row = held;
        held = null;
        if (row == null) return;
        row.setState(HELD_STATE, false);
        row.setState(OUTSIDE_STATE, false);
        boolean lent = copy != null;
        boolean back = cancelled || lent && outside;
        slides.follow(list.children(), row);
        if (back) {
            if (lent) row.removeSelf();
            else list.insertAt(from, row);
        }
        int to = list.children().indexOf(row);
        Box box = row.box();
        if (box != null) {
            box.setTransform(null);
            // From where it is drawn to its place
            if (!(back && lent)) slides.slide(row, offsetX, offsetY);
        }
        keepSliding();
        if (back) return;
        if (lent) dropped.accept(to);
        else if (to != from) moved.moved(from, to);
    }

    /* Before layout, where the tree may change: scroll at the edges, then move the row to the nearest place */
    private void follow(float delta) {
        ReadOnlyVec2f pointer = pointer();
        Box box = held.box();
        if (pointer == null || box == null) return;
        scroll(pointer, delta);
        if (zone != null) {
            outside = !zone.test(pointer.x(), pointer.y());
            held.setState(OUTSIDE_STATE, outside);
            if (outside) return;
        }
        Vector2f at = place(pointer, box);
        float x = at.x + box.width() / 2f, y = at.y + box.height() / 2f;
        int index = -1, own = list.children().indexOf(held), i = 0;
        float nearest = Float.MAX_VALUE;
        for (UIElement row : list.children()) {
            Box slot = row.box();
            if (slot != null) {
                float dx = x - (slot.x() + slot.width() / 2f), dy = y - (slot.y() + slot.height() / 2f);
                if (dx * dx + dy * dy < nearest) {
                    nearest = dx * dx + dy * dy;
                    index = i;
                }
            }
            i++;
        }
        if (index >= 0 && index != own) {
            slides.follow(list.children(), held);
            list.insertAt(index, held);
        }
    }

    /* Where the held row's corner would be in the list; one of the list's own never leaves it */
    private Vector2f place(ReadOnlyVec2f pointer, Box row) {
        Vector2f at = list.toLocal(pointer.x(), pointer.y()).sub(grabX, grabY);
        Box bounds = list.box();
        if (copy == null && bounds != null) {
            at.x = Math.max(0, Math.min(at.x, bounds.width() - row.width()));
            at.y = Math.max(0, Math.min(at.y, bounds.height() - row.height()));
        }
        return at;
    }

    /* Faster the further into the edge, as Chromium autoscrolls under a drag */
    private void scroll(ReadOnlyVec2f pointer, float delta) {
        Box box = scroller.box();
        if (box == null) return;
        float y = scroller.toLocal(pointer.x(), pointer.y()).y;
        float into = y < EDGE ? y - EDGE : y > box.height() - EDGE ? y - (box.height() - EDGE) : 0;
        if (into == 0) return;
        float speed = Math.max(-1, Math.min(1, into / EDGE)) * SCROLL_PER_SECOND;
        box.setScroll(box.scrollLeft(), box.scrollTop() + speed * delta);
    }

    private void keepSliding() {
        stillFrames = 0;
        UIDocument document = list.document();
        if (document != null) document.scheduler().afterLayoutIfAbsent(list, after);
    }

    private void afterLayout(float delta, Connection self) {
        slides.follow(list.children(), held);
        ReadOnlyVec2f pointer = live && held != null ? pointer() : null;
        Box box = pointer == null ? null : held.box();
        if (box != null) {
            Vector2f at = place(pointer, box);
            offsetX = at.x - box.x();
            offsetY = at.y - box.y();
            box.setZIndex(1);
            box.setTransform(Transform.translate(offsetX, offsetY));
        }
        stillFrames = live || slides.isPlaying() ? 0 : stillFrames + 1;
        // Where things are has to be known a frame before the next change
        if (stillFrames < 2) return;
        slides.forget();
        self.disconnect();
    }

    @Nullable
    private ReadOnlyVec2f pointer() {
        UIDocument document = list.document();
        return document == null ? null : document.input().pointer();
    }
}
