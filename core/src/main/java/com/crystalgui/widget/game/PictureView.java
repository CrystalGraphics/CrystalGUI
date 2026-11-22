package com.crystalgui.widget.game;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * A picture another producer keeps drawing, over this element's box: something Minecraft draws
 * ({@code CgCustomPicture}, and the item, entity and block pictures as they land), or a kept layer. The base the game
 * widgets build on.
 *
 * <pre>{@code
 * CgCustomPicture radar = CgCustomPicture.of("mymod:radar")
 *         .refresh(CgPictureRefresh.REALTIME)
 *         .renderer(ctx -> RadarScreen.draw((GuiGraphics) ctx.gui(), ctx.width(), ctx.height()));
 * PictureView view = new PictureView(radar);
 * panel.append(view);                            // sized by its sheet: pictureview.radar { width: 128px; height: 128px }
 * view.picture(another);                         // shows another; null shows nothing
 * }</pre>
 *
 * <ul>
 *   <li>Asked for at its box's device size: the picture is drawn at that size, crisp at any scale.</li>
 *   <li>Repaints whenever the picture's version moves, so an animated picture animates inside a window that keeps its
 *       paint; while the paint is kept, it still tells the picture it is shown each frame, so a static one is never
 *       given back. A picture shown for the first time appears a frame later: Minecraft draws it at the next draw
 *       point.</li>
 *   <li>A picture that failed shows Minecraft's missing texture.</li>
 * </ul>
 */
public class PictureView extends UIElement {

    public static final Name NAME = Name.of("pictureview");

    @Nullable
    private CgPicture picture;
    /** The version the last paint showed, and the device size and scale it was asked at. */
    private long painted = Long.MIN_VALUE;
    private int paintedWidth, paintedHeight;
    private float paintedScale;

    public PictureView() {
        super(NAME);
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.animation().every(this, this::follow);
        });
    }

    public PictureView(@Nullable CgPicture picture) {
        this();
        this.picture = picture;
    }

    @Nullable
    public CgPicture picture() {
        return picture;
    }

    /** The picture's version its last paint showed; {@code Long.MIN_VALUE} before one. */
    public long paintedVersion() {
        return painted;
    }

    /** Shows {@code picture}; null shows nothing. */
    public PictureView picture(@Nullable CgPicture picture) {
        if (this.picture != picture) {
            this.picture = picture;
            painted = Long.MIN_VALUE;
            paintedWidth = 0;
            repaint();
        }
        return this;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        CgPicture p = picture;
        if (p == null || box.width() <= 0f || box.height() <= 0f) return;
        painted = p.version();
        CgCanvas canvas = ctx.canvas();
        paintedScale = canvas.deviceScale();
        paintedWidth = Math.max(1, Math.round(box.width() * paintedScale));
        paintedHeight = Math.max(1, Math.round(box.height() * paintedScale));
        canvas.picture(p, 0f, 0f, box.width(), box.height());
    }

    /** Every change to what it paints calls {@link #repaint}: a new picture, or the picture's version moving. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    // Each frame it is laid out: the picture asked for at the size last painted, so it stays shown while its paint is
    // kept; and painted again once it was drawn again. Hidden (no box), it lets the picture go
    private boolean follow(float deltaSeconds) {
        CgPicture p = picture;
        if (p == null || box() == null) return true;
        if (paintedWidth > 0) p.image(paintedWidth, paintedHeight, paintedScale);
        if (p.version() != painted) repaint();
        return true;
    }
}
