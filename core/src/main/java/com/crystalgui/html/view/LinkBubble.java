package com.crystalgui.html.view;

import com.crystalgui.core.data.Transform2D;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;

/**
 * Where a link goes, in the corner of a page, while the pointer is on it: a browser's status bubble.
 *
 * <pre>{@code
 * LinkBubble bubble = new LinkBubble();
 * frame.append(page).append(bubble);              // frame: position relative, the page inside it
 * // and in the page's HtmlHost:
 * public void over(String address) { bubble.show(address); }
 * }</pre>
 *
 * <ul>
 *   <li>It is at the bottom left, and goes to the right while the pointer is near it.</li>
 *   <li>For links in a popup, {@link #overPopups()} draws it above that popup, still in its parent's corner.</li>
 *   <li>A long address is cut short at first, and shown whole once the pointer has rested on its link.</li>
 *   <li>When it appears, grows and goes is the sheet's: {@code .link-bubble}.</li>
 * </ul>
 *
 * <p>After Chromium's {@code chrome/browser/ui/views/status_bubble_views.cc}
 * (BSD-3-Clause, Copyright 2012 The Chromium Authors).</p>
 */
public final class LinkBubble extends UIElement {

    public static final String CLASS = "link-bubble";
    private static final String SHOWN = "shown", ASIDE = "aside";
    /** Chromium's {@code kMousePadding}: how near the pointer comes before it makes way. */
    private static final float ROOM = 20f;

    private final UIText address = new UIText("");
    private boolean overPopups;
    private Connection watching = Connection.DISCONNECTED;

    public LinkBubble() {
        addClass(CLASS);
        setHitTest(false);
        address.addClass("link-bubble-address");
        append(address);
    }

    /** Draws it above every popup open as it is shown, which would cover it. */
    public LinkBubble overPopups() {
        overPopups = true;
        return this;
    }

    /** The address of the link the pointer is on, or null once it is on none: the last one stays while it fades. */
    public void show(@Nullable String text) {
        boolean shown = text != null && !text.isEmpty();
        if (shown) address.setText(text);
        setState(SHOWN, shown);
        if (shown && overPopups && document() != null) document().promote(this);
        watching.disconnect();
        if (shown && document() != null) watching = document().scheduler().afterLayout(this, seconds -> makeWay());
    }

    public String text() {
        return address.getText();
    }

    public boolean isShown() {
        return hasState(SHOWN);
    }

    private void makeWay() {
        UIElement home = parentElement();
        Box box = box(), in = box == null || home == null ? null : overPopups ? home.box() : box.placedIn();
        if (in == null) return;
        Vector2f pointer = Transform2D.apply(in.worldToLocal(), document().input().pointer().x(), document().input().pointer().y());
        // Where it is when it isn't aside, so that going there doesn't bring it back
        boolean level = pointer.y > in.height() - box.height() - ROOM && pointer.y < in.height() + ROOM;
        boolean aside = level && pointer.x < box.width() + ROOM;
        setState(ASIDE, aside);
        if (overPopups) place(box.placedIn(), in, aside);
    }

    /** At {@code home}'s corner, in the layer it is raised to, whose corners are the window's. */
    private void place(@Nullable Box layer, Box home, boolean aside) {
        if (layer == null) return;
        Vector2f start = Transform2D.apply(home.localToWorld(), 0f, home.height());
        Vector2f end = Transform2D.apply(home.localToWorld(), home.width(), home.height());
        start = Transform2D.apply(layer.worldToLocal(), start.x, start.y);
        end = Transform2D.apply(layer.worldToLocal(), end.x, end.y);
        float left = start.x, right = layer.width() - end.x, bottom = layer.height() - end.y;
        layout(l -> {
            l.bottom(bottom);
            if (aside) l.leftAuto().right(right);
            else l.left(left).rightAuto();
        });
    }
}
