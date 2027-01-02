package com.crystalgui.desktop.window;

import javax.annotation.Nullable;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * A window's frame about an application shown as a game screen: the theme's window behind its content and the window's
 * own caption over the top of it. The content is not moved: the frame goes round wherever it is.
 *
 * <pre>{@code
 * ScreenFrame frame = new ScreenFrame(kind.displayName(), kind.icon(), this::hide);
 * layer.append(frame.backing());      // under the content
 * layer.append(portal);
 * layer.append(frame.caption());      // over it, so its buttons take clicks
 * // each frame, in the layer's own pixels
 * frame.around(x, y, width, height);
 * }</pre>
 */
public final class ScreenFrame {

    public static final String CLASS = "screen-frame";

    private static final class Backing extends UIElement {
        Backing() {
            super(WindowFrame.NAME);
        }
    }

    private final UIElement backing = new Backing();
    private final WindowCaption caption;
    private float x, y, width, height;

    /** @param icon the application's, or null for its initial */
    public ScreenFrame(String title, @Nullable String icon, Runnable close) {
        caption = new WindowCaption(title, () -> {
        }, () -> {
        }, close);
        caption.icon().show(WindowIcon.draws(icon) ? icon : null, title);
        caption.minimizeButton().setDisplayed(false);
        caption.maximizeButton().setDisplayed(false);
        backing.addClass(CLASS);
        backing.setState(WindowFrame.ACTIVE_STATE, true);
        caption.addClass(CLASS + "-caption");
        backing.setDisplayed(false);
        caption.setDisplayed(false);
    }

    public UIElement backing() {
        return backing;
    }

    public UIElement caption() {
        return caption;
    }

    /** A button in the caption, before the close button. */
    public void addButton(Button button) {
        caption.controls().insertAt(0, button);
    }

    /** Something of the application's in the caption, before its buttons. */
    public void addChrome(UIElement chrome) {
        caption.insertAt(caption.children().indexOf(caption.controls()), chrome);
    }

    /** The shell's mark for an application from a server's files. */
    public void markFromServer(String namespace) {
        UIText mark = new UIText(namespace);
        mark.addClass(WindowFrame.SERVER_MARK_CLASS);
        Tooltip.attach(mark, "From the server: " + namespace).addClass(Tooltip.WAIT_CLASS);
        caption.insertAt(caption.children().indexOf(caption.titleLabel()), mark);
    }

    /** Goes round content at {@code (left, top)}, {@code wide} by {@code tall}; nothing shows until it has a size. */
    public void around(float left, float top, float wide, float tall) {
        Box bar = caption.box();
        float head = bar == null || bar.height() <= 0 ? 32 : bar.height();
        if (!(wide > 0 && tall > 0) || (left == x && top == y && wide == width && tall + head == height)) return;
        x = left;
        y = top;
        width = wide;
        height = tall + head;
        backing.setDisplayed(true);
        caption.setDisplayed(true);
        put(backing, x, y - head, width, height);
        StyleGroup.inlinePipeline(caption.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).left(x).top(y - head).width(width));
    }

    private static void put(UIElement element, float left, float top, float wide, float tall) {
        StyleGroup.inlinePipeline(element.getStyle().getLayoutGroup(),
                l -> l.positionType(TaffyPosition.ABSOLUTE).left(left).top(top).width(wide).height(tall));
    }
}
