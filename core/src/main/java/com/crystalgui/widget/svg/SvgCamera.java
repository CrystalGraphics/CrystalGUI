package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.svg.SvgBounds;
import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.render.SvgPainter;
import com.crystalgui.ui.service.Input;
import com.crystalgui.ui.input.keymap.KeyStroke;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.widget.svg.SvgElement.Pointer;

/**
 * Which part of its drawing an {@link SvgElement} shows: its zoom, how far it has moved, its glides between two of them,
 * and the wheel and drags of a player who may move it. It writes {@link SvgDocument#view}.
 *
 * <p>A place is where the box's middle is, in the drawing's units, so it means the same whatever the box's size.</p>
 */
final class SvgCamera {

    /** How far a player can zoom in. */
    private static final float MOST = 8f;
    /** How much one notch of the wheel zooms, and how long that takes. */
    private static final float NOTCH = 1.25f, NOTCH_SECONDS = 0.14f;
    /** Room left round a shape that is zoomed to: this much of the box is the shape's. */
    private static final float FILLS = 0.85f;
    static final float GLIDE_SECONDS = 0.45f;
    /** Pixels a press moves before it is a drag. */
    private static final float DRAG_FROM = 4f;

    private final SvgElement svg;
    private final SvgDocument document;
    private float zoom = 1f, x, y;
    private float fromZoom = 1f, fromX, fromY, toZoom = 1f, toX, toY;
    private float gone = 1f, seconds = 1f;
    /** What to zoom to once there is a box to fit it in; null for nothing. */
    @Nullable
    private SvgBounds waiting;
    private boolean players;
    private final FrameScheduler.StoppingHook step = this::step;

    SvgCamera(SvgElement svg, SvgDocument document) {
        this.svg = svg;
        this.document = document;
    }

    float zoom() {
        return toZoom;
    }

    void zoom(float times) {
        if (!(times > 0f)) throw new IllegalArgumentException("a drawing's zoom is over 0: " + times);
        jump(times, toX, toY);
    }

    void pan(float dx, float dy) {
        jump(toZoom, toX + dx, toY + dy);
    }

    void showAll(float seconds) {
        waiting = null;
        glide(1f, 0f, 0f, seconds);
    }

    void showing(SvgBounds what, float seconds) {
        float[] fit = fit();
        if (fit == null) {
            waiting = what;
            return;
        }
        waiting = null;
        // A line has no width or no height, and only its length has to fit
        float across = what.width() > 0f ? fit[4] / (what.width() * fit[2]) : Float.MAX_VALUE;
        float down = what.height() > 0f ? fit[5] / (what.height() * fit[3]) : Float.MAX_VALUE;
        float times = Math.min(across, down) * FILLS;
        glide(times < Float.MAX_VALUE * 0.5f ? times : toZoom, what.middleX() - fit[6], what.middleY() - fit[7], seconds);
    }

    /** Joined a document: what was asked for before there was one goes on. */
    void connected() {
        if (waiting != null || gone < 1f) start();
    }

    private void start() {
        UIDocument ui = svg.document();
        if (ui != null) ui.scheduler().everyIfAbsent(svg, step);
    }

    private void jump(float zoom, float x, float y) {
        waiting = null;
        gone = 1f;
        toZoom = zoom;
        toX = x;
        toY = y;
        show(zoom, x, y);
    }

    private void glide(float zoom, float x, float y, float seconds) {
        if (!(seconds > 0f) || svg.box() == null) {
            jump(zoom, x, y);
            return;
        }
        fromZoom = this.zoom;
        fromX = this.x;
        fromY = this.y;
        toZoom = zoom;
        toX = x;
        toY = y;
        gone = 0f;
        this.seconds = seconds;
        start();
    }

    private void step(float delta, Connection self) {
        if (waiting != null) {
            if (svg.box() == null || !(svg.box().contentBoxWidth() > 0f)) return;
            showing(waiting, 0f);
        }
        if (gone < 1f) {
            gone = Math.min(1f, gone + delta / seconds);
            float t = gone < 1f ? (float) CgEasings.OUT_CUBIC.ease(gone) : 1f;
            // Equal times zoom by equal factors, and the middle moves with how much is shown, so a point that both ends
            // show in one place stays there all the way
            float now = (float) (fromZoom * Math.pow(toZoom / fromZoom, t));
            float wide = 1f / fromZoom, far = 1f / toZoom;
            float share = Math.abs(wide - far) < 1e-4f * wide ? t : (wide - 1f / now) / (wide - far);
            show(gone < 1f ? now : toZoom, fromX + (toX - fromX) * share, fromY + (toY - fromY) * share);
        }
        if (gone >= 1f && waiting == null) self.disconnect();
    }

    private void show(float zoom, float x, float y) {
        this.zoom = zoom;
        this.x = x;
        this.y = y;
        document.view(zoom, x, y);
    }

    /**
     * How all of the drawing fits its box: translation, scale, the box's size, and which place in the drawing the box's
     * middle shows; null with no box.
     */
    @Nullable
    private float[] fit() {
        Box box = svg.box();
        if (box == null || !(box.contentBoxWidth() > 0f) || !(box.contentBoxHeight() > 0f)) return null;
        float w = box.contentBoxWidth(), h = box.contentBoxHeight();
        float[] vb = document.viewBox();
        float[] f = vb == null ? new float[] {0f, 0f, 1f, 1f} : SvgPainter.fit(vb[0], vb[1], vb[2], vb[3], document.aspect(), 0f, 0f, w, h);
        return new float[] {f[0], f[1], f[2], f[3], w, h, (w / 2f - f[0]) / f[2], (h / 2f - f[1]) / f[3]};
    }

    // -- a player's

    private boolean wired;

    void players(boolean on) {
        players = on;
        if (!on || wired) return;
        wired = true;
        svg.events.getGroup(MouseEvent.Scroll.class).connect(event -> {
            if (!players) return;
            // Mod+wheel stays the drawing's at either end too, where a plain one scrolls the page
            if (wheel(event.getScroll(), svg.pointer()) || KeyStroke.hasMod(Input.modifiersNow())) {
                event.preventDefault();
                event.stopPropagation();
            }
        });
    }

    boolean players() {
        return players;
    }

    /** Zooms by a notch round the pointer; false at either end, where the page may scroll instead. */
    private boolean wheel(float notch, @Nullable Pointer at) {
        float[] fit = fit();
        if (fit == null || at == null || notch == 0f) return false;
        float to = Math.max(1f, Math.min(MOST, toZoom * (notch > 0f ? NOTCH : 1f / NOTCH)));
        if (Math.abs(to - toZoom) < 1e-4f) return false;
        // The place under the pointer stays under it
        float kept = zoom / to;
        float nx = at.x() - fit[6] - kept * (at.x() - x - fit[6]), ny = at.y() - fit[7] - kept * (at.y() - y - fit[7]);
        glide(to, inside(nx, fit, to, 0), inside(ny, fit, to, 1), NOTCH_SECONDS);
        return true;
    }

    /** Begins moving the drawing with the pointer, from a press on {@code pressed}. */
    void grab(MouseEvent.Down event, UIElement pressed) {
        float[] fit = fit();
        Pointer at = svg.pointer();
        if (fit == null || at == null || toZoom <= 1f) return;
        gone = 1f;
        toZoom = zoom;
        Drag.start(pressed, event.getPosition().x(), event.getPosition().y(), CgMouseCodes.LEFT_BUTTON, null, DRAG_FROM,
                (mx, my, sx, sy, dx, dy) -> {
                    Pointer now = svg.pointer();
                    // What was under the pointer goes back under it
                    if (now != null) {
                        jump(zoom, inside(x + at.x() - now.x(), fit, zoom, 0), inside(y + at.y() - now.y(), fit, zoom, 1));
                    }
                });
    }

    /** {@code to} kept so that the drawing's edge does not come inside the box's; its middle where it is smaller. */
    private float inside(float to, float[] fit, float zoom, int axis) {
        float[] vb = document.viewBox();
        float size = fit[4 + axis], start = vb == null ? 0f : vb[axis], length = vb == null ? size : vb[2 + axis];
        float half = size / fit[2 + axis] / zoom / 2f, middle = fit[6 + axis];
        if (half * 2f >= length) return start + length / 2f - middle;
        return Math.max(start + half, Math.min(start + length - half, middle + to)) - middle;
    }
}
