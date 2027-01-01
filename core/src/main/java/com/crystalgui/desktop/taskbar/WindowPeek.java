package com.crystalgui.desktop.taskbar;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowBounds;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector2f;

import javax.annotation.Nullable;

import java.util.ArrayList;

/**
 * Windows' Peek: one window shown where it sits, framed, with the rest of the desktop dimmed and every other window on
 * screen faded to its outline.
 *
 * <pre>{@code
 * WindowPeek peek = new WindowPeek(desktop);
 * peek.show(window);    // a minimised one is shown from its kept picture, where it would restore to
 * peek.show(other);     // switches
 * peek.sync();          // per frame while peeking
 * peek.end();           // everything as it was: nothing was raised, focused or restored
 * }</pre>
 */
final class WindowPeek {

    /** On every window faded out of the way. */
    static final String AWAY_STATE = "peeked-away";
    static final String LAYER_CLASS = "desktop-peek";
    static final String OUTLINE_CLASS = "peek-outline";
    /** Round the peeked window: the sheet frames it and dims what is outside. */
    static final String HIGHLIGHT_CLASS = "peek-highlight";
    private static final String ON_STATE = "on";

    /** How long the outlines are kept after the peek ends, past the sheet's fade. */
    private static final double CLEAR_AFTER = 0.3;

    private final Desktop desktop;
    private final UIElement layer = new UIElement();
    @Nullable
    private WindowFrame peeked;
    @Nullable
    private WindowThumbnail picture;
    private Connection clearing = Connection.DISCONNECTED;

    WindowPeek(Desktop desktop) {
        this.desktop = desktop;
        layer.addClass(LAYER_CLASS);
        layer.setInert(true);
    }

    /** The window being peeked at, or null. */
    @Nullable
    WindowFrame peeked() {
        return peeked;
    }

    void show(WindowFrame frame) {
        if (frame == peeked) return;
        UIDocument document = desktop.document();
        if (document == null) return;
        clearing.disconnect();
        peeked = frame;
        empty();
        if (layer.parent() == null) desktop.overlayLayer().append(layer);
        Box work = desktop.windowLayer().box();
        // First in the layer, so its dimming lies under the outlines
        UIElement highlight = new UIElement();
        highlight.addClass(HIGHLIGHT_CLASS);
        layer.append(highlight);
        for (WindowFrame other : desktop.windowManager().registry().windows()) {
            boolean away = other != frame && other.state() == WindowState.VISIBLE;
            other.setState(AWAY_STATE, away);
            Box box = other.box();
            if (!away || work == null || box == null) continue;
            Vector2f at = Box.originIn(box, work);
            UIElement outline = new UIElement();
            outline.addClass(OUTLINE_CLASS);
            place(outline, at.x, at.y, box.width(), box.height());
            layer.append(outline);
        }
        if (frame.state() == WindowState.HIDDEN && work != null) {
            WindowBounds bounds = frame.isMaximized()
                    ? new WindowBounds(0, 0, work.width(), work.height())
                    : frame.bounds(work.width() / 2f, work.height() / 2f);
            picture = new WindowThumbnail();
            place(picture, bounds.left(), bounds.top(), bounds.width(), bounds.height());
            layer.append(picture);
            picture.setFrame(frame);
            place(highlight, bounds.left(), bounds.top(), bounds.width(), bounds.height());
        } else if (work != null && frame.box() != null) {
            Vector2f at = Box.originIn(frame.box(), work);
            place(highlight, at.x, at.y, frame.box().width(), frame.box().height());
        }
        layer.setState(ON_STATE, true);
    }

    /** Keeps the picture of a minimised window up to date. */
    void sync() {
        if (picture != null) picture.syncSize();
    }

    void end() {
        if (peeked == null) return;
        peeked = null;
        for (WindowFrame each : desktop.windowManager().registry().windows()) each.setState(AWAY_STATE, false);
        layer.setState(ON_STATE, false);
        UIDocument document = desktop.document();
        if (document != null) clearing = document.scheduler().after(layer, CLEAR_AFTER, this::empty);
    }

    private void empty() {
        if (picture != null) picture.setFrame(null);
        picture = null;
        for (UIElement child : new ArrayList<>(layer.children().stream().map(UIElement.class::cast).toList())) {
            layer.remove(child);
        }
    }

    private static void place(UIElement element, float left, float top, float width, float height) {
        StyleGroup.inlinePipeline(element.getStyle().getLayoutGroup(),
                l -> l.left(left).top(top).width(width).height(height));
    }
}
