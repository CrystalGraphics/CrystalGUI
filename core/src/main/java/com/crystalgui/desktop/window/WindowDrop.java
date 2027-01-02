package com.crystalgui.desktop.window;

import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A place a window can be dropped to leave the desktop: a pill shown while one it takes is dragged.
 *
 * <pre>{@code
 * desktop.windowDrop().set("Put in World", frame -> canTake(frame), frame -> take(frame));
 * }</pre>
 *
 * <p>The window goes back to where the drag began before {@code drop} is called. One at a time: {@link #set} replaces.
 */
public final class WindowDrop {

    private final UIElement strip = new UIElement();
    private final UIText pill = new UIText("");
    @Nullable
    private Predicate<WindowFrame> takes;
    @Nullable
    private Consumer<WindowFrame> drop;
    private boolean over;

    public WindowDrop() {
        strip.addClass("window-drop");
        pill.addClass("window-drop-target");
        strip.setHitTest(false);
        strip.setDisplayed(false);
        strip.append(pill);
    }

    public void set(String label, Predicate<WindowFrame> takes, Consumer<WindowFrame> drop) {
        pill.setText(label);
        this.takes = takes;
        this.drop = drop;
    }

    /** What the desktop puts in its overlays. */
    public UIElement element() {
        return strip;
    }

    /* Each move of a drag: shows itself for a window it takes, and answers whether the pointer is on it */
    boolean drag(WindowFrame frame, UIElement bar, float pointerX, float pointerY) {
        if (takes == null || !takes.test(frame)) return false;
        strip.setDisplayed(true);
        Box target = pill.box(), from = bar.box(), root = strip.parentElement() == null ? null : strip.parentElement().box();
        boolean on = false;
        if (target != null && from != null && root != null) {
            Vector2f at = Box.originIn(from, root).add(pointerX, pointerY);
            Vector2f origin = Box.originIn(target, root);
            on = at.x >= origin.x && at.y >= origin.y && at.x <= origin.x + target.width()
                    && at.y <= origin.y + target.height();
        }
        if (on != over) {
            over = on;
            pill.setState("over", on);
        }
        return on;
    }

    /* The drag ended: whether the window was dropped here, which the caller then acts on with take() */
    boolean end() {
        boolean dropped = over;
        over = false;
        pill.setState("over", false);
        strip.setDisplayed(false);
        return dropped;
    }

    void take(WindowFrame frame) {
        if (drop != null) drop.accept(frame);
    }
}
