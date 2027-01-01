package com.crystalgui.render.image;

import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.material.CgMaterialInterface;
import com.crystalgraphics.api.material.CgMaterialInstance;
import com.crystalgraphics.api.material.CgMaterial;
import java.util.WeakHashMap;
import java.util.Collections;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nullable;

import com.crystalgraphics.material.CgMaterialProxy;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgCanvasBox;
import com.crystalgraphics.api.canvas.CgCanvasLayer;
import com.crystalgraphics.api.canvas.CgPictureField;
import com.crystalgraphics.api.canvas.CgPictureFields;
import com.crystalgraphics.api.canvas.CgVectorTiles;
import com.crystalgraphics.gpu.resource.CgTexture2DArray;
import com.crystalgraphics.text.render.CgTextMaterials;
import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.api.paint.brush.CgNineSlice;
import com.crystalgraphics.api.paint.brush.CgSpriteSheet;
import com.crystalgraphics.api.paint.brush.CgTiling;
import com.crystalgraphics.api.paint.pattern.CgGrid;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.asset.kind.CgLookKinds;
import com.crystalgraphics.asset.load.CgAssetRef;
import com.crystalgraphics.asset.load.CgVfxAssets;
import com.crystalgraphics.asset.tree.CgAssetException;
import com.crystalgraphics.gpu.resource.CgTexture2D;
import com.crystalgraphics.gpu.resource.CgTextureManager;
import com.crystalgraphics.gpu.resource.CgTextureSettings;
import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.storage.web.CgDataUrl;
import com.crystalgui.render.texture.asset.SystemIcons;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.border.image.BorderImageRepeat;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.style.theme.ResolvedTheme;

/**
 * Draws a {@link CgUiImage} on a paint context's canvas: the one place a style's image becomes draws. One per painter
 * (a box tree's, a widget's), on its document's paint thread. Describe the draw, then {@link Draw#draw draw} it, in one
 * expression: the builder is this painter's scratch, reset by the next call.
 *
 * <pre>{@code
 * CgUiImagePainter images = new CgUiImagePainter();
 * images.image(ctx, icon, x, y, 16, 16).color(textColor).draw();                       // an icon in the text's colour
 * images.image(ctx, background, 0, 0, w, h).color(tint).radii(corners)
 *       .border(1, 1, 1, 1, edge, edge, edge, edge).draw();                            // shaped into the box
 * images.fill(ctx, 0xFF203040, 0, 0, w, h).radii(corners).draw();                      // a background colour
 * images.fit(icon, x, y, w, h, DrawableFit.CONTAIN, align, out);                       // where a sized image lands
 * }</pre>
 *
 * <ul>
 *   <li>{@code color} tints a fill, a gradient and a picture, and is the {@code currentColor} of an icon, a mark and a
 *       painter. White by default.</li>
 *   <li>{@code pictureTint} multiplies an icon's or a picture's own colours ({@code overlay-tint}). White by
 *       default.</li>
 *   <li>{@code rendering} is {@code image-rendering}, for picture files: {@code AUTO} by default, sharp pixels
 *       enlarged, filtered smaller.</li>
 *   <li>{@code radii} and {@code border} shape a fill, a gradient, a grid or a picture into the box; an icon, a mark
 *       and a painter draw unclipped, the border drawn over them.</li>
 * </ul>
 */
public final class CgUiImagePainter {

    /** How a picture's silhouette is read: from the texels or mipmapped, as it draws. */
    private static final CgTextureSettings FIELD_PIXELS = CgTextureSettings.PLAIN.withSampler(CgSampler.NEAREST_CLAMP);
    private static final CgTextureSettings FIELD_SMOOTH =
            CgTextureSettings.PLAIN.withMips(true).withSampler(CgSampler.TRILINEAR_CLAMP);
    /** The largest still read on the paint thread, so a GUI texture is there on its first frame: 1024 x 1024. */
    private static final long STILL_NOW = 1 << 20;
    /** Above this device size an SVG is artwork, not a UI icon: it is not fitted to the pixel grid. */
    private static final float SNAP_MAX_DEVICE_PX = 128f;
    private static final int WHITE = 0xFFFFFFFF;

    /** Resolved resources, shared by every painter: a value resolves once. Threads: concurrent. */
    private static final Map<CgUiImage.Picture, Picture> PICTURES = new ConcurrentHashMap<>();
    /** One handle a path, whatever pictures cut it; released by {@link #forgetResources}. */
    private static final Map<String, CgImage> IMAGES = new ConcurrentHashMap<>();
    private static final Map<CgUiImage.Sheet, CgBrush> SHEETS = new ConcurrentHashMap<>();
    /** One a path, replaced when the file is saved over. Threads: concurrent. */
    private static final Map<String, Thumb> THUMBNAILS = new ConcurrentHashMap<>();
    /** Weak, so a set of arguments no style holds any more is forgotten: a value brings neither its key nor itself. */
    private static final Map<CgUiImage.Material, MaterialBrush> MATERIALS =
            Collections.synchronizedMap(new WeakHashMap<>());
    /** Those of {@link #MATERIALS} that failed. Threads: concurrent. */
    private static final Set<MaterialBrush> FAILED = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger materialGeneration = new AtomicInteger();
    /** {@link CgSpriteSheet#generation} when {@link #SHEETS} was filled. */
    private static volatile int sheetGeneration = CgSpriteSheet.generation();
    /** Each icon as the dark themes draw it, and as the light ones do: both can be in one frame. */
    private static final Map<CgUiImage.Icon, Icon> DARK_ICONS = new ConcurrentHashMap<>();
    private static final Map<CgUiImage.Icon, Icon> LIGHT_ICONS = new ConcurrentHashMap<>();
    /** This painter's grids as paints; the cascade holds few. */
    private final Map<CgUiImage.Grid, CgGrid> grids = new HashMap<>();

    private final Draw draw = new Draw();

    private FileIconTheme.Variant variant = FileIconTheme.Variant.DARK;

    /**
     * Draws and measures every image from here on as {@code theme} does, which chooses the drawing of an icon that has
     * a light one and a dark one.
     */
    public void in(ResolvedTheme theme) {
        variant = FileIconTheme.Variant.in(theme);
    }

    /**
     * Forgets every resolved picture, sheet entry and icon: their textures die with the graphics context, and the next
     * draw resolves them again from the texture manager. {@code CgUiRenderer.contextDestroyed} calls it.
     */
    public static void forgetResources() {
        PICTURES.clear();
        MATERIALS.clear();
        FAILED.clear();
        MOVERS.clear();
        MaterialArguments.forget();
        IMAGES.values().removeIf(image -> {
            image.release();
            return true;
        });
        THUMBNAILS.values().removeIf(thumb -> {
            thumb.image.release();
            return true;
        });
        SHEETS.clear();
        MARKED.clear();
        DARK_ICONS.clear();
        LIGHT_ICONS.clear();
    }

    // ── Drawing ───────────────────────────────────────────────────────────────

    /** What {@link #loadState} says of an image; a later one is worse. */
    public enum LoadState {
        READY, LOADING, FAILED
    }

    /**
     * Whether {@code image} is still on its way or never coming: what a widget shows a spinner or a broken mark from.
     * A CSS image that fails draws nothing, as in a browser, so showing that it did is the widget's.
     *
     * <pre>{@code
     * CgUiImage avatar = CgUiImage.Picture.of("https://example.com/avatar.webp");
     * card.generalStyle(g -> g.background(avatar));
     * document.scheduler().every(card, seconds -> {
     *     spinner.setVisible(CgUiImagePainter.loadState(avatar) == CgUiImagePainter.LoadState.LOADING);
     * });
     * }</pre>
     *
     * <ul>
     *   <li>It starts nothing: a web picture nothing has drawn or measured yet answers {@code LOADING}.</li>
     *   <li>Layers, a cross-fade and an {@code image-set()} answer the worst of what is drawn of them.</li>
     * </ul>
     */
    public static LoadState loadState(CgUiImage image) {
        return switch (image) {
            case CgUiImage.Picture p -> {
                Picture r = PICTURES.get(p);
                if (r == null) yield CgWebUrl.is(p.path()) ? LoadState.LOADING : LoadState.READY;
                if (r.image.error() != null) yield LoadState.FAILED;
                yield r.image.fetching() ? LoadState.LOADING : LoadState.READY;
            }
            case CgUiImage.Icon i when !i.named() && (CgWebUrl.is(i.source()) || CgDataUrl.is(i.source())) ->
                    SvgPicture.loading(i.source()) ? LoadState.LOADING
                            : SvgPicture.of(i.source()) == null ? LoadState.FAILED : LoadState.READY;
            case CgUiImage.Layers l -> {
                LoadState worst = LoadState.READY;
                for (CgUiImage layer : l.layers()) worst = worse(worst, loadState(layer));
                yield worst;
            }
            case CgUiImage.Tiled t when CgTextMaterials.vector(t.source().path()) ->
                    loadState(new CgUiImage.Icon(t.source().path(), false, WHITE, false, 0f, null));
            case CgUiImage.Tiled t -> loadState(t.source());
            case CgUiImage.CrossFade f -> worse(loadState(f.from()), loadState(f.to()));
            case CgUiImage.Change c -> worse(loadState(c.from()), loadState(c.to()));
            case CgUiImage.ImageSet s -> {
                LoadState worst = LoadState.READY;
                for (CgUiImage.ImageSet.Option option : s.options()) {
                    // An option for another scale is never resolved, and is not waited for
                    CgUiImage drawn = marked(option);
                    if (!(drawn instanceof CgUiImage.Picture p) || PICTURES.containsKey(p)) {
                        worst = worse(worst, loadState(drawn));
                    }
                }
                yield worst;
            }
            default -> LoadState.READY;
        };
    }

    private static LoadState worse(LoadState a, LoadState b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    /**
     * The option of {@code set} drawn at {@code deviceScale}, its corners and tiles divided by the option's resolution.
     * Draw this; ask the set itself for its natural size.
     */
    public static CgUiImage chosen(CgUiImage.ImageSet set, float deviceScale) {
        return marked(set.pick(deviceScale));
    }

    /** Each option as it is drawn, so a draw makes nothing. */
    private static final Map<CgUiImage.ImageSet.Option, CgUiImage> MARKED = new ConcurrentHashMap<>();

    private static CgUiImage marked(CgUiImage.ImageSet.Option option) {
        if (option.resolution() == 1f) return option.image();
        return MARKED.computeIfAbsent(option, o -> marked(o.image(), o.resolution()));
    }

    private static CgUiImage marked(CgUiImage image, float resolution) {
        return switch (image) {
            // A stretched picture has nothing the mark sizes
            case CgUiImage.Picture p when p.slices() != null || p.hollow() || p.repeatX() != CgUiImage.Repeat.STRETCH
                    || p.repeatY() != CgUiImage.Repeat.STRETCH -> p.sliceScale(p.sliceScale() / resolution);
            case CgUiImage.Sheet s -> new CgUiImage.Sheet(s.sheet(), s.element(), s.sliceScale() / resolution);
            case CgUiImage.CrossFade f -> new CgUiImage.CrossFade(marked(f.from(), resolution),
                    marked(f.to(), resolution), f.t());
            case CgUiImage.Change c -> new CgUiImage.Change(marked(c.from(), resolution), marked(c.to(), resolution),
                    c.t(), c.via());
            case CgUiImage.Layers l -> new CgUiImage.Layers(l.layers().stream().map(i -> marked(i, resolution)).toList());
            default -> image;
        };
    }

    /** A draw of {@code image} into the box at {@code (x, y)}: describe it, then {@link Draw#draw}. */
    public Draw image(CgUiPaintContext ctx, CgUiImage image, float x, float y, float width, float height) {
        return draw.reset(ctx, image, 0, x, y, width, height);
    }

    /** A flat colour into the box, shaped as an image is: a {@code background-color} with no image. */
    public Draw fill(CgUiPaintContext ctx, int argb, float x, float y, float width, float height) {
        return draw.reset(ctx, null, argb, x, y, width, height);
    }

    /** One draw being described: {@link #image} or {@link #fill} hands it out, {@link #draw} draws it. */
    public final class Draw {
        private CgUiPaintContext ctx;
        @Nullable
        private CgUiImage image;
        private int fill, color, pictureTint, ink;
        private ImageRendering rendering;
        private float x, y, width, height;
        @Nullable
        private CgCornerRadii radii;
        private final Border border = new Border();

        private Draw() {
        }

        private Draw reset(CgUiPaintContext ctx, @Nullable CgUiImage image, int fill, float x, float y, float width,
                           float height) {
            this.ctx = ctx;
            this.image = image;
            this.fill = fill;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            color = pictureTint = WHITE;
            ink = 0;
            rendering = ImageRendering.AUTO;
            radii = null;
            border.clear();
            return this;
        }

        /** The tint and {@code currentColor}: the element's {@code color} for an icon or a mark. */
        public Draw color(int argb) {
            color = argb;
            return this;
        }

        /**
         * {@code currentColor} for the images that follow it, each part of a list or a cross-fade asked by itself, the
         * rest keeping {@link #color}. 0, the default, leaves them all on {@code color}.
         */
        public Draw ink(int argb) {
            ink = argb;
            return this;
        }

        /** Multiplies an icon's or a picture's own colours: {@code overlay-tint}. */
        public Draw pictureTint(int argb) {
            pictureTint = argb;
            return this;
        }

        /** How a picture file is scaled: the element's {@code image-rendering}. */
        public Draw rendering(ImageRendering rendering) {
            this.rendering = rendering;
            return this;
        }

        /** Rounds the box's corners; null for square. */
        public Draw radii(@Nullable CgCornerRadii radii) {
            this.radii = radii;
            return this;
        }

        /** Each side's border width and colour, drawn over the image; its middle is transparent in the top colour. */
        public Draw border(float left, float top, float right, float bottom, int leftColor, int topColor,
                           int rightColor, int bottomColor) {
            border.set(left, top, right, bottom, leftColor, topColor, rightColor, bottomColor);
            return this;
        }

        /** Draws it on the context's canvas. Nothing for an empty box. */
        public void draw() {
            Border edge = border.active() ? border : null;
            if (image == null) paintFill(ctx, fill, x, y, width, height, radii, edge);
            else {
                CgUiImagePainter.this.ink = ink;
                paint(ctx, image, x, y, width, height, color, pictureTint, rendering, radii, edge);
                CgUiImagePainter.this.ink = 0;
            }
        }
    }

    /** A box's border: each side's width and colour, the top's being the colour its transparent middle takes. */
    private static final class Border {
        float left, top, right, bottom;
        int leftColor, topColor, rightColor, bottomColor;

        void set(float l, float t, float r, float b, int lc, int tc, int rc, int bc) {
            left = l;
            top = t;
            right = r;
            bottom = b;
            leftColor = lc;
            topColor = tc;
            rightColor = rc;
            bottomColor = bc;
        }

        void clear() {
            left = top = right = bottom = 0f;
        }

        boolean active() {
            return left > 0f || top > 0f || right > 0f || bottom > 0f;
        }
    }

    /** {@link Draw#ink} of the draw being painted. */
    private int ink;

    /** Whether {@code image} is drawn by drawing other images. */
    private static boolean composite(CgUiImage image) {
        return image instanceof CgUiImage.Layers || image instanceof CgUiImage.CrossFade
                || image instanceof CgUiImage.Change || image instanceof CgUiImage.ImageSet;
    }

    private void paintFill(CgUiPaintContext ctx, int argb, float x, float y, float width, float height,
                           @Nullable CgCornerRadii radii, @Nullable Border border) {
        if (width <= 0f || height <= 0f) return;
        CgCanvas canvas = ctx.canvas();
        if (radii == null && border == null) canvas.fill(x, y, width, height, argb);
        else shape(canvas.box(x, y, width, height).fill(argb), radii, border).draw();
    }

    private void paint(CgUiPaintContext ctx, CgUiImage image, float x, float y, float width, float height, int color,
                       int pictureTint, ImageRendering rendering, @Nullable CgCornerRadii radii, @Nullable Border border) {
        if (width <= 0f || height <= 0f) return;
        CgCanvas canvas = ctx.canvas();
        if (ink != 0 && !composite(image) && image.followsColor()) color = ink;
        switch (image) {
            case CgUiImage.None none -> borderOnly(canvas, x, y, width, height, radii, border);
            case CgUiImage.Color c -> {
                if (radii == null && border == null) canvas.fill(x, y, width, height, CgColor.multiplyArgb(c.argb(), color));
                else shape(canvas.box(x, y, width, height).tint(color).fill(c.argb()), radii, border).draw();
            }
            case CgUiImage.Paint p -> shape(canvas.box(x, y, width, height).tint(color).fill(p.paint()), radii, border)
                    .draw();
            case CgUiImage.Gradient g -> {
                if ((color >>> 24) == 0) return;
                shape(canvas.box(x, y, width, height).fill(g.paint(width, height)).tint(color), radii, border).draw();
            }
            case CgUiImage.Grid g -> {
                if ((color >>> 24) == 0 || (g.argb() >>> 24) == 0 || g.lineWidth() <= 0f) {
                    borderOnly(canvas, x, y, width, height, radii, border);
                    return;
                }
                CgGrid grid = grids.computeIfAbsent(g, k -> CgGrid.lines(k.argb()).cell(k.cellX(), k.cellY())
                        .width(k.lineWidth()));
                shape(canvas.box(x, y, width, height).fill(grid).tint(color), radii, border).draw();
            }
            case CgUiImage.Picture p -> picture(canvas, p, rendering, x, y, width, height,
                    CgColor.multiplyArgb(CgColor.multiplyArgb(p.tint(), color), pictureTint), radii, border);
            case CgUiImage.Thumbnail t -> {
                if (!thumbnail(canvas, t, x, y, width, height, color, pictureTint, radii)) {
                    paint(ctx, t.otherwise(), x, y, width, height, color, pictureTint, rendering, radii, border);
                } else {
                    borderOnly(canvas, x, y, width, height, radii, border);
                }
            }
            case CgUiImage.Tiled t -> {
                tiled(canvas, t, rendering, x, y, width, height,
                        CgColor.multiplyArgb(color, pictureTint), radii);
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.Sheet s -> {
                CgBrush brush = sheet(s);
                if (brush == null) return;
                shape(canvas.box(x, y, width, height).tint(CgColor.multiplyArgb(color, pictureTint)).fill(brush), radii,
                        border).draw();
            }
            case CgUiImage.Icon i -> {
                if (SystemIcons.is(i.source())) systemIcon(ctx, i, x, y, width, height, color, pictureTint);
                else icon(ctx, i, x, y, width, height, color, pictureTint);
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.Mark m -> {
                canvas.save().pixelSnap(canvas.pixelSnap() && snapsVectors(ctx));
                m.mark().paint(canvas, x, y, width, height, color);
                canvas.restore();
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.Painted p -> {
                canvas.save().translate(x, y);
                try {
                    p.painter().paint(canvas, width, height, color, new PaintInput(p.arguments(), ctx.paintingElement()));
                } finally {
                    canvas.restore();
                }
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.CrossFade f -> {
                if (MaterialArguments.id(f) == null
                        || !moving(canvas, f, x, y, width, height,
                        CgColor.multiplyArgb(ink != 0 && f.followsColor() ? ink : color, pictureTint), radii)) {
                    crossFade(ctx, f, x, y, width, height, color, pictureTint, rendering, radii);
                }
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.Change c -> {
                CgMaterialInterface via = changing(canvas, c);
                if (via == null) {
                    crossFade(ctx, c.faded(), x, y, width, height, color, pictureTint, rendering, radii);
                } else {
                    try (CgCanvasLayer change = canvas.layer(x, y, width, height).transition(via, c.t())) {
                        paint(ctx, c.from(), x, y, width, height, color, pictureTint, rendering, radii, null);
                        change.next();
                        paint(ctx, c.to(), x, y, width, height, color, pictureTint, rendering, radii, null);
                    }
                }
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.Layers l -> {
                // The first is on top: drawn last
                for (int i = l.layers().size() - 1; i >= 0; i--) {
                    paint(ctx, l.layers().get(i), x, y, width, height, color, pictureTint, rendering, radii, null);
                }
                borderOnly(canvas, x, y, width, height, radii, border);
            }
            case CgUiImage.ImageSet s -> paint(ctx, chosen(s, canvas.deviceScale()), x, y, width, height, color,
                    pictureTint, rendering, radii, border);
            case CgUiImage.Material m -> {
                if (!MATERIALS.containsKey(m) && MaterialArguments.changesOften(m)
                        && moving(canvas, m, x, y, width, height, CgColor.multiplyArgb(color, pictureTint), radii)) {
                    borderOnly(canvas, x, y, width, height, radii, border);
                    break;
                }
                CgBrush brush = material(m);
                if (brush != null) {
                    // The border apart: a material shades everything its box draws, and the border keeps its colour
                    shape(canvas.box(x, y, width, height).tint(CgColor.multiplyArgb(color, pictureTint)).fill(brush),
                            radii, null).draw();
                } else if (!materialFailed(m)) {
                    canvas.loading();
                }
                borderOnly(canvas, x, y, width, height, radii, border);
            }
        }
    }

    // ── Border images ─────────────────────────────────────────────────────────

    /**
     * CSS {@code border-image}, and ours, a sliced {@code outline-image}: {@code image} cut and laid over the area by
     * {@code grid}, whose
     * {@link BorderImageGrid#cut} and {@link BorderImageGrid#over} this calls.
     *
     * <pre>{@code
     * images.borderImage(ctx, source, slice, widths, repeat,
     *         -out, -out, width + 2 * out, height + 2 * out, border.left, border.top, border.right, border.bottom,
     *         color, ImageRendering.AUTO, radii, () -> drawTheOrdinaryBorder());
     * }</pre>
     *
     * <ul>
     *   <li>{@code none} and an image that cannot be read run {@code ordinary}, the border-style border, as in CSS.</li>
     *   <li>While it loads nothing is drawn: neither it nor the ordinary border.</li>
     *   <li>An image with no size of its own (a gradient) is as large as the border image area.</li>
     *   <li>A cross-fade or a material change fades between each side's finished border, each sliced by its own size,
     *       so a side that is {@code none} fades into the ordinary one.</li>
     *   <li>{@code radii}, the curves of the border image area, bend the border round them ({@link CgFilter#bend}); null
     *       for square. Past CSS, which leaves a border image square. {@code ordinary} rounds itself.</li>
     * </ul>
     */
    public void borderImage(CgUiPaintContext ctx, CgUiImage image, BorderImageSlice slice, BorderImageSides widths,
                            BorderImageRepeat repeat, float x, float y, float width, float height, float borderLeft,
                            float borderTop, float borderRight, float borderBottom, int color,
                            ImageRendering rendering, @Nullable CgCornerRadii radii, Runnable ordinary) {
        if (image == CgUiImage.NONE) {
            ordinary.run();
            return;
        }
        if (!(width > 0f && height > 0f)) return;
        CgCanvas canvas = ctx.canvas();
        // A material() pair of one id mixes in one draw, below
        if (image instanceof CgUiImage.CrossFade f && MaterialArguments.id(f) == null) {
            try (CgCanvasLayer both = canvas.layer(x, y, width, height)) {
                try (CgCanvasLayer from = canvas.layer(x, y, width, height).opacity(1f - f.t())) {
                    borderImage(ctx, f.from(), slice, widths, repeat, x, y, width, height, borderLeft, borderTop,
                            borderRight, borderBottom, color, rendering, radii, ordinary);
                }
                try (CgCanvasLayer to = canvas.layer(x, y, width, height).opacity(f.t()).blend(CgBlendMode.PLUS)) {
                    borderImage(ctx, f.to(), slice, widths, repeat, x, y, width, height, borderLeft, borderTop,
                            borderRight, borderBottom, color, rendering, radii, ordinary);
                }
            }
            return;
        }
        if (image instanceof CgUiImage.Change c) {
            CgMaterialInterface via = changing(canvas, c);
            if (via == null) {
                borderImage(ctx, c.faded(), slice, widths, repeat, x, y, width, height, borderLeft, borderTop,
                        borderRight, borderBottom, color, rendering, radii, ordinary);
                return;
            }
            try (CgCanvasLayer change = canvas.layer(x, y, width, height).transition(via, c.t())) {
                borderImage(ctx, c.from(), slice, widths, repeat, x, y, width, height, borderLeft, borderTop,
                        borderRight, borderBottom, color, rendering, radii, ordinary);
                change.next();
                borderImage(ctx, c.to(), slice, widths, repeat, x, y, width, height, borderLeft, borderTop,
                        borderRight, borderBottom, color, rendering, radii, ordinary);
            }
            return;
        }
        // An image-set's natural size is in logical pixels: the chosen file's over its resolution
        float density = 1f;
        if (image instanceof CgUiImage.ImageSet s) {
            CgUiImage.ImageSet.Option option = s.pick(canvas.deviceScale());
            image = option.image();
            density = option.resolution();
        }
        CgBrush brush = null;
        Picture cut = null;
        int cutTint = WHITE;
        // The brush's source pixels per natural unit
        float kx = 1f, ky = 1f;
        float imageWidth, imageHeight;
        if (image instanceof CgUiImage.Picture p) {
            Picture r = resolve(p);
            if (r.image.error() != null) {
                ordinary.run();
                return;
            }
            if (!r.laid()) {
                canvas.loading();
                return;
            }
            cut = r;
            cutTint = CgColor.multiplyArgb(p.tint(), color);
            imageWidth = r.width / density;
            imageHeight = r.height / density;
            kx = r.fileW / imageWidth;
            ky = r.fileH / imageHeight;
        } else if (image instanceof CgUiImage.Sheet s) {
            brush = sheet(s);
            if (brush == null || !brush.hasRegion()) {
                ordinary.run();
                return;
            }
            if (color != WHITE) brush = brush.tint(CgColor.multiplyArgb(brush.tint(), color));
            imageWidth = brush.regionWidth() / density;
            imageHeight = brush.regionHeight() / density;
            kx = ky = density;
        } else {
            float w = intrinsicWidth(image), h = intrinsicHeight(image);
            imageWidth = w > 0f ? w / density : width;
            imageHeight = h > 0f ? h / density : height;
        }
        borderGrid.cut(slice, widths, repeat, imageWidth, imageHeight)
                .over(x, y, width, height, borderLeft, borderTop, borderRight, borderBottom);
        // Laid square, then bent: the widths are the grid's, read before anything else cuts with it
        try (CgCanvasLayer bent = radii == null || radii.isNone() ? null : canvas.layer(x, y, width, height).filter(
                CgFilter.bend(radii.fitted(width, height), borderGrid.topWidth(), borderGrid.rightWidth(),
                        borderGrid.bottomWidth(), borderGrid.leftWidth()))) {
            if (cut != null) {
                brush = cut.cut(rendering.filter());
                if (cutTint != WHITE) brush = brush.tint(cutTint);
            }
            if (brush != null) {
                float sx = kx, sy = ky;
                canvas.pieces(brush, x, y, width, height, sink -> borderGrid.pieces((dx, dy, dw, dh, u, v, uw, vh) ->
                        sink.piece(dx, dy, dw, dh, u * sx, v * sy, uw * sx, vh * sy)));
                return;
            }
            // Anything else is drawn whole, scaled so its piece lands on the rect, and clipped to it
            float wholeWidth = imageWidth, wholeHeight = imageHeight;
            CgUiImage source = image;
            borderGrid.pieces((dx, dy, dw, dh, u, v, uw, vh) -> {
                canvas.save();
                try {
                    canvas.clip(dx, dy, dw, dh);
                    canvas.translate(dx - u * dw / uw, dy - v * dh / vh).scale(dw / uw, dh / vh);
                    paint(ctx, source, 0f, 0f, wholeWidth, wholeHeight, color, WHITE, rendering, null, null);
                } finally {
                    canvas.restore();
                }
            });
        }
    }

    private final BorderImageGrid borderGrid = new BorderImageGrid();

    /**
     * The material {@code change} goes through now, or null to cross-fade it: still loading, which counts as an
     * incomplete draw on {@code canvas}, or failed.
     */
    @Nullable
    public static CgMaterialInterface changing(CgCanvas canvas, CgUiImage.Change change) {
        CgMaterialDefinition definition = materialDefinition(change.via());
        if (definition != null) return CgMaterial.of(definition);
        if (!materialFailed(change.via())) canvas.loading();
        return null;
    }

    /**
     * CSS's {@code cross-fade()}: {@code from} at {@code 1 - t} and {@code to} at {@code t}, added in a layer of their
     * own (Chromium's {@code CrossfadeGeneratedImage}, {@code plus-lighter}), so two opaque images mid-fade stay opaque
     * and the backdrop never shows through. The border is the caller's, drawn once.
     */
    private void crossFade(CgUiPaintContext ctx, CgUiImage.CrossFade f, float x, float y, float width, float height,
                           int color, int pictureTint, ImageRendering rendering, @Nullable CgCornerRadii radii) {
        CgCanvas canvas = ctx.canvas();
        try (CgCanvasLayer both = canvas.layer(x, y, width, height)) {
            try (CgCanvasLayer from = canvas.layer(x, y, width, height).opacity(1f - f.t())) {
                paint(ctx, f.from(), x, y, width, height, color, pictureTint, rendering, radii, null);
            }
            try (CgCanvasLayer to = canvas.layer(x, y, width, height).opacity(f.t()).blend(CgBlendMode.PLUS)) {
                paint(ctx, f.to(), x, y, width, height, color, pictureTint, rendering, radii, null);
            }
        }
    }

    /**
     * {@code image} as one paint a {@code mask} can read the alpha of over its whole area: a picture file or a sheet
     * entry that is stretched. Null for any other image, which a mask draws instead: one cut into pieces leaves parts of
     * the area undrawn, and those must hide. One whose header is not read yet answers a brush drawing nothing, which
     * hides what it masks until it loads, as a browser does.
     *
     * <pre>{@code
     * if (!images.failed(image)) {
     *     CgBrush brush = images.maskBrush(image, ImageRendering.SMOOTH);
     *     if (brush != null) layer.mask(brush);   // else draw the image into a MASK layer
     * }
     * }</pre>
     */
    @Nullable
    public CgBrush maskBrush(CgUiImage image, ImageRendering rendering) {
        if (image instanceof CgUiImage.Picture p) {
            Picture r = resolve(p);
            if (!r.laid()) return CgBrush.image(r.image);
            if (r.pieces) return null;
            CgBrush brush = r.brush(rendering.filter());
            return p.tint() == WHITE ? brush : brush.tint(p.tint());
        }
        if (image instanceof CgUiImage.Sheet s) {
            CgBrush brush = sheet(s);
            if (brush == null || brush.tiling() != CgTiling.STRETCH) return null;
            CgNineSlice n = brush.nineSlice();
            return n == null || n.fill() && n.left() == 0 && n.top() == 0 && n.right() == 0 && n.bottom() == 0 ? brush : null;
        }
        return null;
    }

    /** Whether {@code image} is one file, sheet entry, icon or material that cannot be read: as a mask, nothing shows. */
    public boolean failed(CgUiImage image) {
        return switch (image) {
            case CgUiImage.Picture p -> resolve(p).image.error() != null;
            case CgUiImage.Tiled t when CgTextMaterials.vector(t.source().path()) ->
                    SvgPicture.of(t.source().path()) == null && !SvgPicture.loading(t.source().path());
            case CgUiImage.Tiled t -> failed(t.source());
            case CgUiImage.Sheet s -> sheet(s) == null;
            case CgUiImage.Icon i -> !SystemIcons.is(i.source()) && iconDocument(i) == null && !(!i.named() && SvgPicture.loading(i.source()));
            case CgUiImage.Material m -> materialFailed(m);
            default -> false;
        };
    }

    /**
     * A still picture file's own texture, loaded at its first use; null for an animation, a {@code data:} URL or a file
     * that is not there. What draws any picture is {@link #maskBrush}'s brush.
     */
    @Nullable
    public CgTexture2D texture(CgUiImage.Picture picture) {
        return still(resolve(picture), picture, FIELD_PIXELS);
    }

    @Nullable
    private static CgTexture2D still(Picture resolved, CgUiImage.Picture picture, CgTextureSettings settings) {
        if (resolved.image.error() != null || resolved.image.count() != 1 || CgDataUrl.is(picture.path())) return null;
        CgTexture2D texture = CgTextureManager.get().getOrCreate(picture.path(), settings);
        return texture.isMissing() ? null : texture;
    }

    /** A sprite sheet entry's texture, or null when the sheet or the entry is missing. */
    @Nullable
    public CgTexture texture(CgUiImage.Sheet sheet) {
        CgBrush brush = sheet(sheet);
        return brush == null ? null : brush.texture();
    }

    private static CgCanvasBox shape(CgCanvasBox box, @Nullable CgCornerRadii radii, @Nullable Border border) {
        if (radii != null) box.radii(radii);
        if (border != null) {
            box.border(border.top, border.right, border.bottom, border.left, border.topColor, border.rightColor,
                    border.bottomColor, border.leftColor);
        }
        return box;
    }

    /** The border alone, over what is drawn: its middle transparent in its own colour, so its edge has no dark fringe. */
    private static void borderOnly(CgCanvas canvas, float x, float y, float w, float h, @Nullable CgCornerRadii radii,
                                   @Nullable Border border) {
        if (border == null) return;
        shape(canvas.box(x, y, w, h).fill(border.topColor & 0x00FFFFFF), radii, border).draw();
    }

    // ── Pictures ──────────────────────────────────────────────────────────────

    /**
     * A picture's image and how it is laid into a box. The region and slices are in the file's pixels, so they wait for
     * its header; a file saved over at another size is laid again.
     */
    private static final class Picture {
        final CgUiImage.Picture source;
        final CgImage image;
        /** The size the layout below was made for; -1 before one. */
        private int forWidth = -1, forHeight = -1;
        /** The region's size in the units {@code refW} names: its natural size. */
        float width, height;
        boolean sliced;
        /** Drawn as pieces, from the whole file: nine-sliced, tiled or hollow. */
        private boolean pieces;
        /** The region in the file's own pixels: what its silhouette's field is cut from. */
        int fileX, fileY, fileW, fileH;
        /** Its brush, and the region alone, with no slices or tiling, for a border image to cut its own pieces from. */
        private CgBrush whole, region;
        /** Each as {@link CgSampler.Filter} reads it, made at its first draw. */
        private final CgBrush[] drawn = new CgBrush[CgSampler.Filter.values().length];
        private final CgBrush[] cuts = new CgBrush[drawn.length];

        Picture(CgUiImage.Picture source, CgImage image) {
            this.source = source;
            this.image = image;
        }

        /** The brushes a {@code pattern()} last drew with, by their counts of tiles; the oldest is replaced. */
        private final CgBrush[] tiled = new CgBrush[4];
        private final CgSampler.Filter[] tiledFilter = new CgSampler.Filter[4];
        private int nextTiled;

        /** The whole file wrapped {@code across} by {@code down} times. */
        synchronized CgBrush tiles(int across, int down, CgSampler.Filter filter) {
            int w = across * image.width(), h = down * image.height();
            for (int i = 0; i < tiled.length; i++) {
                CgBrush b = tiled[i];
                if (b != null && tiledFilter[i] == filter && b.regionWidth() == w && b.regionHeight() == h) return b;
            }
            CgBrush made = CgBrush.image(image).region(0, 0, w, h)
                    .sampler(switch (filter) {
                        case NEAREST -> CgSampler.NEAREST_WRAP;
                        case CRISP -> CgSampler.CRISP_WRAP;
                        case BILINEAR, TRILINEAR -> CgSampler.BILINEAR_WRAP;
                    });
            tiled[nextTiled] = made;
            tiledFilter[nextTiled] = filter;
            nextTiled = (nextTiled + 1) % tiled.length;
            return made;
        }

        /** Whether it can be laid: false while its header is unread. */
        synchronized boolean laid() {
            int w = image.width(), h = image.height();
            if (w <= 0) return false;
            if (w != forWidth || h != forHeight) lay(w, h);
            return true;
        }

        /** Its brush, or null while its header is unread. */
        @Nullable
        synchronized CgBrush brush(CgSampler.Filter filter) {
            return laid() ? as(filter, whole, drawn) : null;
        }

        /** {@link #region}'s brush; its header has been read. */
        synchronized CgBrush cut(CgSampler.Filter filter) {
            return as(filter, region, cuts);
        }

        private static CgBrush as(CgSampler.Filter filter, CgBrush brush, CgBrush[] made) {
            CgBrush b = made[filter.ordinal()];
            if (b == null) {
                made[filter.ordinal()] = b = brush.sampler(switch (filter) {
                    case NEAREST -> CgSampler.NEAREST_CLAMP;
                    case CRISP -> CgSampler.CRISP_CLAMP;
                    case BILINEAR, TRILINEAR -> CgSampler.BILINEAR_CLAMP;
                });
            }
            return b;
        }

        private void lay(int textureWidth, int textureHeight) {
            CgUiImage.Picture p = source;
            float refW = p.refW() > 0 ? p.refW() : textureWidth, refH = p.refH() > 0 ? p.refH() : textureHeight;
            // A region names both sides or neither
            boolean cropped = p.w() > 0 && p.h() > 0;
            float rx = p.x(), ry = p.y(), rw = cropped ? p.w() : refW, rh = cropped ? p.h() : refH;
            width = rw;
            height = rh;
            CgUiImage.Picture.Slices s = p.slices();
            sliced = s != null && (s.left() > 0 || s.top() > 0 || s.right() > 0 || s.bottom() > 0);
            // The region and slices are in the reference size's pixels; the brush is in the file's own
            float kx = textureWidth / refW, ky = textureHeight / refH;
            CgNineSlice slice = new CgNineSlice(s == null ? 0 : Math.round(s.left() * kx),
                    s == null ? 0 : Math.round(s.top() * ky), s == null ? 0 : Math.round(s.right() * kx),
                    s == null ? 0 : Math.round(s.bottom() * ky), !p.hollow(), p.sliceScale() / kx);
            CgTiling tiling = tiling(p.repeatX(), p.repeatY());
            fileX = Math.round(rx * kx);
            fileY = Math.round(ry * ky);
            fileW = Math.max(1, Math.round(rw * kx));
            fileH = Math.max(1, Math.round(rh * ky));
            CgBrush brush = CgBrush.image(image);
            if (cropped) brush = brush.region(fileX, fileY, fileW, fileH);
            region = brush;
            // A nine-slice brush draws as pieces and decodes whole, so a plain stretched picture takes none
            pieces = sliced || p.hollow() || tiling != CgTiling.STRETCH;
            if (pieces) brush = brush.nineSlice(slice).tiling(tiling).edges(tiling);
            whole = brush;
            Arrays.fill(drawn, null);
            Arrays.fill(cuts, null);
            forWidth = textureWidth;
            forHeight = textureHeight;
        }
    }

    /** The one tiling naming both axes' repeats; a pair none names takes the horizontal mode both ways. */
    private static CgTiling tiling(CgUiImage.Repeat x, CgUiImage.Repeat y) {
        if (x == y) {
            return switch (x) {
                case STRETCH -> CgTiling.STRETCH;
                case REPEAT -> CgTiling.REPEAT;
                case ROUND -> CgTiling.ROUND;
                case SPACE -> CgTiling.SPACE;
            };
        }
        if (x == CgUiImage.Repeat.REPEAT && y == CgUiImage.Repeat.STRETCH) return CgTiling.REPEAT_X;
        if (x == CgUiImage.Repeat.STRETCH && y == CgUiImage.Repeat.REPEAT) return CgTiling.REPEAT_Y;
        return tiling(x, x);
    }

    /** Draws {@code t}'s picture; false while there is none to draw yet. */
    private static boolean thumbnail(CgCanvas canvas, CgUiImage.Thumbnail t, float x, float y, float w, float h,
                                     int color, int tint, @Nullable CgCornerRadii radii) {
        if (CgTextMaterials.vector(t.path())) {
            SvgPicture svg = SvgPicture.of(t.path());
            if (svg == null) {
                if (SvgPicture.loading(t.path())) canvas.loading();
                return false;
            }
            canvas.image(CgBrush.svg(svg).color(color).tint(tint), x, y, w, h);
            return true;
        }
        Thumb thumb = THUMBNAILS.get(t.path());
        if (thumb == null || thumb.modified < t.modified()) {
            // Released first: a handle still held would answer with the old file
            if (thumb != null) thumb.image.release();
            thumb = new Thumb(CgImages.of(t.path()), t.modified());
            THUMBNAILS.put(t.path(), thumb);
        }
        CgImage image = thumb.image;
        int wide = image.width(), tall = image.height();
        if (wide <= 0 || tall <= 0) {
            if (image.error() == null) canvas.loading();
            return false;
        }
        int side = Math.min(wide, tall);
        if (thumb.brush == null) {
            thumb.brush = CgBrush.image(image).region((wide - side) / 2, (tall - side) / 2, side, side);
        }
        shape(canvas.box(x, y, w, h).tint(tint).fill(thumb.brush), radii, null).draw();
        // The size the canvas asked for, to know whether that drew
        float scale = Math.max(w, h) * canvas.deviceScale() / side;
        CgImage drawn = image.sized(wide * scale, tall * scale);
        return drawn.loaded() || drawn.standIn() != null;
    }

    private static final class Thumb {
        final CgImage image;
        final long modified;
        @Nullable
        CgBrush brush;

        Thumb(CgImage image, long modified) {
            this.image = image;
            this.modified = modified;
        }
    }

    private static Picture resolve(CgUiImage.Picture p) {
        Picture resolved = PICTURES.get(p);
        if (resolved != null) return resolved;
        CgImage image = IMAGES.computeIfAbsent(p.path(), CgImages::of).loadNow(STILL_NOW);
        resolved = PICTURES.computeIfAbsent(p, k -> new Picture(k, image));
        return resolved;
    }

    private static void picture(CgCanvas canvas, CgUiImage.Picture p, ImageRendering rendering, float x, float y, float w,
                                float h, int tint, @Nullable CgCornerRadii radii, @Nullable Border border) {
        Picture r = resolve(p);
        // A file that cannot be read draws as the checkerboard, which reads as missing; a web picture that failed draws
        // nothing, as in a browser
        if (r.image.error() != null) {
            if (CgWebUrl.is(p.path())) {
                borderOnly(canvas, x, y, w, h, radii, border);
                return;
            }
            canvas.box(x, y, w, h).fill(CgTextureManager.get().getFallback()).tint(tint).draw();
            return;
        }
        CgBrush brush = r.brush(rendering.filter());
        if (brush == null) {
            canvas.loading();
            borderOnly(canvas, x, y, w, h, radii, border);
            return;
        }
        shape(canvas.box(x, y, w, h).tint(tint).fill(brush), radii, border).draw();
    }

    /**
     * {@code pattern()} over a box: one quad of whole tiles under the tiling's transform, clipped to the box, sampled
     * with a wrapping sampler, so no seam and one draw at any size. Placed as an effect paint places it
     * ({@code CgEffectPaintQuads}): the whole file at its size times the scale, from the box's corner (the canvas's when
     * {@code fixed}) plus the shift, turned about that point.
     */
    private void tiled(CgCanvas canvas, CgUiImage.Tiled t, ImageRendering rendering, float x, float y, float w,
                       float h, int tint, @Nullable CgCornerRadii radii) {
        String path = t.source().path();
        Picture r = null;
        SvgPicture svg = null;
        int fileWidth, fileHeight;
        if (CgTextMaterials.vector(path)) {
            svg = SvgPicture.of(path);
            if (svg == null) {
                if (SvgPicture.loading(path)) canvas.loading();
                return;
            }
            fileWidth = (int) Math.ceil(svg.width());
            fileHeight = (int) Math.ceil(svg.height());
        } else {
            r = resolve(t.source());
            if (r.image.error() != null) {
                picture(canvas, t.source(), rendering, x, y, w, h, tint, radii, null);
                return;
            }
            fileWidth = r.image.width();
            fileHeight = r.image.height();
        }
        if (fileWidth <= 0 || fileHeight <= 0) {
            canvas.loading();
            return;
        }
        float originX = x, originY = y;
        if (t.fixed()) {
            float[] m = canvas.transform(transform);
            float det = m[0] * m[3] - m[1] * m[2];
            if (det == 0f) return;
            originX = (m[2] * m[5] - m[3] * m[4]) / det;
            originY = (m[1] * m[4] - m[0] * m[5]) / det;
        }
        originX += t.phaseX();
        originY += t.phaseY();
        // The box's corners in the tiling's own space, and the whole tiles that cover them
        double radians = Math.toRadians(t.angle());
        float cos = (float) Math.cos(radians), sin = (float) Math.sin(radians);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            float dx = x + ((corner & 1) != 0 ? w : 0f) - originX, dy = y + ((corner & 2) != 0 ? h : 0f) - originY;
            float u = cos * dx + sin * dy, v = cos * dy - sin * dx;
            minX = Math.min(minX, u);
            maxX = Math.max(maxX, u);
            minY = Math.min(minY, v);
            maxY = Math.max(maxY, v);
        }
        float tileWidth = fileWidth * t.scale(), tileHeight = fileHeight * t.scale();
        float left = (float) Math.floor(minX / tileWidth), top = (float) Math.floor(minY / tileHeight);
        int across = Math.max(1, (int) Math.ceil(maxX / tileWidth - left));
        int down = Math.max(1, (int) Math.ceil(maxY / tileHeight - top));
        float scale = canvas.deviceScale();
        CgBrush brush;
        if (svg != null) {
            // Drawn at its size on screen, so it is sharp at any scale; image-rendering has no pixels to choose for
            CgTexture2DArray tile = CgVectorTiles.of(svg, Math.round(tileWidth * scale), Math.round(tileHeight * scale));
            if (tile == null) {
                canvas.loading();
                return;
            }
            brush = CgBrush.texture(tile).layer(0).premultiplied(true).sampler(CgSampler.BILINEAR_WRAP)
                    .region(0, 0, across * tile.getWidth(), down * tile.getHeight());
        } else {
            brush = r.tiles(across, down, rendering.filter());
        }
        canvas.save();
        try {
            if (radii == null) canvas.clip(x, y, w, h);
            else canvas.clip(x, y, w, h, radii);
            canvas.translate(originX, originY).rotate(t.angle());
            canvas.box(left * tileWidth, top * tileHeight, across * tileWidth, down * tileHeight).tint(tint).fill(brush)
                    .draw();
        } finally {
            canvas.restore();
        }
    }

    private final float[] transform = new float[6];

    /** One instance a moving child, remade with its material. Frame thread only. */
    private static final Map<CgMaterialDefinition, Mover> MOVERS = Collections.synchronizedMap(new WeakHashMap<>());

    private static final class Mover {
        CgMaterial of;
        CgMaterialInstance instance;
    }

    /**
     * A box drawn by values that move ({@link MaterialArguments#moving}), written onto one instance: each draw keeps what
     * was written for it. False where the two sides cannot mix, so nothing was drawn.
     */
    private boolean moving(CgCanvas canvas, CgUiImage image, float x, float y, float w, float h, int tint,
                           @Nullable CgCornerRadii radii) {
        CgUiImage.Material whole = new CgUiImage.Material(MaterialArguments.id(image));
        CgMaterialDefinition loaded = materialDefinition(whole);
        if (loaded == null) {
            if (!materialFailed(whole)) canvas.loading();
            return true;
        }
        MaterialArguments.Moving now = MaterialArguments.moving(loaded, image);
        if (now == null) return false;
        Mover mover = MOVERS.computeIfAbsent(now.child(), k -> new Mover());
        synchronized (mover) {   // documents on their own threads share one
            CgMaterial material = CgMaterial.of(now.child());
            if (mover.of != material) {
                mover.of = material;
                mover.instance = material.instance();
            }
            now.write(mover.instance);
            shape(canvas.box(x, y, w, h).tint(tint).fill(0xFFFFFFFF).material(mover.instance), radii, null).draw();
        }
        return true;
    }

    /** A box's {@code material()} as a brush, or null while it loads or where it failed. */
    @Nullable
    private static CgBrush material(CgUiImage.Material m) {
        return materialDefinition(m) == null ? null : MATERIALS.get(m).brush;
    }

    /**
     * What {@code m} draws: its material, arguments and all, asked of the asset loader at the first call and never
     * waited on. Null while it loads, and where it failed until its file is saved ({@link #materialFailed}).
     *
     * <pre>{@code
     * CgMaterialDefinition drawn = CgUiImagePainter.materialDefinition(m);
     * if (drawn != null) box.material(CgMaterial.of(drawn));            // ask each draw, never keep the material
     * else if (!CgUiImagePainter.materialFailed(m)) canvas.loading();   // so the element paints again
     * }</pre>
     *
     * <p>One that failed to load, is not a UI material or is not on {@code Primitive Element}, is reported once,
     * naming it and why, and draws nothing: a wrong id in a stylesheet must not fail every frame of its window.</p>
     */
    @Nullable
    public static CgMaterialDefinition materialDefinition(CgUiImage.Material m) {
        MaterialBrush state = MATERIALS.computeIfAbsent(m, k -> new MaterialBrush(CgVfxAssets.ref(CgLookKinds.MATERIAL,
                k.id())));
        int generation = state.ref.generation();
        if (state.generation != generation) {   // its file was saved, or it loaded after failing
            state.generation = generation;
            state.failed = false;
            state.definition = null;
            state.brush = null;
        }
        if (state.brush != null || state.failed) return state.definition;
        String failure = state.ref.failure();
        CgMaterialDefinition definition = failure == null ? state.ref.loaded() : null;
        if (definition != null) {
            try {
                CgMaterialDefinition drawn = MaterialArguments.child(definition, m);
                if (drawn == null) return null;   // an argument's picture is still loading
                // A canvas draws no other primitive behind a box, and says nothing
                if (CgMaterialProxy.of(CgMaterial.of(drawn)).canvasKind() != CgInstanceKind.ELEMENT) {
                    failure = "it needs Material { Primitive Element } (" + drawn.permutation().shader() + ")";
                } else {
                    state.brush = CgBrush.material(drawn);
                    return state.definition = drawn;
                }
            } catch (CgAssetException e) {
                failure = e.getMessage();
            }
        }
        if (failure != null) {
            state.failed = true;
            FAILED.add(state);
            CrystalGuiCore.LOGGER.error("[cgui] {} draws nothing: {}", m.css(), failure);
            return null;
        }
        if (!state.asked) {
            state.asked = true;
            CgVfxAssets.instance().prefetch(List.of(state.ref));
        }
        return null;
    }

    /**
     * Rises when a {@code material()} that failed can be drawn after all, its file saved: what kept a paint without it
     * paints again. One drawing needs no telling, as nothing drawn with a material is kept.
     */
    public static int materialGeneration() {
        if (!FAILED.isEmpty() && FAILED.removeIf(state -> state.ref.generation() != state.generation)) {
            materialGeneration.incrementAndGet();
        }
        return materialGeneration.get();
    }

    /** Whether {@code m} does not draw: its file is missing or wrong, until that is saved. */
    public static boolean materialFailed(CgUiImage.Material m) {
        MaterialBrush state = MATERIALS.get(m);
        return state != null && state.failed;
    }

    /** A box material's load, and what it draws once loaded. Frame thread only. */
    private static final class MaterialBrush {
        final CgAssetRef<CgMaterialDefinition> ref;
        boolean asked, failed;
        /** {@link CgAssetRef#generation} of {@link #definition}. */
        int generation;
        CgMaterialDefinition definition;
        CgBrush brush;

        MaterialBrush(CgAssetRef<CgMaterialDefinition> ref) {
            this.ref = ref;
        }
    }

    /** {@code brush} with its corners and tiles at {@code scale} times their size. */
    private static CgBrush scaled(CgBrush brush, float scale) {
        if (scale == 1f) return brush;
        CgNineSlice n = brush.nineSlice();
        if (n != null) return brush.nineSlice(n.scaled(n.scale() * scale));
        // Tiles take their size from a slice's scale, so a tiled entry with no slices is given empty ones
        return brush.tiling() == CgTiling.STRETCH ? brush : brush.nineSlice(new CgNineSlice(0, 0, 0, 0, true, scale));
    }

    @Nullable
    private static CgBrush sheet(CgUiImage.Sheet s) {
        int generation = CgSpriteSheet.generation();
        if (generation != sheetGeneration) {
            SHEETS.clear();
            sheetGeneration = generation;
        }
        CgBrush brush = SHEETS.get(s);
        if (brush != null) return brush;
        try {
            brush = scaled(CgSpriteSheet.of(s.sheet()).brush(s.element()), s.sliceScale());
        } catch (IllegalArgumentException missing) {
            CrystalGuiCore.LOGGER.warn("[sprite] {}: {}", s.css(), missing.getMessage());
            return null;
        }
        SHEETS.put(s, brush);
        return brush;
    }

    // ── Icons ─────────────────────────────────────────────────────────────────

    /** An icon's document for the generations it was read at, and its brushes by colour. */
    private static final class Icon {
        int generation = -1, variants = -1;
        @Nullable
        SvgPicture svg;
        /**
         * Its brushes by what they were made of, so an icon in two colours keeps both; searched in place, a hit
         * allocating nothing. Past {@link #BRUSHES_PER_ICON} the oldest is replaced. Cleared with the document.
         */
        final int[] colors = new int[BRUSHES_PER_ICON], tints = new int[BRUSHES_PER_ICON];
        final float[] strokes = new float[BRUSHES_PER_ICON];
        final CgBrush[] brushes = new CgBrush[BRUSHES_PER_ICON];
        int count, next;

        @Nullable
        CgBrush brush(int color, int tint, float stroke) {
            for (int b = 0; b < count; b++) {
                if (colors[b] == color && tints[b] == tint && strokes[b] == stroke) return brushes[b];
            }
            return null;
        }

        void keep(int color, int tint, float stroke, CgBrush brush) {
            int b = count < BRUSHES_PER_ICON ? count++ : next;
            next = (b + 1) % BRUSHES_PER_ICON;
            colors[b] = color;
            tints[b] = tint;
            strokes[b] = stroke;
            brushes[b] = brush;
        }

        void clearBrushes() {
            Arrays.fill(brushes, null);
            count = next = 0;
        }
    }

    /** Brushes kept per icon. */
    private static final int BRUSHES_PER_ICON = 8;

    /** A system icon's natural size: what our own file icons are drawn at. */
    private static final float SYSTEM_ICON_SIZE = 16f;

    /**
     * The icon's document now: read again when a document changed, or when a reload may have added or removed its
     * {@code _dark} file, which changes no document.
     */
    @Nullable
    private SvgPicture document(CgUiImage.Icon i, Icon state) {
        if (state.generation != SvgPicture.generation() || state.variants != FileIconTheme.generation()) {
            state.generation = SvgPicture.generation();
            state.variants = FileIconTheme.generation();
            String path = i.path(variant);
            SvgPicture svg;
            try {
                svg = SvgPicture.of(path);
            } catch (IllegalArgumentException refused) {
                svg = null;
                CrystalGuiCore.LOGGER.warn("[svg] {} cannot be drawn: {}", path, refused.getMessage());
            }
            if (svg != state.svg) state.clearBrushes();
            state.svg = svg;
            // A URL still on its way is asked again
            if (svg == null && SvgPicture.loading(path)) state.generation = -1;
        }
        return state.svg;
    }

    private Icon state(CgUiImage.Icon i) {
        return (variant == FileIconTheme.Variant.LIGHT ? LIGHT_ICONS : DARK_ICONS).computeIfAbsent(i, k -> new Icon());
    }

    /**
     * The operating system's picture, fitted and centred. Its colours are its own, so only the element's opacity and
     * {@code overlay-tint} reach it; the theme's page stands in until it arrives, and where there is none.
     */
    private void systemIcon(CgUiPaintContext ctx, CgUiImage.Icon i, float x, float y, float w, float h, int color,
                            int pictureTint) {
        CgCanvas canvas = ctx.canvas();
        float device = canvas.deviceScale();
        float side = Math.min(w, h);
        SystemIcons.Look look = SystemIcons.look(i.source(), Math.max(1, Math.round(side * device)));
        if (look.loading) canvas.loading();
        CgTexture2D texture = look.texture;
        SvgPicture svg = look.svg;
        if (svg != null && !svg.isEmpty()) {
            canvas.save().pixelSnap(canvas.pixelSnap() && snapsVectors(ctx));
            canvas.box(x + (w - side) / 2f, y + (h - side) / 2f, side, side).tint(CgColor.multiplyArgb(color | 0x00FFFFFF, pictureTint))
                    .fill(CgBrush.svg(svg)).draw();
            canvas.restore();
            return;
        }
        if (texture == null) {
            CgUiImage.Icon page = FileIconTheme.getDefault().pageIcon();
            if (page != null) icon(ctx, page, x, y, w, h, color, pictureTint);
            return;
        }
        float scale = Math.min(side / texture.getWidth(), side / texture.getHeight());
        // A picture made for these pixels is drawn one to one
        if (Math.abs(texture.getWidth() - side * device) <= 0.5f) scale = 1f / device;
        float width = texture.getWidth() * scale, height = texture.getHeight() * scale;
        canvas.save().pixelSnap(canvas.pixelSnap() || snappable(ctx, side));
        canvas.box(x + (w - width) / 2f, y + (h - height) / 2f, width, height)
                .tint(CgColor.multiplyArgb(color | 0x00FFFFFF, pictureTint))
                .fill(CgBrush.texture(texture)).draw();
        canvas.restore();
    }

    private void icon(CgUiPaintContext ctx, CgUiImage.Icon i, float x, float y, float w, float h, int color,
                             int pictureTint) {
        CgCanvas canvas = ctx.canvas();
        Icon state = state(i);
        SvgPicture svg;
        CgBrush brush;
        synchronized (state) {
            svg = document(i, state);
            // Painted again until it lands
            if (svg == null && !i.named() && SvgPicture.loading(i.source())) canvas.loading();
            if (svg == null || svg.isEmpty() || svg.width() <= 0f || svg.height() <= 0f) return;
            int argb = CgColor.multiplyArgb(i.tint(), color);
            // The half-width is in device pixels; the brush's width in canvas units
            float stroke = i.monochrome() && i.strokeHalfWidth() > 0f
                    ? i.strokeHalfWidth() * 2f / Math.max(canvas.deviceScale(), 1e-4f) : 0f;
            brush = state.brush(argb, pictureTint, stroke);
            if (brush == null) {
                CgBrush b = CgBrush.svg(svg).color(argb);
                if (pictureTint != WHITE) b = b.tint(pictureTint);
                brush = i.monochrome() ? b.flat(stroke) : b;
                state.keep(argb, pictureTint, stroke, brush);
            }
        }
        float shown = Math.max(svg.width(), svg.height()) * Math.min(w / svg.width(), h / svg.height());
        // Snapped where its box is or a hinted icon is, and a snapped icon's raster is cached
        canvas.save().pixelSnap(snapsVectors(ctx) && (canvas.pixelSnap() || snappable(ctx, shown)));
        canvas.image(brush, x, y, w, h).restore();
    }

    /** Whether the element being painted has its icons on whole pixels. @see com.crystalgui.style.property.layout.PixelSnap */
    private static boolean snapsVectors(CgUiPaintContext ctx) {
        UIElement drawn = ctx.paintingElement();
        return drawn == null || drawn.getStyle().wholeVectors();
    }

    /**
     * Whether a draw is a UI icon at rest: small, axis-aligned, at its page's own zoom or a scale a UI settles at
     * (1, 1.5, 2). An icon a transform is zooming must not snap, or it judders between quantised positions.
     */
    private static boolean snappable(CgUiPaintContext ctx, float logicalSize) {
        CgCanvas canvas = ctx.canvas();
        float device = canvas.deviceScale();
        if (logicalSize * device > SNAP_MAX_DEVICE_PX) return false;
        if (!canvas.rectilinear()) return false;
        UIElement drawn = ctx.paintingElement();
        if (drawn != null && Math.abs(device - drawn.computedStyle().effectiveZoom()) < 0.001f) return true;
        return Math.abs(device * 2f - Math.round(device * 2f)) < 0.01f;
    }

    // ── Sizing ────────────────────────────────────────────────────────────────

    /**
     * The field of the picture {@code image} draws, its silhouette for {@code CgCanvas.pictureEffects} (strokes,
     * {@code picture-shadow}): a file picture's region and a sheet entry, from the texture it is drawn from; an
     * animated or {@code data:} picture's frame showing now; an icon's document, drawn first. Every field is built on
     * the GPU, at {@code size}, the picture's long side as drawn
     * in device pixels, reaching {@code reach} device pixels past it, from the texture {@code rendering} draws it with. Null while it builds, and for a picture with no
     * single silhouette, logged once: a nine-slice or a tiled one, which stretch or repeat their alpha, a missing file.
     * A mark and a stack have none.
     *
     * <pre>{@code
     * CgPictureField field = images.pictureField(overlay, canvas.deviceSize(w, h), canvas.deviceLength(effect.reach()),
     *         ImageRendering.AUTO);
     * if (field != null) canvas.pictureEffects(field, x, y, w, h, effect, tint, false);
     * }</pre>
     */
    @Nullable
    public CgPictureField pictureField(CgUiImage image, int size, int reach, ImageRendering rendering) {
        if (image instanceof CgUiImage.ImageSet s) image = s.pick(deviceScale).image();
        if (image instanceof CgUiImage.Icon i) {
            SvgPicture svg = iconDocument(i);
            return svg == null ? null : CgPictureFields.of(svg, size, reach);
        }
        Picture framed = framed(image);
        if (framed != null) {
            return CgPictureFields.of(framed.image, framed.fileX, framed.fileY, framed.fileW, framed.fileH,
                    fieldSmooth(framed, rendering, size), size, reach);
        }
        FieldSource src = fieldSource(image, rendering, size);
        return src == null ? null : CgPictureFields.of(src.texture, src.x, src.y, src.w, src.h, size, reach);
    }

    /**
     * Draws what an element's picture effect puts under {@code image} at this rect (outer shadows, an outset stroke), and
     * answers the field to draw the rest with once the picture is down; null where there is no effect, no single
     * silhouette, or the field is still building, which counts the canvas as loading so the element paints again.
     *
     * <pre>{@code
     * CgPictureField field = images.pictureEffectsUnder(ctx, image, x, y, w, h, effect, rendering);
     * images.image(ctx, image, x, y, w, h).rendering(rendering).draw();
     * if (field != null) ctx.canvas().pictureEffects(field, x, y, w, h, effect, WHITE, true);
     * }</pre>
     */
    @Nullable
    public CgPictureField pictureEffectsUnder(CgUiPaintContext ctx, CgUiImage image, float x, float y, float width,
                                              float height, @Nullable CgEffect effect, ImageRendering rendering) {
        if (effect == null) return null;
        int size = ctx.canvas().deviceSize(width, height);
        CgPictureField field = pictureField(image, size, ctx.canvas().deviceLength(effect.fieldReach()), rendering);
        if (pictureFieldBuilding(image, size, rendering)) ctx.canvas().loading();
        if (field != null) ctx.canvas().pictureEffects(field, x, y, width, height, effect, WHITE, false);
        return field;
    }

    /**
     * Whether {@link #pictureField}'s answer for {@code image} is not yet the one wanted: its element paints again.
     * {@code size} as {@link #pictureField} took it.
     */
    public boolean pictureFieldBuilding(CgUiImage image, int size, ImageRendering rendering) {
        if (image instanceof CgUiImage.ImageSet s) image = s.pick(deviceScale).image();
        if (image instanceof CgUiImage.Icon i) {
            SvgPicture svg = iconDocument(i);
            return svg != null && CgPictureFields.building(svg);
        }
        Picture framed = framed(image);
        if (framed != null) {
            return CgPictureFields.building(framed.image, framed.fileX, framed.fileY, framed.fileW, framed.fileH,
                    fieldSmooth(framed, rendering, size), size);
        }
        FieldSource src = fieldSource(image, rendering, size);
        return src != null && CgPictureFields.building(src.texture, src.x, src.y, src.w, src.h);
    }

    /**
     * {@code image} as the picture its silhouette is cut from frame by frame: an animation or a {@code data:} URL, which
     * has no texture of its own to read. Null for any other, and for one with no silhouette.
     */
    @Nullable
    private Picture framed(CgUiImage image) {
        if (!(image instanceof CgUiImage.Picture p)) return null;
        Picture r = resolve(p);
        if (r.image.error() != null || !r.laid() || stretched(r, p)) return null;
        return r.image.count() > 1 || CgDataUrl.is(p.path()) ? r : null;
    }

    /** {@code size} is the picture's long side as drawn. */
    private static boolean fieldSmooth(Picture r, ImageRendering rendering, int size) {
        return rendering == ImageRendering.AUTO ? size < Math.max(r.fileW, r.fileH)
                : rendering.filter() != CgSampler.Filter.NEAREST;
    }

    private static boolean stretched(Picture r, CgUiImage.Picture p) {
        return r.sliced || p.repeatX() != CgUiImage.Repeat.STRETCH || p.repeatY() != CgUiImage.Repeat.STRETCH;
    }

    /** A picture's silhouette's texture, the one it is drawn from, and its region in the texture's pixels. */
    private record FieldSource(CgTexture texture, int x, int y, int w, int h) {
    }

    @Nullable
    private FieldSource fieldSource(CgUiImage image, ImageRendering rendering, int size) {
        switch (image) {
            case CgUiImage.Picture p -> {
                Picture r = resolve(p);
                if (r.image.error() != null || !r.laid()) return null;
                if (stretched(r, p)) {
                    noSilhouette(image, "a sliced or tiled picture stretches or repeats its alpha");
                    return null;
                }
                CgTexture2D texture = still(r, p, fieldSmooth(r, rendering, size) ? FIELD_SMOOTH : FIELD_PIXELS);
                return texture == null ? null : new FieldSource(texture, r.fileX, r.fileY, r.fileW, r.fileH);
            }
            case CgUiImage.Sheet s -> {
                CgBrush b = sheet(s);
                if (b == null || b.texture() == null) return null;
                CgNineSlice n = b.nineSlice();
                if (n.left() > 0 || n.top() > 0 || n.right() > 0 || n.bottom() > 0 || b.tiling() != CgTiling.STRETCH) {
                    noSilhouette(image, "a sliced or tiled sheet entry stretches or repeats its alpha");
                    return null;
                }
                return new FieldSource(b.texture(), b.regionX(), b.regionY(), b.regionWidth(), b.regionHeight());
            }
            default -> {
                return null;   // a mark, a stack: no silhouette; an icon's is its document's (pictureField)
            }
        }
    }

    private static final Set<String> NO_SILHOUETTE = ConcurrentHashMap.newKeySet();

    private static void noSilhouette(CgUiImage image, String why) {
        if (NO_SILHOUETTE.size() < 64 && NO_SILHOUETTE.add(image.css())) {
            CrystalGuiCore.LOGGER.warn("[cgui] {} draws no stroke or picture-shadow: {}", image.css(), why);
        }
    }

    /** The device scale {@link #intrinsicWidth} picks an {@code image-set()}'s option for: the canvas's. */
    public void at(float deviceScale) {
        this.deviceScale = deviceScale;
    }

    private float deviceScale = 1f;

    /** The image's natural width in logical pixels, or -1 when it has none (a colour, a gradient, a stack). */
    public float intrinsicWidth(CgUiImage image) {
        return switch (image) {
            case CgUiImage.ImageSet s -> {
                CgUiImage.ImageSet.Option option = s.pick(deviceScale);
                float natural = intrinsicWidth(option.image());
                yield natural < 0f ? natural : natural / option.resolution();
            }
            case CgUiImage.Picture p -> {
                Picture r = resolve(p);
                yield r.image.error() == null && r.laid() ? r.width : -1f;
            }
            case CgUiImage.Sheet s -> {
                CgBrush b = sheet(s);
                yield b == null ? -1f : b.regionWidth();
            }
            case CgUiImage.Icon i when SystemIcons.is(i.source()) -> SYSTEM_ICON_SIZE;
            case CgUiImage.Icon i -> {
                SvgPicture svg = iconDocument(i);
                // icon() has its viewBox's: the size a file from an icon set states is no size for ours
                yield svg == null ? -1f : i.named() ? svg.width() : svg.naturalWidth();
            }
            case CgUiImage.CrossFade f -> faded(f.from(), intrinsicWidth(f.from()), f.to(), intrinsicWidth(f.to()), f.t());
            case CgUiImage.Change c -> faded(c.from(), intrinsicWidth(c.from()), c.to(), intrinsicWidth(c.to()), c.t());
            default -> -1f;
        };
    }

    /** @see #intrinsicWidth */
    public float intrinsicHeight(CgUiImage image) {
        return switch (image) {
            case CgUiImage.ImageSet s -> {
                CgUiImage.ImageSet.Option option = s.pick(deviceScale);
                float natural = intrinsicHeight(option.image());
                yield natural < 0f ? natural : natural / option.resolution();
            }
            case CgUiImage.Picture p -> {
                Picture r = resolve(p);
                yield r.image.error() == null && r.laid() ? r.height : -1f;
            }
            case CgUiImage.Sheet s -> {
                CgBrush b = sheet(s);
                yield b == null ? -1f : b.regionHeight();
            }
            case CgUiImage.Icon i when SystemIcons.is(i.source()) -> SYSTEM_ICON_SIZE;
            case CgUiImage.Icon i -> {
                SvgPicture svg = iconDocument(i);
                yield svg == null ? -1f : i.named() ? svg.height() : svg.naturalHeight();
            }
            case CgUiImage.CrossFade f -> faded(f.from(), intrinsicHeight(f.from()), f.to(), intrinsicHeight(f.to()), f.t());
            case CgUiImage.Change c -> faded(c.from(), intrinsicHeight(c.from()), c.to(), intrinsicHeight(c.to()), c.t());
            default -> -1f;
        };
    }

    /** CSS's cross-fade() size: the two sizes mixed, one side's alone against {@code none}, none if either has none. */
    private static float faded(CgUiImage from, float a, CgUiImage to, float b, float t) {
        if (from == CgUiImage.NONE) return b;
        if (to == CgUiImage.NONE) return a;
        return a < 0f || b < 0f ? -1f : a + (b - a) * t;
    }

    /** False for an SVG that states no size, and for one still loading. */
    private boolean sized(CgUiImage image) {
        if (!(image instanceof CgUiImage.Icon i)) return true;
        SvgPicture svg = iconDocument(i);
        return svg != null && svg.sized();
    }

    private boolean hasRatio(CgUiImage image) {
        if (!(image instanceof CgUiImage.Icon i)) return true;
        SvgPicture svg = iconDocument(i);
        return svg == null || svg.hasRatio();
    }

    @Nullable
    private SvgPicture iconDocument(CgUiImage.Icon i) {
        if (SystemIcons.is(i.source())) return null;
        Icon state = state(i);
        synchronized (state) {
            return document(i, state);
        }
    }

    /**
     * Whether {@code auto} draws {@code image} by {@link #fit} rather than filling its area: a picture that isn't
     * sliced, or an SVG file named with {@code url()}. A gradient, a sprite, a sheet's sprite, {@code icon()} and
     * anything generated fill the area they are given.
     */
    public boolean sizesItself(CgUiImage image) {
        return switch (image) {
            case CgUiImage.ImageSet s -> sizesItself(s.pick(deviceScale).image());
            case CgUiImage.Picture p -> p.slices() == null;
            case CgUiImage.Icon i -> !i.named();
            case CgUiImage.CrossFade f -> sizesItself(f.from()) && sizesItself(f.to());
            case CgUiImage.Change c -> sizesItself(c.from()) && sizesItself(c.to());
            default -> false;
        };
    }

    /**
     * Where a sized image lands in a box, into {@code out} as {@code x, y, width, height}: {@code fill} stretches,
     * {@code contain} and {@code cover} scale its natural size, {@code none} keeps it; one with no natural size fills.
     */
    public void fit(CgUiImage image, float boxX, float boxY, float boxWidth, float boxHeight, DrawableFit fit,
                    DrawableAlign align, float[] out) {
        fit(image, boxX, boxY, boxWidth, boxHeight, fit, align.xFactor(), align.xOffset(), align.yFactor(),
                align.yOffset(), out);
    }

    /** As above, the place given as {@link DrawableAlign}'s four numbers. */
    public void fit(CgUiImage image, float boxX, float boxY, float boxWidth, float boxHeight, DrawableFit fit,
                    float xFactor, float xOffset, float yFactor, float yOffset, float[] out) {
        float naturalWidth = fit == DrawableFit.FILL ? -1f : intrinsicWidth(image);
        float naturalHeight = fit == DrawableFit.FILL ? -1f : intrinsicHeight(image);
        // An SVG with no ratio (preserveAspectRatio="none", or no viewBox and no size) has no shape to keep: contain, cover and one length fill the box
        boolean natural = naturalWidth > 0f && naturalHeight > 0f && hasRatio(image);
        if (!natural && fit.mode() != DrawableFit.Mode.SIZED) {
            out[0] = boxX;
            out[1] = boxY;
            out[2] = boxWidth;
            out[3] = boxHeight;
            return;
        }
        float width, height;
        DrawableFit.Mode mode = fit.mode();
        // As in a browser, `auto` contains an SVG file that states no size of its own
        if (mode == DrawableFit.Mode.NONE && !sized(image)) mode = DrawableFit.Mode.CONTAIN;
        switch (mode) {
            case SIZED -> {
                // `auto` keeps the image's shape from the other side, and is its own size when both are
                width = fit.width() != null ? fit.width().resolve(boxWidth)
                        : fit.height() != null && natural ? fit.height().resolve(boxHeight) * naturalWidth / naturalHeight
                        : natural ? naturalWidth : boxWidth;
                height = fit.height() != null ? fit.height().resolve(boxHeight)
                        : fit.width() != null && natural ? width * naturalHeight / naturalWidth
                        : natural ? naturalHeight : boxHeight;
            }
            case NONE -> {
                width = naturalWidth;
                height = naturalHeight;
            }
            case CONTAIN -> {
                float scale = Math.min(boxWidth / naturalWidth, boxHeight / naturalHeight);
                width = naturalWidth * scale;
                height = naturalHeight * scale;
            }
            case COVER -> {
                float scale = Math.max(boxWidth / naturalWidth, boxHeight / naturalHeight);
                width = naturalWidth * scale;
                height = naturalHeight * scale;
            }
            default -> {
                width = boxWidth;
                height = boxHeight;
            }
        }
        // Leftover can be negative (cover): the alignment picks which side overflows
        out[0] = boxX + xFactor * (boxWidth - width) + xOffset;
        out[1] = boxY + yFactor * (boxHeight - height) + yOffset;
        out[2] = width;
        out[3] = height;
    }
}
