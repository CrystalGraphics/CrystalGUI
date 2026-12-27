package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CSS's {@code content-visibility: auto} (css-contain-2): an element far from the view leaves its contents out, unstyled
 * and with no boxes, and takes its {@code contain-intrinsic-size} instead. What comes near is put back in the same frame.
 *
 * <pre>{@code
 * article > * { content-visibility: auto; contain-intrinsic-size: auto 100px; }
 * }</pre>
 *
 * <ul>
 *   <li>With {@code auto} in its intrinsic size, an element that was shown once keeps the size it had.</li>
 *   <li>One that holds the focus is never left out.</li>
 *   <li>The view is the nearest scroll container's, and the document's for one in none.</li>
 * </ul>
 *
 * <p>As Blink's {@code DisplayLockContext} and {@code DisplayLockDocumentState} have it, asked after a layout rather than
 * by an intersection observer.</p>
 */
public final class ContentVisibility {

    /** How far past the view contents are shown, in views, and how far they are kept once they are. */
    private static final float NEAR = 0.75f, KEPT = 1.5f;
    /** How near, in views, one without its contents has to be before any are shown. */
    private static final float SOON = 0.25f;

    private final Set<UIElement> automatic = new LinkedHashSet<>();
    private boolean tracked;
    private final List<UIElement> moved = new ArrayList<>();
    /** The focused element and all it is in. */
    private final Set<UIElement> holding = new HashSet<>();

    ContentVisibility() {
    }

    /** {@code element} got a box while its {@code content-visibility} is {@code auto}. */
    void track(UIElement element) {
        tracked |= automatic.add(element);
    }

    /** Whether any was tracked since this was last asked. */
    boolean takeTracked() {
        boolean was = tracked;
        tracked = false;
        return was;
    }

    /** Its box went, or it is {@code auto} no more. */
    void forget(UIElement element) {
        automatic.remove(element);
    }

    /**
     * After a layout: shows the contents of what came near the view and leaves out those of what went far from it.
     *
     * @param inViewOnly act only where something in the view itself has no contents: what is merely near waits for the next frame
     * @return whether any did, so that style and layout have to run again
     */
    public boolean update(UIDocument document, boolean inViewOnly) {
        if (automatic.isEmpty()) return false;
        moved.clear();
        boolean urgent = false;
        holding.clear();
        for (UIElement at = document.focus().focused(); at != null; at = at.composedParent()) holding.add(at);
        Box port = null, holder = null;
        float holderX = 0f, holderY = 0f;
        for (UIElement element : automatic) {
            Box box = element.box();
            if (box == null || !element.leavesOutContents()) continue;
            Box host = box.host();
            if (host != holder || port == null) {
                holder = host;
                port = scroller(box);
                // Positions among siblings are a sum: one walk up for all of them
                float[] at = within(host, port);
                holderX = at[0];
                holderY = at[1];
            }
            float x = holderX + box.x, y = holderY + box.y;
            boolean shown = !element.skipsContents();
            float reach = shown ? KEPT : NEAR;
            float across = port.width * reach, down = port.height * reach;
            boolean near = x + box.width >= -across && x <= port.width + across && y + box.height >= -down && y <= port.height + down;
            if (near == shown || shown && holding.contains(element)) continue;
            moved.add(element);
            // Room left before it is seen: many are shown at once then, not a few of them each frame of a scroll
            float room = inViewOnly ? 0f : SOON, beside = port.width * room, below = port.height * room;
            urgent |= !shown && x + box.width >= -beside && x <= port.width + beside && y + box.height >= -below
                    && y <= port.height + below;
        }
        if (!urgent) return false;
        for (UIElement element : moved) {
            boolean show = element.skipsContents();
            Box box = element.box();
            if (!show) {
                element.rememberSize(box.contentBoxWidth(), box.contentBoxHeight());
            }
            element.skipContents(!show);
        }
        return !moved.isEmpty();
    }

    private static Box scroller(Box box) {
        Box at = box.host();
        while (at != null && at.host() != null && !at.isScrollContainer()) at = at.host();
        return at == null ? box.tree.root() : at;
    }

    /** Where {@code host}'s origin is in {@code port}'s view, in device pixels. */
    private static float[] within(Box host, Box port) {
        float x = 0f, y = 0f;
        for (Box at = host; at != null && at != port; at = at.host()) {
            x += at.x - at.scrollLeft() * at.zoom();
            y += at.y - at.scrollTop() * at.zoom();
        }
        return new float[] {x - port.scrollLeft() * port.zoom(), y - port.scrollTop() * port.zoom()};
    }

    /** {@code element}'s intrinsic size on one axis while its contents are left out, in CSS pixels. */
    static float intrinsic(UIElement element, boolean width) {
        return WebCompat.intrinsicSize(element.computedStyle(), width, element.rememberedSize(width));
    }
}
