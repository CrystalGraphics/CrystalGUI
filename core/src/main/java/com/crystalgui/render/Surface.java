package com.crystalgui.render;

import com.crystalgraphics.variable.CgVar;
import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.render.graph.CgGraphTexture;
import com.crystalgui.core.trace.UiTrace;

import javax.annotation.Nullable;
import com.crystalgraphics.api.canvas.CgPaintChunk;

import org.joml.Matrix3fc;

/**
 * A box the compositor moves, drawn into a picture kept across frames: a {@link CgKeptLayer} walked when the box's
 * key changes and composited as it is otherwise, so a move or a fade is the node's value. DWM's redirection surface; a
 * window is the box it is for.
 *
 * <pre>{@code
 * Surface surface = ctx.surface(window, x0, y0, x1, y1);        // null: paint into the target as any box
 * try (CgKeptLayer.Walk walk = surface.walk(ctx, box, box.innerRevision(), epoch, stacking, x0, y0, x1, y1)) {
 *     if (walk.draws()) ... paint the box and its subtree at rest ...
 * }                                                              // composited here
 * }</pre>
 *
 * <p>Held by the paint context that made it, which forgets it when nothing asks for it for a while, unless what it
 * is for is an {@link Owner} that keeps it. Null is the answer inside a copy drawn elsewhere
 * ({@link CgUiPaintContext#withoutRetention}).</p>
 *
 * <p><b>Its picture</b> is what a thumbnail, a preview or the switcher draws ({@link #drawPicture}): the window's border
 * box as it last painted, a minimised one included.</p>
 */
public final class Surface {

    private static final CgVar.Bool DAMAGE = CgVar.bool("crystalgui.paint.damage", true, CgVar.DEV,
            "Executes only what changed in a surface walked again. Off: the whole surface executes.");

    /**
     * What a surface is keyed by, told of it each time it is drawn, and asked whether to keep it while nothing paints
     * it: a minimised window, whose preview still shows its picture.
     *
     * <pre>{@code
     * class WindowFrame extends UIElement implements Surface.Owner {
     *     public void surface(Surface surface) { this.surface = surface; }
     *     public boolean keepsSurface() { return state == WindowState.HIDDEN; }
     * }
     * }</pre>
     */
    public interface Owner {
        /** The surface just drawn or composited for it. */
        void surface(Surface surface);

        /** Whether to keep its surface while it is not drawn: false lets it go after a few seconds unasked for. */
        boolean keepsSurface();

        /**
         * Whether something needs its picture now. A box with glass in it is drawn straight into the frame, so only
         * while this is true is it also drawn into a surface, where its glass has only the box behind it. Nothing
         * asks where {@link #shownAsPicture}.
         */
        default boolean wantsPicture() {
            return false;
        }

        /**
         * Whether its picture is all that is ever shown of it, so it is drawn into its surface whatever is in it:
         * glass there filters what the picture holds. False: glass takes it off its surface, into the frame, where
         * what is behind it is. A window's contents and an application's popups, which another document shows.
         */
        default boolean shownAsPicture() {
            return false;
        }

        /**
         * Whether its drawing is wanted as a portable paint chunk rather than a picture: it is shown where a picture
         * would be soft, such as on a wall. Its box then paints into the chunk given to {@link #recorded}, and no
         * surface.
         */
        default boolean wantsRecording() {
            return false;
        }

        /**
         * The chunk its box painted, with the box's corner at {@code (x, y)} in the chunk's units. Not
         * {@code kept()} where it could not be: {@code refusal()} says why.
         */
        default void recorded(CgPaintChunk drawn, float x, float y) {
        }

        /** Whether it is painted into its surface and composited nowhere: a minimised window while a preview shows it. */
        default boolean pictureOnly() {
            return false;
        }

        /**
         * Whether its picture is always shown over a background of its own, so glass over nothing in it stays
         * see-through. False: glass there is its filter's {@code fallback()}.
         */
        default boolean seeThrough() {
            return false;
        }

        /**
         * Whether its picture is everything it painted, what lies outside its border box included, rather than the
         * border box alone: an application's popups, which may reach past the application's window.
         * {@link Surface#pictureLeft} then says where the picture starts.
         */
        default boolean picturesInk() {
            return false;
        }

        /**
         * The largest width in device pixels its surface will need, or 0 for no promise. A new surface is made this
         * wide at once, so growing toward it never remakes the texture mid-animation.
         */
        default int reserveWidth() {
            return 0;
        }

        /** @see #reserveWidth */
        default int reserveHeight() {
            return 0;
        }
    }

    final CgKeptLayer layer = new CgKeptLayer();

    /** The frame it was last asked for, for forgetting. */
    long lastFrame;

    /** What its picture was drawn for: the box, its inner revision, its place in its node, the epochs. */
    private Object box;
    private long revision = -1L, epoch, stacking;
    private float x0, y0, x1, y1;
    /** Where the last walk's picture landed, in the node's device pixels. */
    private int pictureX, pictureY;
    /** Its box paints what the tree cannot see change: walked again next frame. */
    private boolean walkAgain;
    /** What the kept layer is walked at: moved whenever the key above changes. */
    private long walked;

    /**
     * Where the box lies in one picture: its border box in the picture's pixels, top-down, its size in its own units,
     * and where the picture's corner is from the box's.
     *
     * @param replaces the texture shown before that picture: still the one shown while the layer holds it back
     * @param last     what was shown before it
     */
    private record Pictured(float x0, float y0, float x1, float y1, float width, float height, float left, float top,
                            @Nullable CgGraphTexture replaces, @Nullable Pictured last) {
    }

    private static final Pictured NOTHING = new Pictured(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, null, null);

    /** The last walk's, shown or held back. Another thread draws the picture. */
    private volatile Pictured drawn = NOTHING;

    /** The shown picture's: a layer keeps its picture while the next one's text is still generating. */
    private Pictured shown() {
        Pictured latest = drawn;
        return latest.last != null && layer.texture() == latest.replaces ? latest.last : latest;
    }

    Surface() {
    }

    /**
     * Walks it over {@code (x0, y0)-(x1, y1)} in the canvas's units now, composited when the walk closes: drawn when
     * anything of its key changed (the box, its inner revision, its place, the replay and stacking epochs), held
     * otherwise. A box tree passes its subtree's ink in the node's device pixels, under the identity transform.
     */
    public CgKeptLayer.Walk walk(CgUiPaintContext ctx, Object box, long revision, long epoch, long stacking, float x0,
                                 float y0, float x1, float y1) {
        key(box, revision, epoch, stacking, x0, y0, x1, y1);
        CgKeptLayer.Walk walk = ctx.canvas().kept(layer, x0, y0, x1 - x0, y1 - y0, walked);
        pictureX = walk.x();
        pictureY = walk.y();
        CgTrace.add(UiTrace.FRAME, walk.draws() ? "surfaces-painted" : "surfaces-kept", 1);
        if (walk.draws() && !DAMAGE.get()) walk.damage(x0, y0, x1 - x0, y1 - y0);
        return walk;
    }

    /**
     * As {@link #walk(CgUiPaintContext, Object, long, long, long, float, float, float, float)}, for a box seen in
     * perspective: the rect is in the box's own units and {@code placement} says where it shows. Turning the box holds
     * its picture. Null where none of it can show.
     */
    @Nullable
    public CgKeptLayer.Walk walk(CgUiPaintContext ctx, Object box, long revision, long epoch, long stacking, float x0,
                                 float y0, float x1, float y1, Matrix3fc placement) {
        key(box, revision, epoch, stacking, x0, y0, x1, y1);
        CgKeptLayer.Walk walk = ctx.canvas().kept(layer, x0, y0, x1 - x0, y1 - y0, placement, walked);
        if (walk != null) CgTrace.add(UiTrace.FRAME, walk.draws() ? "planes-painted" : "planes-kept", 1);
        return walk;
    }

    /** Moves {@link #walked} when anything of the key changed. */
    private void key(Object box, long revision, long epoch, long stacking, float x0, float y0, float x1, float y1) {
        boolean holds = !walkAgain && this.box == box && this.revision == revision && this.epoch == epoch
                && this.stacking == stacking && this.x0 == x0 && this.y0 == y0 && this.x1 == x1 && this.y1 == y1;
        if (!holds) {
            CgTrace.add(UiTrace.FRAME, missed(box, revision, epoch, stacking, x0, y0, x1, y1), 1);
            walked++;
            walkAgain = false;
            this.box = box;
            this.revision = revision;
            this.epoch = epoch;
            this.stacking = stacking;
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
        }
    }

    /**
     * Its whole picture where its last walk put it, under the canvas's transform now: a turned box's composite, its
     * walk composited nowhere.
     */
    public void composite(CgUiPaintContext ctx) {
        if (!layer.hasPicture()) return;
        ctx.canvas().picture(layer, pictureX, pictureY, layer.pictureWidth(), layer.pictureHeight());
    }

    /** Why a walk could not hold the picture, as a trace counter's name. */
    private String missed(Object box, long revision, long epoch, long stacking, float x0, float y0, float x1, float y1) {
        if (this.revision == -1L) return "surface-miss-new";
        if (this.box != box) return "surface-miss-box";
        if (walkAgain) return "surface-miss-dynamic";
        if (this.revision != revision) return "surface-miss-revision";
        if (this.x0 != x0 || this.y0 != y0 || this.x1 != x1 || this.y1 != y1) return "surface-miss-region";
        if (this.epoch != epoch) return "surface-miss-epoch";
        return "surface-miss-stacking";
    }

    /**
     * Where the box's border box lies in the picture, {@code x0, y0, x1, y1} in its device pixels from its top-left,
     * and its size in the box's own units: what {@link #drawPicture} draws once the walk's picture is shown. Set within
     * each walk that draws, after {@link #picturedFrom}.
     */
    public void pictured(float x0, float y0, float x1, float y1, float width, float height) {
        Pictured was = shown();
        // One back at most: what was shown needs nothing older
        Pictured last = was.last == null ? was : new Pictured(was.x0, was.y0, was.x1, was.y1, was.width, was.height,
                was.left, was.top, null, null);
        drawn = new Pictured(x0, y0, x1, y1, width, height, fromLeft, fromTop, layer.texture(), last);
    }

    /**
     * Notices a surface's picture changing, for an element that draws it: drawn again, or a held one landing, neither
     * of which that element's box sees.
     *
     * <pre>{@code
     * private final Surface.Watch shown = new Surface.Watch();
     * // each frame, then paintsDynamically() can answer false
     * if (shown.changed(window.surface())) repaint();
     * }</pre>
     */
    public static final class Watch {
        private Surface surface;
        private Pictured drawn;
        private CgGraphTexture texture;

        /** Whether {@code now} shows anything other than at the last call. */
        public boolean changed(@Nullable Surface now) {
            Pictured drawnNow = now == null ? null : now.drawn;
            CgGraphTexture textureNow = now == null ? null : now.layer.texture();
            if (now == surface && drawnNow == drawn && textureNow == texture) return false;
            surface = now;
            drawn = drawnNow;
            texture = textureNow;
            return true;
        }
    }

    /** Whether it holds a picture to draw: drawn at least once, and not freed. */
    public boolean hasPicture() {
        Pictured at = shown();
        return layer.hasPicture() && at.x1 > at.x0 && at.y1 > at.y0;
    }

    private float fromLeft, fromTop;

    /** Where the picture's corner is from the box's: set within each walk that draws, before {@link #pictured}. */
    public void picturedFrom(float left, float top) {
        fromLeft = left;
        fromTop = top;
    }

    /** Where the picture's corner is from the box's, in device pixels: 0 unless {@link Owner#picturesInk}. */
    public float pictureLeft() {
        return shown().left;
    }

    /** @see #pictureLeft */
    public float pictureTop() {
        return shown().top;
    }

    /** The box's width when its picture was drawn, in its own units: what a thumbnail fits to. */
    public float pictureWidth() {
        return shown().width;
    }

    /** @see #pictureWidth */
    public float pictureHeight() {
        return shown().height;
    }

    /**
     * The box's picture in device pixels: its size on screen whatever the scale is now. A host showing it in units of
     * its own divides this by its scale, so a picture drawn at an older zoom shows at its true size until the next lands.
     */
    public float pictureDeviceWidth() {
        Pictured at = shown();
        return at.x1 - at.x0;
    }

    /** @see #pictureDeviceWidth */
    public float pictureDeviceHeight() {
        Pictured at = shown();
        return at.y1 - at.y0;
    }

    /**
     * Draws the box's picture (its border box, without what it paints past it) into {@code (x, y, width, height)} on
     * the context's canvas. Nothing when it has none.
     *
     * <pre>{@code
     * Surface surface = window.surface();
     * if (surface != null) surface.drawPicture(ctx, 0f, 0f, box.width(), box.height());
     * }</pre>
     */
    public void drawPicture(CgUiPaintContext ctx, float x, float y, float width, float height) {
        if (!hasPicture()) return;
        Pictured at = shown();
        ctx.canvas().picture(layer, at.x0, at.y0, at.x1 - at.x0, at.y1 - at.y0, x, y, width, height);
    }

    /**
     * Draws the box's picture as {@link #drawPicture} does, filtered down to the rect's device size first: each pixel
     * the average of the texels it covers, where one bilinear tap of a picture four or five times larger flickers.
     *
     * <pre>{@code
     * surface.drawThumbnail(ctx, x, y, w, h);
     * if (surface.thumbnailStale()) element.repaint();   // it trails the picture: asked again soon
     * }</pre>
     *
     * <ul>
     *   <li>The filtered copy is kept and filtered again about every 100 ms while the picture changes.</li>
     *   <li>A picture under one and a half times the size asked for, or smaller on either axis, draws as
     *       {@link #drawPicture} does.</li>
     * </ul>
     */
    public void drawThumbnail(CgUiPaintContext ctx, float x, float y, float width, float height) {
        if (!hasPicture()) return;
        Pictured at = shown();
        ctx.canvas().thumbnail(layer, at.x0, at.y0, at.x1 - at.x0, at.y1 - at.y0, x, y, width, height);
    }

    /** Whether the kept thumbnail trails the picture, so its owner asks to be painted again. */
    public boolean thumbnailStale() {
        return layer.thumbnailStale();
    }

    /**
     * Walks it again next frame whatever its key says: a box that paints dynamically, which no revision tracks. Text
     * still generating needs none of this: its kept layer shows only complete pictures and walks again by itself.
     */
    public void walkAgain() {
        walkAgain = true;
    }

    /** Forgets what it holds: the next walk draws it whole. */
    public void invalidate() {
        revision = -1L;
        layer.invalidate();
    }
}
