package com.crystalgui.widget.overlay;

import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The whole of a text that is cut off, in a tooltip while the pointer rests on it: an {@code ellipsis} or a
 * {@code line-clamp}. Nothing asks for it; a {@link UIText} that is cut off is watched from then on.
 *
 * <pre>{@code
 * .title { white-space: nowrap; text-overflow: ellipsis; }   // hovering a cut title shows it whole
 * tooltip.overflow-tip { tooltip-delay: 1s; }                // the rest before it shows
 * }</pre>
 *
 * <p>Where a tooltip of the text's own, or of something around it, has something to say, that one speaks
 * instead.</p>
 */
public final class OverflowTips {

    /** On the tooltip this shows, which the sheet gives its delay. */
    public static final String TIP_CLASS = "overflow-tip";

    // Threads: guarded by itself. No value may reach its key strongly, or no document is ever let go
    private static final Map<UIDocument, OverflowTips> BY_DOCUMENT = new WeakHashMap<>();

    private final Map<UIText, Boolean> watched = new WeakHashMap<>();
    private Connection hook = Connection.DISCONNECTED;

    /** The text the pointer is on, and its tooltip while it may show one. */
    @Nullable
    private UIText under;
    @Nullable
    private Tooltip tip;

    private OverflowTips() {
    }

    /** Notes that {@code text} has been cut off. Cheap, and safe to call from a paint. */
    public static void watch(UIText text) {
        UIDocument document = text.document();
        if (document == null) return;
        OverflowTips tips;
        synchronized (BY_DOCUMENT) {
            tips = BY_DOCUMENT.computeIfAbsent(document, key -> new OverflowTips());
        }
        if (tips.watched.put(text, Boolean.TRUE) == null && !tips.hook.isConnected()) {
            tips.hook = document.scheduler().every(document, tips::follow);
        }
    }

    private void follow(float deltaSeconds, Connection self) {
        UIDocument document = under != null ? under.document() : null;
        for (UIText each : watched.keySet()) {
            if (document != null) break;
            document = each.document();
        }
        if (document == null) return;
        UIText now = textUnderPointer(document);
        if (now != under) {
            drop();
            under = now;
            if (now != null && now.isTruncated()) {
                tip = new Tooltip(now.getText());
                tip.addClass(TIP_CLASS);
                tip.showAfterDelay(now);
            }
        }
        // Asked every frame: the other tooltip joins the document only as the pointer arrives
        if (tip != null && (saidAlready(document, under) || !document.input().pointerMovedSincePress())) drop();
    }

    private void drop() {
        if (tip != null) tip.detach();
        tip = null;
    }

    @Nullable
    private UIText textUnderPointer(UIDocument document) {
        UIElement hit = document.input().dispatchedHover();
        if (hit == null) return null;
        ReadOnlyVec2f pointer = document.input().pointer();
        for (UIText text : new ArrayList<>(watched.keySet())) {
            if (text.document() != document || text.box() == null) continue;
            // The hit is what the pointer may reach: a text under something else is in neither's line of parents
            if (!within(text, hit) && !within(hit, text)) continue;
            if (text.containsSurfacePoint(pointer.x(), pointer.y()) && !inTooltip(text)) return text;
        }
        return null;
    }

    private boolean saidAlready(UIDocument document, @Nullable UIText text) {
        if (text == null) return false;
        ReadOnlyVec2f pointer = document.input().pointer();
        for (UIElement child : document.children()) {
            if (child instanceof Tooltip other && other != tip && other.saysAt(pointer.x(), pointer.y())
                    && within(text, other.attachedTo())) {
                return true;
            }
        }
        return false;
    }

    private static boolean within(@Nullable UIElement inner, @Nullable UIElement outer) {
        for (UIElement at = inner; at != null && outer != null; at = at.composedParent()) {
            if (at == outer) return true;
        }
        return false;
    }

    private static boolean inTooltip(UIElement element) {
        for (UIElement at = element; at != null; at = at.composedParent()) {
            if (at instanceof Tooltip) return true;
        }
        return false;
    }
}
