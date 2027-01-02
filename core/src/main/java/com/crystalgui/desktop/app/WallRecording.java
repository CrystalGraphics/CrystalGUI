package com.crystalgui.desktop.app;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPaintChunk;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/**
 * What one surface of an application shows on a wall: the drawing its document records, replayed by the portal in
 * place of its picture.
 *
 * <pre>{@code
 * // in the Surface.Owner, on the application's thread; the second argument tells what holds an older drawing
 * public boolean wantsRecording() { return wall.wanted(); }
 * public void recorded(CgPaintChunk drawn, float x, float y) { wall.recorded(drawn, x, y); }
 *
 * // in the portal, which has stood on a wall
 * if (wall.onWall(true)) app.execute(owner::repaint);
 * wall.replay(ctx, drawing -> ...);
 * }</pre>
 */
final class WallRecording {

    /* What was painted, never painted into again once published; the owner's corner in the chunk's units */
    record Drawing(CgPaintChunk chunk, float x, float y) {
    }

    private final UIElement owner;
    private final Runnable landed;
    private volatile boolean onWall, unrecordable;
    @Nullable
    private volatile Drawing drawing;

    WallRecording(UIElement owner, Runnable landed) {
        this.owner = owner;
        this.landed = landed;
    }

    /* The shell's or the render thread: answers whether it changed, which wants a repaint of the owner */
    boolean onWall(boolean on) {
        if (onWall == on) return false;
        unrecordable = false;
        drawing = null;
        onWall = on;
        return true;
    }

    /* Whether the owner's paint is to be recorded: the application's thread */
    boolean wanted() {
        return onWall && !unrecordable;
    }

    /* The application's thread */
    void recorded(CgPaintChunk drawn, float x, float y) {
        if (drawn.kept()) {
            drawing = new Drawing(drawn, x, y);
            // A recording that holds the last drawing, as a desktop's on a wall does, takes it again
            landed.run();
            // Posted: asked from inside the paint, a repaint is cleared by the pass asking
            UIDocument document = owner.document();
            if (drawn.stillChanging() && document != null) document.execute(owner::repaint);
            return;
        }
        CrystalGuiCore.LOGGER.warn("[cgui] an application is shown as a picture on a wall: its drawing cannot be kept ({})",
                drawn.refusal());
        unrecordable = true;
        drawing = null;
        owner.repaint();
    }

    /* The last drawing, or null before one lands */
    @Nullable
    Drawing drawing() {
        return drawing;
    }

    /*
     * Replays the last drawing with the application's device point (atX, atY) at this canvas's origin, s of them to a
     * unit here. False with nothing to replay; one that has gone stale is dropped and painted again.
     */
    boolean replay(CgUiPaintContext ctx, AppDocument app, float s, float atX, float atY) {
        Drawing last = drawing;
        if (last == null) return false;
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        canvas.scale(1f / s, 1f / s);
        canvas.translate(-atX, -atY);
        boolean drawn = canvas.replay(last.chunk());
        canvas.restore();
        if (!drawn) {
            if (drawing == last) drawing = null;
            app.execute(owner::repaint);
        }
        return drawn;
    }
}
