package com.crystalgui.world;

import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.world.placement.CgPlacement;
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
    private final PanelContent content;
    private final int cssWidth;
    /** The width its page is laid out at, the first picture's; 0 before one. */
    private int layoutWidth;
    private boolean relayouts;

    public CgDocumentContent(UIDocument document, int cssWidth) {
        this.document = document;
        this.cssWidth = cssWidth;
        viewport = CgUiViewport.open(document, CgUiViewport.Threading.INLINE, "world widget");
        viewport.presenter().composites(false);
        content = new PanelContent(CgUiViewport.Content.whole(document));
    }

    /**
     * Lays the page out again at each width its panel asks for, not once: for one holding a portal, whose application
     * draws its own picture for the room it is given, so stretching would lay it out in another.
     */
    public CgDocumentContent relayouts() {
        relayouts = true;
        return this;
    }

    /** Runs {@code change} on the document. */
    public void execute(Runnable change) {
        viewport.execute(change);
    }

    @Override
    @Nullable
    public CgTexture draw(CgStageFrame frame, int width, int height, @Nullable CgTexture backdrop) {
        layOut(width);
        giveBackWheel();
        return content.sized(width, height, layoutWidth, backdrop).show(viewport, frame);
    }

    @Override
    public boolean paint(CgStageFrame frame, CgCanvas canvas, int width, int height) {
        layOut(width);
        giveBackWheel();
        return content.sized(width, height, layoutWidth, null).paintOnto(viewport, frame, canvas);
    }

    /* A scroll nothing on the page used is the game's */
    private void giveBackWheel() {
        for (float notches; !Float.isNaN(notches = viewport.pollUnhandledWheel()); ) CgScreens.giveBackWheel(notches);
    }

    private void layOut(int width) {
        if (layoutWidth != 0 && !(relayouts && width != layoutWidth)) return;
        layoutWidth = width;
        float zoom = width / (float) cssWidth;
        viewport.run(() -> document.styles().setZoom(zoom, 1f));
    }

    @Override
    public CgInputSurface input() {
        return input;
    }

    private final CgInputSurface input = new CgInputSurface() {
        @Override
        public String describe() {
            return "document";
        }

        @Override
        public void pick(float x, float y, CgPick out) {
            out.here();
        }

        @Override
        public void pointer(CgSystemInput.Mouse.Event event, CgPointerSource source) {
            viewport.consumeMouseEvent(content.toPage(event));
        }

        @Override
        public void pointerLeft(CgPointerSource source) {
            viewport.consumeMouseEvent(new CgSystemInput.Mouse.Event(-1_000_000, -1_000_000, 0, 0, -1, false, 0f, -1L));
        }

        @Override
        public void cancel(CgPointerSource source) {
            viewport.execute(() -> document.input().cancelPointer());
        }

        @Override
        public void carriedOver(Object payload, float x, float y) {
            viewport.execute(() -> document.input().foreignDrag().move(payload, x * scale(), y * scale()));
        }

        @Override
        public void carriedOut() {
            viewport.execute(() -> document.input().foreignDrag().leave());
        }

        @Override
        public void carriedDrop(Object payload, float x, float y) {
            viewport.execute(() -> document.input().foreignDrag().drop(x * scale(), y * scale()));
        }

        @Override
        public boolean textInputArea(float[] out) {
            float[] area = viewport.readout(CgUiViewport.TEXT_INPUT_AREA);
            if (area == null) return false;
            for (int i = 0; i < 4; i++) out[i] = area[i] / scale();
            return true;
        }

        private float scale() {
            return content.toPageScale();
        }

        @Override
        public boolean key(CgSystemInput.Keyboard.Event event) {
            return viewport.consumeKeyboardEvent(event);
        }

        @Override
        public boolean composition(String text, int caret) {
            return viewport.consumeComposition(text, caret);
        }
    };

    @Override
    public void placed(CgPlacement at) {
        document.soundsAt(at);
    }

    @Override
    public void close() {
        viewport.close();
    }
}
