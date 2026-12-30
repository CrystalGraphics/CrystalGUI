package com.crystalgui.desktop.taskbar;

import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Popover;

/**
 * "Automatically hide the taskbar", as Windows': the bar leaves the layout, so windows have the whole height, and
 * slides down to its top light. The pointer at the bottom edge brings it back, and it stays while something holds it:
 * the pointer, the launcher, a menu, a preview, a drag along it, keyboard focus, or a window wanting attention.
 *
 * <pre>{@code
 * TaskbarAutoHide autoHide = new TaskbarAutoHide(bar);
 * autoHide.tick(deltaSeconds);   // every frame the bar is in the tree
 * }</pre>
 *
 * <p>What it looks like is {@code taskbar:state(auto-hide)} and {@code :state(tucked)} in {@code desktop/taskbar.css}.</p>
 */
final class TaskbarAutoHide {

    static final String AUTO_HIDE = "auto-hide", TUCKED = "tucked", STILL = "still";

    /** How close to the desktop's bottom edge the pointer calls the bar up, in surface pixels. */
    private static final float REVEAL = 4f;
    /** How long nothing has to hold it before it goes. */
    private static final float LINGER_SECONDS = 0.4f;

    private final Taskbar bar;
    private float free;

    TaskbarAutoHide(Taskbar bar) {
        this.bar = bar;
    }

    void tick(float deltaSeconds) {
        Desktop desktop = bar.desktop();
        UIDocument document = bar.document();
        boolean on = desktop != null && document != null && desktop.desktopSettings().taskbarAutoHide();
        bar.setState(AUTO_HIDE, on);
        bar.setState(STILL, on && !WindowAnimator.isEnabled());
        if (!on || held(desktop, document)) {
            free = 0f;
            if (!bar.hasState(TUCKED)) return;
            // Only from all the way down: turned around mid-slide, the buttons are still in view
            boolean down = bar.getAnimations().isEmpty();
            bar.setState(TUCKED, false);
            if (on && down) bar.playReveal();
            return;
        }
        free += deltaSeconds;
        if (free >= LINGER_SECONDS) bar.setState(TUCKED, true);
    }

    private boolean held(Desktop desktop, UIDocument document) {
        float x = document.input().pointer().x(), y = document.input().pointer().y();
        // Tucked, only the edge calls it: the sliver that shows is part of that strip
        if (desktop.containsSurfacePoint(x, y) && !desktop.containsSurfacePoint(x, y + REVEAL)) return true;
        if (!bar.hasState(TUCKED) && bar.containsSurfacePoint(x, y)) return true;
        UIElement focused = document.focus().focused();
        if (focused != null && focused.isFocusVisible() && UIElement.isShadowIncludingInclusiveAncestor(bar, focused)) {
            return true;
        }
        return bar.hasSomethingUp() || openMenu();
    }

    private boolean openMenu() {
        for (int i = 0; i < bar.children().size(); i++) {
            if (bar.children().get(i) instanceof Popover popover && popover.isOpen()) return true;
        }
        return false;
    }
}
