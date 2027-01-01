package com.crystalgui.widget.overlay;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.control.Button;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import javax.annotation.Nullable;

/**
 * A row of answers under the keyboard, as at the foot of a dialog: Left and Right move focus between its buttons,
 * wrapping at either end, and one focus ring slides from the button left to the one reached.
 *
 * <pre>{@code
 * UIElement footer = new UIElement();                 // positioned, so that the ring is placed in it
 * footer.append(new Button("Details"));
 * footer.append(new Button("Close"));
 * footer.append(ButtonRowKeys.install(footer).ring());
 * }</pre>
 *
 * <ul>
 *   <li>The ring is {@code .dialog-focus-ring}, and its look is the sheet's. A button it is on has
 *       {@code :state(ring-carried)}, for the sheet to take that button's own outline away.</li>
 *   <li>The arrows are a focused button's only, so a field keeps its caret keys, and move among its siblings.</li>
 *   <li>A host that a keymap could take the arrows from answers {@code claimsKey} with {@link #target}.</li>
 * </ul>
 */
public final class ButtonRowKeys {

    /** {@code :state(shown)}, and {@code parked} once it has been placed, from when it slides. */
    public static final String RING_CLASS = "dialog-focus-ring";
    private static final String SHOWN = "shown", PARKED = "parked";
    /** On a button whose ring this one draws. */
    private static final String CARRIED = "ring-carried";

    private final UIElement host;
    private final Predicate<Button> answers;
    private final BooleanSupplier live;
    private final UIElement ring = new UIElement();
    @Nullable
    private Button ringed;

    private ButtonRowKeys(UIElement host, Predicate<Button> answers, BooleanSupplier live) {
        this.host = host;
        this.answers = answers;
        this.live = live;
        ring.addClass(RING_CLASS);
        ring.setHitTest(false);
        host.onKeyDown.connect(event -> {
            Button next = target(event.getKeyCode());
            if (next == null) return;
            next.document().focus().requestFocus(next);
            event.stopPropagation();
        });
        host.onFocus.connect(event -> place());
        // Put back by the focus event where the focus stays on a button, before a frame has seen it gone
        host.onBlur.connect(event -> ring.setState(SHOWN, false));
    }

    /** Over the buttons at or under {@code host}. The caller appends {@link #ring} to it. */
    public static ButtonRowKeys install(UIElement host) {
        return install(host, button -> true, () -> true);
    }

    /**
     * As {@link #install(UIElement)}, for a host with other buttons, or one that is not always up.
     *
     * <pre>{@code
     * rowKeys = ButtonRowKeys.install(this, button -> button != closeButton, () -> open);
     * }</pre>
     */
    public static ButtonRowKeys install(UIElement host, Predicate<Button> answers, BooleanSupplier live) {
        return new ButtonRowKeys(host, answers, live);
    }

    /** The one ring, for the host to hold. */
    public UIElement ring() {
        return ring;
    }

    /** The button an arrow would move focus to, or null when it moves nothing. */
    @Nullable
    public Button target(int code) {
        if (!live.getAsBoolean() || (code != CgKeyCodes.KEY_LEFT && code != CgKeyCodes.KEY_RIGHT)) return null;
        UIDocument document = host.document();
        if (document == null) return null;
        if (!(document.focus().focused() instanceof Button focused) || !answers.test(focused)) return null;
        UINode row = focused.parent();
        if (row == null) return null;
        List<Button> beside = new ArrayList<>();
        for (UINode candidate : row.children()) {
            if (candidate instanceof Button button && document.focus().focusable(button)) beside.add(button);
        }
        int at = beside.indexOf(focused);
        if (at < 0 || beside.size() < 2) return null;
        int step = code == CgKeyCodes.KEY_RIGHT ? 1 : -1;
        return beside.get((at + step + beside.size()) % beside.size());
    }

    // Puts the ring under the focused button, seen or not: where a click or an opening dialog left the focus without a
    // ring, the first key then slides from there
    private void place() {
        UIDocument document = host.document();
        if (document == null) return;
        ringed = document.focus().focused() instanceof Button button && answers.test(button) ? button : null;
        boolean shown = ringed != null && ringed.isFocusVisible();
        Box at = ringed == null ? null : ringed.box(), own = ring.box(), within = host.box();
        if (at == null || own == null || within == null) {
            ring.setState(SHOWN, false);
            // Focused as the host opens, ahead of its first layout
            if (ringed != null) {
                ringed = null;
                document.scheduler().nextFrame(host, this::place);
            }
            return;
        }
        ringed.setState(CARRIED, true);
        ring.setState(SHOWN, shown);
        Vector2f to = Box.originIn(at, within);
        // Where the button is laid out, not where a transform of its own has it this moment
        Vector2f moved = at.movedByTransform(new Vector2f());
        float x = to.x - moved.x / at.zoom() - own.x(), y = to.y - moved.y / at.zoom() - own.y();
        float width = at.width(), height = at.height();
        StyleGroup.inlinePipeline(ring.getStyle().getGeneralGroup(), g -> g.transform(Transform.translate(x, y)));
        StyleGroup.inlinePipeline(ring.getStyle().getLayoutGroup(), l -> l.width(width).height(height));
        // It slides only once parked, two frames on: a transition switched on with the move it should run does not
        if (!ring.hasState(PARKED)) {
            document.scheduler().nextFrame(host, () -> document.scheduler().nextFrame(host,
                    () -> ring.setState(PARKED, true)));
        }
    }
}
