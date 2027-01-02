package com.crystalgui.world;

import com.crystalgraphics.input.CgSurfaceMapping;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.viewport.Readouts;

import javax.annotation.Nullable;

/**
 * A page as a panel in the world draws it: laid out once at one width, drawn at whatever width the panel asks for, over
 * the world behind it. A panel that nears gets more pixels with nothing restyled or laid out again.
 *
 * <pre>{@code
 * PanelContent page = new PanelContent(CgUiViewport.Content.whole(document));
 * ...                                                 // in CgWidgetContent.draw
 * page.sized(width, height, layoutWidth, backdrop);
 * return page.show(viewport, frame);
 * ...                                                 // in CgWidgetContent.mouse
 * return viewport.consumeMouseEvent(page.toPage(event));
 * }</pre>
 *
 * <ul>
 *   <li>Keep one instance: a new one each frame is recorded each frame.</li>
 *   <li>The viewport's presenter must not composite.</li>
 * </ul>
 */
public final class PanelContent implements CgUiViewport.Content {

    private final CgUiViewport.Content page;
    private int width = 1, height = 1, layoutWidth = 1;
    private float scale = 1f;
    @Nullable
    private CgTexture behind;

    public PanelContent(CgUiViewport.Content page) {
        this.page = page;
    }

    /**
     * This frame's picture: {@code width} by {@code height} pixels of a page laid out {@code layoutWidth} wide, with
     * {@code behind} under it for its glass to read, null for none.
     */
    public PanelContent sized(int width, int height, int layoutWidth, @Nullable CgTexture behind) {
        this.width = width;
        this.height = height;
        this.layoutWidth = layoutWidth;
        this.scale = width / (float) layoutWidth;
        this.behind = behind;
        return this;
    }

    /** Frames it in {@code viewport} and answers the picture, null before there is one. */
    @Nullable
    public CgTexture show(CgUiViewport viewport, CgStageFrame stage) {
        viewport.frame(stage, viewport.advance(), width, height, this);
        CgCanvasFrame shown = viewport.presenter().presented();
        return shown == null ? null : shown.picture();
    }

    /** As {@link #show}, straight onto {@code canvas} standing on the panel, over the world itself. */
    public boolean paintOnto(CgUiViewport viewport, CgStageFrame stage, CgCanvas canvas) {
        return viewport.paintOnto(stage, canvas, viewport.advance(), this, width, height);
    }

    /** {@code event}, from the picture's pixels to the page's. */
    public CgSystemInput.Mouse.Event toPage(CgSystemInput.Mouse.Event event) {
        if (scale == 1f) return event;
        return new CgSystemInput.Mouse.Event(Math.round(event.x() / scale), Math.round(event.y() / scale),
                Math.round(event.dx() / scale), Math.round(event.dy() / scale), event.button(), event.state(),
                event.wheelDelta(), event.millis());
    }

    /** What a drawn pixel of the panel is in the page's. */
    public float toPageScale() {
        return 1f / scale;
    }

    /** From the panel's drawn pixels to the page's, following its size. */
    public CgSurfaceMapping pageMapping() {
        return new CgSurfaceMapping() {
            @Override
            public boolean in(float x, float y, float[] out) {
                out[0] = x / scale;
                out[1] = y / scale;
                return true;
            }

            @Override
            public boolean out(float x, float y, float[] out) {
                out[0] = x * scale;
                out[1] = y * scale;
                return true;
            }
        };
    }

    @Override
    public boolean frame(float deltaSeconds, int width, int height) {
        return page.frame(deltaSeconds, layoutWidth, Math.max(1, Math.round(height / scale)));
    }

    @Override
    public long pictureVersion() {
        // Over the world it is recorded every frame: running a kept recording again did not refresh what its glass reads.
        // Without that an unchanged page is not recorded.
        return behind != null ? -1L : page.pictureVersion();
    }

    @Override
    public void paint(CgUiPaintContext ctx) {
        CgCanvas canvas = ctx.canvas();
        if (behind != null) canvas.box(0, 0, width, height).fill(behind).draw();
        canvas.save().scale(scale, scale);
        page.paint(ctx);
        canvas.restore();
    }

    @Override
    public boolean holds(CgUiPaintContext ctx) {
        return page.holds(ctx);
    }

    @Override
    public void readouts(Readouts out) {
        page.readouts(out);
    }

    @Override
    public void failed(Throwable cause) {
        page.failed(cause);
    }
}
