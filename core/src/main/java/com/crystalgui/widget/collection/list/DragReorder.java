package com.crystalgui.widget.collection.list;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.motion.SlotSlides;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.FrameScheduler;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Rows dragged into a new order, as a music player's queue is: the row held follows the pointer, the others slide
 * aside as it passes them, the panel scrolls at its edges, and Escape puts it back. A list may be one column or a
 * grid, and a row may also be pulled into a second list.
 *
 * <pre>{@code
 * DragReorder reorder = new DragReorder(panel);     // what scrolls, holding the lists
 * row.onMouseDown.connect(e -> reorder.press(row, e.getPosition().x(), e.getPosition().y(),
 *         (from, to) -> model.move(from, to)));      // among the rows of row's parent
 * row.onMouseUp.connect(e -> { if (!reorder.swallowClick()) play(row); });
 * }</pre>
 *
 * <p>A row that can also be pulled into another list, where a copy of it takes a place while it stays:</p>
 *
 * <pre>{@code
 * reorder.press(result, x, y, results::move)
 *        .orInto(queue, () -> rowFor(video), (px, py) -> overTheQueue(px, py), at -> model.insert(at, video));
 * }</pre>
 *
 * <ul>
 *   <li>A press that never moves stays a click; {@link #swallowClick} tells the two apart.</li>
 *   <li>Rows are already in their new order when a callback runs: rebuild from the model without moving them, or
 *       keep them as they are. Leave the rows alone while {@link #isDragging}.</li>
 *   <li>The held row has {@code :state(held)}. Style its lift there; the slide is {@code --motion-move-fast}.</li>
 *   <li>What layout moves below a list that grew slides too, and so does a change of order from anywhere else made
 *       through {@link #rearrange}.</li>
 * </ul>
 */
public final class DragReorder {

    /** On the row being dragged. */
    public static final String HELD_STATE = "held";
    /** On a row fading out. */
    public static final String LEAVING_STATE = "leaving";

    private static final float EDGE = 40f, SCROLL_PER_SECOND = 600f;

    /** A row of the list moved from one place to another. */
    public interface Moved {
        void moved(int from, int to);
    }

    private final UIElement panel;
    private final SlotSlides slides = new SlotSlides();

    /* The row pressed, its list, and what is in the hand: the row, or its copy over the other list */
    @Nullable
    private UIElement pressed, home, held, other;
    @Nullable
    private Supplier<UIElement> copy;
    @Nullable
    private BiPredicate<Float, Float> zone;
    @Nullable
    private Moved moved;
    @Nullable
    private IntConsumer dropped;

    private boolean live, swallow, armed;
    private int from;
    private float grabX, grabY, offsetX, offsetY;
    private int stillFrames;

    private final FrameScheduler.StoppingHook before = (delta, self) -> {
        if (live) follow(delta);
        else self.disconnect();
    };
    private final FrameScheduler.StoppingHook after = this::afterLayout;

    public DragReorder(UIElement panel) {
        this.panel = panel;
    }

    /** From a left press on a row, among its siblings. */
    public DragReorder press(UIElement row, float surfaceX, float surfaceY, Moved then) {
        swallow = false;
        armed = false;
        if (live || row.box() == null || row.parentElement() == null) return this;
        armed = true;
        pressed = row;
        home = row.parentElement();
        held = null;
        other = null;
        copy = null;
        zone = null;
        dropped = null;
        moved = then;
        Vector2f at = row.toLocal(surfaceX, surfaceY);
        grabX = at.x;
        grabY = at.y;
        Drag.start(row, surfaceX, surfaceY, CgMouseCodes.LEFT_BUTTON, this, Drag.DEFAULT_THRESHOLD_PX,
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
        return this;
    }

    /**
     * For the press just made: while the pointer is where {@code accepts} says (surface coordinates), the row goes
     * back and {@code row}'s copy takes a place in {@code into}, where letting go leaves it.
     */
    public DragReorder orInto(UIElement into, Supplier<UIElement> row, BiPredicate<Float, Float> accepts,
                              IntConsumer then) {
        if (!armed) return this;
        other = into;
        copy = row;
        zone = accepts;
        dropped = then;
        return this;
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

    /** Runs {@code change}, which reorders, adds or removes rows, and slides what it moved. */
    public void rearrange(Runnable change) {
        note();
        change.run();
        keepSliding();
    }

    private void begin() {
        live = true;
        swallow = true;
        offsetX = offsetY = 0;
        held = pressed;
        from = home.children().indexOf(held);
        note();
        held.setState(HELD_STATE, true);
        keepSliding();
        UIDocument document = panel.document();
        if (document != null) document.scheduler().everyIfAbsent(panel, before);
    }

    private void finish(boolean cancelled) {
        live = false;
        UIElement row = held;
        if (row == null) return;
        held = null;
        UIElement list = row.parentElement();
        boolean lent = row != pressed;
        note();
        if (cancelled && !lent) home.insertAt(from, row);
        int to = list.children().indexOf(row);
        if (cancelled && lent) row.removeSelf();
        else letGo(row);
        keepSliding();
        if (cancelled) return;
        if (lent) dropped.accept(to);
        else if (to != from) moved.moved(from, to);
    }

    /**
     * Fades {@code row} out, then runs {@code change}, which takes it away, and slides up what was below it. A row
     * already on its way out is left alone.
     *
     * <pre>{@code
     * reorder.dismiss(row, () -> { model.remove(item); row.removeSelf(); });
     * }</pre>
     */
    public void dismiss(UIElement row, Runnable change) {
        if (row.hasState(LEAVING_STATE)) return;
        row.setState(LEAVING_STATE, true);
        Animation out = row.animate(Arrays.asList(
                        Keyframe.at(0).set(StylePropertyRegistry.OPACITY.name, "1")
                                .set(StylePropertyRegistry.TRANSLATE.name, "0px 0px"),
                        Keyframe.at(1).set(StylePropertyRegistry.OPACITY.name, "0")
                                .set(StylePropertyRegistry.TRANSLATE.name, "48px 0px")),
                EffectTiming.of(row, "--motion-move-fast", "150ms ease-out").fill(EffectTiming.Fill.FORWARDS));
        // Taken away by something else meanwhile, the change still happens
        out.finished().whenComplete((done, cut) -> {
            rearrange(change);
            out.cancel();
            row.setState(LEAVING_STATE, false);
        });
    }

    /* Down from the hand, from where it is drawn to its place */
    private void letGo(UIElement row) {
        row.setState(HELD_STATE, false);
        Box box = row.box();
        if (box == null) return;
        box.setTransform(null);
        slides.slide(row, offsetX, offsetY);
    }

    /* Before layout, where the tree may change: scroll at the edges, then move the row to the nearest place */
    private void follow(float delta) {
        ReadOnlyVec2f pointer = pointer();
        if (pointer == null) return;
        scroll(pointer, delta);
        if (zone != null) cross(zone.test(pointer.x(), pointer.y()));
        Box box = held.box();
        if (box == null) return;
        UIElement list = held.parentElement();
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
            note();
            list.insertAt(index, held);
        }
    }

    /* Into the other list or back out of it */
    private void cross(boolean over) {
        if (over == (held != pressed)) return;
        note();
        if (over) {
            home.insertAt(from, pressed);
            letGo(pressed);
            held = copy.get();
            other.append(held);
        } else {
            held.removeSelf();
            held = pressed;
        }
        held.setState(HELD_STATE, true);
    }

    /* Where the held row's corner would be in its list; one in its own list never leaves it */
    private Vector2f place(ReadOnlyVec2f pointer, Box row) {
        UIElement list = held.parentElement();
        Vector2f at = list.toLocal(pointer.x(), pointer.y()).sub(grabX, grabY);
        Box bounds = list.box();
        if (held == pressed && bounds != null) {
            at.x = Math.max(0, Math.min(at.x, bounds.width() - row.width()));
            at.y = Math.max(0, Math.min(at.y, bounds.height() - row.height()));
        }
        return at;
    }

    /* Faster the further into the edge, as Chromium autoscrolls under a drag */
    private void scroll(ReadOnlyVec2f pointer, float delta) {
        Box box = panel.box();
        if (box == null) return;
        float y = panel.toLocal(pointer.x(), pointer.y()).y;
        float into = y < EDGE ? y - EDGE : y > box.height() - EDGE ? y - (box.height() - EDGE) : 0;
        if (into == 0) return;
        float speed = Math.max(-1, Math.min(1, into / EDGE)) * SCROLL_PER_SECOND;
        box.setScroll(box.scrollLeft(), box.scrollTop() + speed * delta);
    }

    /* Where everything that may move is now, to slide it from there: the panel's parts and each list's rows */
    private void note() {
        slides.follow(panel.children(), held);
        if (home != null) slides.follow(home.children(), held);
        if (other != null) slides.follow(other.children(), held);
        for (UIElement part : panel.children()) slides.follow(part.children(), held);
    }

    private void keepSliding() {
        stillFrames = 0;
        UIDocument document = panel.document();
        if (document != null) document.scheduler().afterLayoutIfAbsent(panel, after);
    }

    private void afterLayout(float delta, Connection self) {
        note();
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
        UIDocument document = panel.document();
        return document == null ? null : document.input().pointer();
    }
}
