package com.crystalgui.desktop.app;

import com.crystalgui.widget.overlay.Dialog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.api.canvas.CgPaintChunk;
import com.crystalgui.render.Surface;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * The top layer of an application's document, drawn into a surface of its own: its menus, tooltips, dropdowns and
 * completion lists, which the shell shows above the window they belong to.
 *
 * <pre>{@code
 * document.useTopLayer(new PopupLayer());     // by the host, once, as the document is made
 * popover.show();                             // the application's own code: unchanged
 * }</pre>
 *
 * <p>A popup is laid out against the application's document, which is as large as the window it last took input in
 * ({@code AppDocument.windowWidth}), so what centres does so in that window, while an anchored popup flips and clamps
 * within the document's {@link UIDocument#popupBounds()} and may reach past it. The picture holds all of it, and the
 * shell's {@link PopupPortal} shows it where it was laid out. Nothing is surfaced while nothing is shown.</p>
 */
public final class PopupLayer extends UIElement implements Surface.Owner {

    /** What makes it a surface, while something is shown; installed with the document. */
    public static final String SHEET = "top-layer:state(showing) { will-change: transform; }";

    private static final String SHOWING_STATE = "showing";

    @Nullable
    private volatile Surface surface;
    /** Where the popups are, in the document's logical pixels as {x0, y0, x1, y1}; null when none. */
    @Nullable
    private volatile float[] occupied;
    /** One {x0, y0, x1, y1} per popup, in the same pixels as {@link #occupied}; empty when none. */
    private volatile float[][] shapes = NONE;
    private volatile List<Glass> glass = List.of();
    /** The elements in popups whose glass the shell draws. */
    private final List<UIElement> glazed = new ArrayList<>();
    private long seenRevision = -1L;
    @Nullable
    private volatile Runnable changed;

    private static final float[][] NONE = new float[0][];

    /**
     * A {@code backdrop-filter} of a popup or of something in one, for the shell to draw under the picture, which holds
     * nothing of the window behind the popup. In the document's logical pixels, with the popup's opacity as it fades. One
     * radius does for all its corners.
     */
    record Glass(float x0, float y0, float x1, float y1, CgBackdropFilter filter, float radius, float opacity) {
    }

    public PopupLayer() {
        super(UIDocument.TOP_LAYER);
    }

    /** Its picture as it last painted, or null while nothing is shown. Any thread: a frame draws it. */
    @Nullable
    public Surface picture() {
        Surface held = surface;
        return occupied != null && held != null && held.hasPicture() ? held : null;
    }

    /** The rectangle the popups cover, {x0, y0, x1, y1} in logical pixels of the application's document; null if none. */
    @Nullable
    public float[] occupied() {
        return occupied;
    }

    /**
     * The rectangle of each popup that takes the pointer, {x0, y0, x1, y1} in the document's logical pixels: what the
     * shell takes the pointer over, since the space between two popups is not theirs. A top-layer box with hit-testing
     * off (a carried stack on the pointer) is drawn and has none. Empty when none is shown.
     */
    public float[][] rectangles() {
        return shapes;
    }

    /** The glass under each popup, then under what it holds, in the order it is drawn: each reads the one before. */
    List<Glass> glass() {
        return glass;
    }

    /** What runs, on the application's thread, when the popups or their picture changed. */
    public void onChanged(@Nullable Runnable then) {
        this.changed = then;
    }

    /** The application's thread, after each commit of its document. */
    void committed() {
        Box box = box();
        boolean shown = box != null && !box.children().isEmpty();
        float[][] drawn = shown ? rectangles(box, false) : NONE;
        float[][] rects = shown ? rectangles(box, true) : NONE;
        float[] now = shown ? union(drawn) : null;
        if (shown != hasState(SHOWING_STATE)) {
            setState(SHOWING_STATE, shown);
        }
        long revision = box == null ? -1L : box.innerRevision();
        float[] before = occupied;
        float[][] shapesBefore = shapes;
        occupied = now;
        shapes = rects;
        List<Glass> glassBefore = glass;
        glass = shown ? glassOf(box, drawn) : glassOf(null, NONE);
        if (revision == seenRevision && sameBounds(before, now) && Arrays.deepEquals(shapesBefore, rects)
                && glassBefore.equals(glass)) return;
        seenRevision = revision;
        Runnable then = changed;
        if (then != null) then.run();
    }

    /** Each popup's rectangle; with {@code pointer}, only those hit-testing can land on. */
    private static float[][] rectangles(Box layer, boolean pointer) {
        // A box's world position is in device pixels and its size in its CSS pixels: the position is converted first.
        float scale = layer.zoom();
        List<Box> popups = layer.children();
        List<float[]> out = new ArrayList<>(popups.size());
        for (int i = 0; i < popups.size(); i++) {
            Box each = popups.get(i);
            // A BOX THE POINTER PASSES OVER TAKES NO PRESS IN THE SHELL: a carried stack follows the pointer, and a slot
            // over it rode under the pointer everywhere, taking every press from the windows beneath
            if (pointer && !each.hitTestable()) continue;
            float x = each.worldX() / scale, y = each.worldY() / scale;
            float own = each.zoom() / scale;   // a popup may have a zoom of its own
            out.add(new float[] {x, y, x + each.width() * own, y + each.height() * own});
        }
        return out.toArray(new float[0][]);
    }

    private List<Glass> glassOf(@Nullable Box layer, float[][] drawn) {
        List<Glass> out = new ArrayList<>();
        List<UIElement> now = new ArrayList<>();
        for (int i = 0; i < drawn.length; i++) {
            Box each = layer.children().get(i);
            CgBackdropFilter filter = each.node().computedStyle().get(StylePropertyRegistry.BACKDROP_FILTER);
            float opacity = each.opacity();
            if (filter != CgBackdropFilter.NONE) {
                out.add(glass(layer, each, drawn[i], filter, opacity));
                now.add(each.node());
                each.node().setBackdropBehind(true, under(layer, drawn, i, each.zoom() / layer.zoom()));
            }
            glassWithin(layer, each, drawn[i], opacity, out, now);
        }
        for (UIElement was : glazed) if (!now.contains(was)) was.setBackdropBehind(false);
        glazed.clear();
        glazed.addAll(now);
        return out;
    }

    /** The glass inside {@code box}, cut to {@code clip}: left in the picture, it would have nothing to filter. */
    private static void glassWithin(Box layer, Box box, float[] clip, float opacity, List<Glass> out,
                                    List<UIElement> now) {
        float scale = layer.zoom();
        for (Box child : box.children()) {
            ComputedStyle style = child.node().computedStyle();
            float x = child.worldX() / scale, y = child.worldY() / scale, own = child.zoom() / scale;
            float[] r = {x, y, x + child.width() * own, y + child.height() * own};
            float fade = opacity * child.opacity();
            CgBackdropFilter filter = style.get(StylePropertyRegistry.BACKDROP_FILTER);
            if (filter != CgBackdropFilter.NONE && style.get(StylePropertyRegistry.VISIBILITY) == Visibility.VISIBLE) {
                float[] shown = intersection(r, clip);
                if (shown != null) out.add(glass(layer, child, shown, filter, fade));
                now.add(child.node());
                child.node().setBackdropBehind(true);
            }
            float[] inner = child.clips() ? intersection(r, clip) : clip;
            if (inner != null) glassWithin(layer, child, inner, fade, out, now);
        }
    }

    private static Glass glass(Box layer, Box box, float[] r, CgBackdropFilter filter, float opacity) {
        float radius = box.node().computedStyle().get(BorderRadiusProperties.TOP_LEFT_X).resolve(box.width())
                * box.zoom() / layer.zoom();
        return new Glass(r[0], r[1], r[2], r[3], filter, radius, opacity);
    }

    @Nullable
    private static float[] intersection(float[] a, float[] b) {
        float x0 = Math.max(a[0], b[0]), y0 = Math.max(a[1], b[1]);
        float x1 = Math.min(a[2], b[2]), y1 = Math.min(a[3], b[3]);
        return x1 > x0 && y1 > y0 ? new float[] {x0, y0, x1, y1} : null;
    }

    /**
     * Where popup {@code i} is over popups shown before it, in its own pixels: there it filters them itself, as the
     * shell's glass is under the whole picture. Null where it is over none. A modal's backdrop is none: a popup
     * filtering that sheet would see nothing of the window through it, and show its fallback colour.
     */
    @Nullable
    private static float[][] under(Box layer, float[][] drawn, int i, float zoom) {
        float[] r = drawn[i];
        List<float[]> out = new ArrayList<>();
        for (int j = 0; j < i; j++) {
            if (layer.children().get(j).node() instanceof UIElement below && below.hasClass(Dialog.BACKDROP_CLASS)) continue;
            float x0 = Math.max(r[0], drawn[j][0]), y0 = Math.max(r[1], drawn[j][1]);
            float x1 = Math.min(r[2], drawn[j][2]), y1 = Math.min(r[3], drawn[j][3]);
            if (x1 > x0 && y1 > y0) {
                out.add(new float[] {(x0 - r[0]) / zoom, (y0 - r[1]) / zoom, (x1 - x0) / zoom, (y1 - y0) / zoom});
            }
        }
        return out.isEmpty() ? null : out.toArray(new float[0][]);
    }

    private static float[] union(float[][] rects) {
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (float[] r : rects) {
            x0 = Math.min(x0, r[0]);
            y0 = Math.min(y0, r[1]);
            x1 = Math.max(x1, r[2]);
            y1 = Math.max(y1, r[3]);
        }
        return new float[] {x0, y0, x1, y1};
    }

    private static boolean sameBounds(@Nullable float[] a, @Nullable float[] b) {
        if (a == null || b == null) return a == b;
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2] && a[3] == b[3];
    }

    /* Its drawing for a portal that stands on a wall */
    final WallRecording wall = new WallRecording(this, () -> {
        Runnable then = this.changed;
        if (then != null) then.run();
    });

    @Override
    public boolean wantsRecording() {
        return wall.wanted();
    }

    @Override
    public void recorded(CgPaintChunk drawn, float x, float y) {
        wall.recorded(drawn, x, y);
    }

    @Override
    public void surface(Surface surface) {
        this.surface = surface;
    }

    /** Not kept: the picture is freed once nothing is shown. */
    @Override
    public boolean keepsSurface() {
        return false;
    }

    /** A popup may reach past the application's window: its picture is wherever the popups are. */
    @Override
    public boolean picturesInk() {
        return true;
    }

    /** The shell shows nothing but this picture. */
    @Override
    public boolean shownAsPicture() {
        return true;
    }
}
