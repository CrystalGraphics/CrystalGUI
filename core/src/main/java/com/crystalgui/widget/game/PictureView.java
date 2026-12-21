package com.crystalgui.widget.game;

import javax.annotation.Nullable;
import com.crystalgui.core.signal.Connection;

import com.crystalgui.core.trace.UiTrace;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.Measurable;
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
 *   <li>A picture with a size of its own (a tooltip) sizes the view where its sheet leaves width and height
 *       {@code auto}, as an image does: {@code pictureview.tip { width: auto; height: auto }}.</li>
 *   <li>{@link #zoom} draws the picture's units larger in the same box, as crisp: a renderer drawing at fixed units
 *       fills a bigger view, and a tooltip sized by its picture grows with it.</li>
 *   <li>{@code stroke-*} and {@code picture-shadow} draw around the picture's own shape, as around an {@code overlay}
 *       picture: {@code pictureview { stroke-color: black; stroke-width: 1px; picture-shadow: 0 0 6px gold }}. Its
 *       silhouette is built on the GPU after the first frame that shows it, and again when the picture changes. In an
 *       {@code itemview} the picture is the {@code icon} part: strokes inherit into it, a shadow is set on it,
 *       {@code itemview::part(icon) { picture-shadow: 0 0 6px gold }}.</li>
 * </ul>
 */
public class PictureView extends UIElement implements Measurable {

    public static final Name NAME = Name.of("pictureview");

    @Nullable
    private CgPicture picture;
    /** The version the last paint showed, and the device size and scale it was asked at. */
    private long painted = Long.MIN_VALUE;
    private int paintedWidth, paintedHeight;
    /** Its last paint asked for the picture while it held nothing: {@link #waiting}. */
    private boolean paintedEmpty;
    private float paintedScale;
    /** The natural size the last measure answered: when the picture's moves, the view is measured again. */
    private float measuredWidth, measuredHeight;
    private float zoom = 1f;
    /** Its picture's strokes and shadows from CSS, made at its first paint. */
    @Nullable
    private CssEffects effects;

    public PictureView() {
        this(NAME);
    }

    /** A view under a tag of its own: a game widget built on this one ({@code entityview}, {@code blockview}). */
    protected PictureView(Name name) {
        super(name);
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, this::follow);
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

    /**
     * Each of the picture's units drawn {@code zoom} of this view's: Minecraft draws it that much larger, at that size.
     *
     * <pre>{@code
     * new PictureView(CgTooltipPicture.of(stack)).zoom(2f);   // a tooltip twice its own size, crisp
     * new PictureView(strip).zoom(1.5f);                      // a renderer drawing 16-unit items fills a bigger box
     * }</pre>
     */
    public PictureView zoom(float zoom) {
        if (zoom <= 0f) throw new IllegalArgumentException("zoom " + zoom);
        if (this.zoom != zoom) {
            this.zoom = zoom;
            painted = Long.MIN_VALUE;
            paintedWidth = 0;
            markTreeDirty();
            repaint();
        }
        return this;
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
    // Zoned for the performance pass: its cost and its allocation, per frame
    public void paintContent(CgUiPaintContext ctx, Box box) {
        long zone = CgTrace.begin(UiTrace.FRAME, "picture:paint");
        long mark = CgTrace.allocationBegin(UiTrace.FRAME);
        try {
            paintContentInside(ctx, box);
        } finally {
            CgTrace.allocationEnd(UiTrace.FRAME, "picture:paint", mark);
            CgTrace.end(zone);
        }
    }

    private void paintContentInside(CgUiPaintContext ctx, Box box) {
        CgPicture p = picture;
        if (p == null || box.width() <= 0f || box.height() <= 0f) return;
        painted = p.version();
        CgCanvas canvas = ctx.canvas();
        paintedScale = canvas.deviceScale() * zoom;
        paintedWidth = Math.max(1, Math.round(box.width() * paintedScale));
        paintedHeight = Math.max(1, Math.round(box.height() * paintedScale));
        int pending = canvas.picturesPending();
        long loading = canvas.incompleteDraws();
        CgEffect effect = effect();
        float w = box.width(), h = box.height();
        if (effect != null) canvas.pictureEffects(p, 0f, 0f, w, h, zoom, effect, WHITE, false);
        canvas.picture(p, 0f, 0f, w, h, zoom);
        if (effect != null) canvas.pictureEffects(p, 0f, 0f, w, h, zoom, effect, WHITE, true);
        paintedEmpty = canvas.picturesPending() > pending;
        if (canvas.incompleteDraws() != loading) repaint();   // its silhouette lands after this frame
    }

    private static final int WHITE = 0xFFFFFFFF;

    /** The picture's strokes and {@code picture-shadow}, or null for none (nearly every view). */
    @Nullable
    private CgEffect effect() {
        if (effects == null) effects = new CssEffects();
        return effects.pictureEffectOrNull(getStyle().getGeneralGroup(), computedStyle(), WHITE);
    }

    /** Its picture's strokes and shadows reach past the box by their reach. */
    @Override
    public InkOverflow inkOverflow() {
        CgEffect effect = effect();
        return effect == null ? InkOverflow.NONE : InkOverflow.uniform(effect.reach());
    }

    /**
     * Whether it shows nothing yet: laid out with no size (a picture sized by itself that has not measured, or whose
     * measure layout has not laid out), or last painted while its picture held nothing, a paint kept until the picture
     * moves. What a screen holding its first frame asks.
     */
    public boolean waiting() {
        Box laid = box();
        return picture != null && laid != null && (laid.width() <= 0f || laid.height() <= 0f || paintedEmpty);
    }

    /** The picture's natural size at the zoom; none (0) where it has none, and its sheet sizes it. */
    @Override
    public Size measure(Constraints constraints) {
        CgPicture p = picture;
        measuredWidth = p == null ? 0f : p.naturalWidth();
        measuredHeight = p == null ? 0f : p.naturalHeight();
        return new Size(measuredWidth * zoom, measuredHeight * zoom);
    }

    /** Every change to what it paints calls {@link #repaint}: a new picture, or the picture's version moving. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    // Each frame it is laid out: the picture asked for at the size last painted, so it stays shown while its paint is
    // kept; and painted again once it was drawn again. Hidden (no box), it lets the picture go
    // Zoned for the performance pass: its cost and its allocation, per frame
    private void follow(float deltaSeconds, Connection self) {
        long zone = CgTrace.begin(UiTrace.FRAME, "picture:follow");
        long mark = CgTrace.allocationBegin(UiTrace.FRAME);
        try {
            { if (!(followInside(deltaSeconds))) self.disconnect(); return; }
        } finally {
            CgTrace.allocationEnd(UiTrace.FRAME, "picture:follow", mark);
            CgTrace.end(zone);
        }
    }

    private boolean followInside(float deltaSeconds) {
        CgPicture p = picture;
        Box laid = box();
        if (p == null || laid == null) return true;
        if (paintedWidth > 0) p.image(paintedWidth, paintedHeight, paintedScale);
        // Sized by its picture and not measured yet: asked for all the same, so its producer measures it
        else if (laid.width() <= 0f || laid.height() <= 0f) p.image(1, 1, 1f);
        if (p.version() != painted) repaint();
        if (p.naturalWidth() != measuredWidth || p.naturalHeight() != measuredHeight) laid.markLayoutDirty();
        return true;
    }
}
