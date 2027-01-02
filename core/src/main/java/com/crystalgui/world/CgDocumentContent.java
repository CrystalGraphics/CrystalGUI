package com.crystalgui.world;

import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.widget.CgWidgetContent;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.viewport.CgUiViewport;

import javax.annotation.Nullable;

/**
 * A CrystalGUI document shown by a widget in the world, as it would look on a screen {@code cssWidth} pixels wide: CSS,
 * glass, animations and all. The picture's pixels only decide how sharp it is.
 *
 * <pre>{@code
 * UIDocument document = new UIDocument();
 * document.append(new ShopSign());                 // its stylesheets and theme installed as any document's
 * CgWidgetComponent sign = CgWidgetComponent.world(new CgDocumentContent(document, 960), placement)
 *         .pixels(1440)
 *         .backdrop(true);                         // for backdrop-filter to see the world
 * }</pre>
 *
 * <ul>
 *   <li>Build the tree first: from here on it is the viewport's, changed through {@link #execute}.</li>
 *   <li>Render thread. Removing the component closes it.</li>
 * </ul>
 */
public final class CgDocumentContent implements CgWidgetContent {

    private final UIDocument document;
    private final CgUiViewport viewport;
    private final CgUiViewport.Content content;
    private final int cssWidth;
    @Nullable
    private CgTexture backdrop;
    private int width, height;

    public CgDocumentContent(UIDocument document, int cssWidth) {
        this.document = document;
        this.cssWidth = cssWidth;
        viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "world widget");
        viewport.presenter().composites(false);
        content = CgUiViewport.Content.whole(document, paint -> {
            if (backdrop != null) {
                paint.canvas().box(0, 0, width, height).fill(backdrop).draw();
            }
        }, null);
    }

    /** Runs {@code change} on the document. */
    public void execute(Runnable change) {
        viewport.execute(change);
    }

    @Override
    @Nullable
    public CgTexture draw(CgStageFrame frame, int width, int height, @Nullable CgTexture behind) {
        this.width = width;
        this.height = height;
        backdrop = behind;
        float zoom = width / (float) cssWidth;
        viewport.run(() -> document.styles().setZoom(zoom, zoom));
        viewport.frame(frame, viewport.advance(), width, height, content);
        CgCanvasFrame shown = viewport.presenter().presented();
        return shown == null ? null : shown.picture();
    }

    @Override
    public boolean mouse(CgSystemInput.Mouse.Event event) {
        return viewport.consumeMouseEvent(event);
    }

    @Override
    public boolean key(CgSystemInput.Keyboard.Event event) {
        return viewport.consumeKeyboardEvent(event);
    }

    @Override
    public boolean composition(String text, int caret) {
        return viewport.consumeComposition(text, caret);
    }

    @Override
    public void placed(CgPlacement at) {
        document.soundsAt(at);
    }

    @Override
    public void close() {
        viewport.close();
    }
}
