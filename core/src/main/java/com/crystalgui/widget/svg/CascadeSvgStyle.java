package com.crystalgui.widget.svg;

import java.util.Locale;
import com.crystalgui.style.property.visual.svg.SvgProperties.AlignmentBaseline;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.BackgroundRepeat;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.ui.box.BoxPainter;
import com.crystalgraphics.svg.style.SvgMaskLayer;
import com.crystalgui.style.property.visual.compat.WebCompat;
import dev.vfyjxf.taffy.style.TaffyDirection;
import com.crystalgui.style.property.visual.MaskMode;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgraphics.api.paint.CgPaint;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.stacking.Isolation;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgraphics.api.material.CgBlendMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.text.render.CgTextDraw;
import com.crystalgraphics.api.vector.CgStrokeCap;
import com.crystalgraphics.api.vector.CgStrokeJoin;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.render.text.ElementFont;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.style.SvgStyle;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.property.visual.transform.TransformBox;

import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyDisplay;

/**
 * {@link SvgStyle} over CrystalGUI's cascade: the node's {@link ComputedStyle}, read as the painter used to read it. The one
 * place the SVG code meets the cascade's value types.
 */
final class CascadeSvgStyle implements SvgStyle {

    private final SvgNode node;
    @Nullable
    private ElementFont font;
    @Nullable
    private CssTextStyle textStyle;

    /** A {@code use}'s copy it styles; null to style the node's own twin. */
    @Nullable
    private final UIElement copied;

    /**
     * The {@code color} a picture's root starts with. A paint that comes to it was {@code currentcolor}, with no colour set
     * in the file, so it is whatever colour the picture is drawn in. Black, near enough, for what cannot follow that.
     */
    static final int AMBIENT = 0xFF000001;

    private final boolean picture;

    CascadeSvgStyle(SvgNode node, boolean picture) {
        this(node, null, picture);
    }

    private CascadeSvgStyle(SvgNode node, @Nullable UIElement copied, boolean picture) {
        this.node = node;
        this.copied = copied;
        this.picture = picture;
    }

    @Override
    @Nullable
    public SvgStyle instance(SvgNode inside) {
        if (!(element() instanceof SvgTwin use) || use.drawn == null) return null;
        SvgTwin copy = use.drawn.get(inside);
        if (copy == null) return null;
        if (copy.copyStyle == null) copy.copyStyle = new CascadeSvgStyle(inside, copy, picture);
        return copy.copyStyle;
    }

    private ComputedStyle cs() {
        return element().computedStyle();
    }

    private UIElement element() {
        return copied != null ? copied : (UIElement) node.host();
    }

    @Override
    public boolean declares(Inherited property) {
        return switch (property) {
            case COLOR -> written(StylePropertyRegistry.COLOR);
            case FILL -> written(StylePropertyRegistry.FILL_COLOR) || written(StylePropertyRegistry.FILL_IMAGE);
            case STROKE -> written(StylePropertyRegistry.STROKE_COLOR) || written(StylePropertyRegistry.STROKE_IMAGE);
            case FILL_OPACITY -> written(StylePropertyRegistry.FILL_OPACITY);
            case STROKE_OPACITY -> written(StylePropertyRegistry.STROKE_OPACITY);
            case FILL_RULE -> written(SvgProperties.FILL_RULE);
            case CLIP_RULE -> written(SvgProperties.CLIP_RULE);
            case STROKE_WIDTH -> written(StylePropertyRegistry.STROKE_WIDTH);
            case LINE_CAP -> written(SvgProperties.STROKE_LINECAP);
            case LINE_JOIN -> written(StylePropertyRegistry.STROKE_LINEJOIN);
            case MITER_LIMIT -> written(SvgProperties.STROKE_MITERLIMIT);
            case DASHES -> written(SvgProperties.STROKE_DASHARRAY);
            case DASH_OFFSET -> written(SvgProperties.STROKE_DASHOFFSET);
            case PAINT_ORDER -> written(StylePropertyRegistry.PAINT_ORDER);
            case VISIBILITY -> written(StylePropertyRegistry.VISIBILITY);
            case POINTER_EVENTS -> written(StylePropertyRegistry.POINTER_EVENTS);
            case MARKER_START -> written(SvgProperties.MARKER_START);
            case MARKER_MID -> written(SvgProperties.MARKER_MID);
            case MARKER_END -> written(SvgProperties.MARKER_END);
            case TEXT_ANCHOR -> written(SvgProperties.TEXT_ANCHOR);
            case DOMINANT_BASELINE -> written(SvgProperties.DOMINANT_BASELINE);
            case SHAPE_RENDERING -> written(SvgProperties.SHAPE_RENDERING);
            case IMAGE_RENDERING -> written(StylePropertyRegistry.IMAGE_RENDERING);
            case COLOR_INTERPOLATION -> written(SvgProperties.COLOR_INTERPOLATION);
            case LETTER_SPACING -> written(StylePropertyRegistry.LETTER_SPACING);
            case WORD_SPACING -> written(StylePropertyRegistry.WORD_SPACING);
            case FONT -> written(StylePropertyRegistry.FONT_SIZE) || written(StylePropertyRegistry.FONT_WEIGHT)
                    || written(StylePropertyRegistry.FONT_STYLE) || written(StylePropertyRegistry.FONT_FAMILY);
        };
    }

    /** Whether a sheet, an attribute or the node's own style gives {@code property} to this element. */
    private boolean written(StyleProperty<?> property) {
        var slots = element().getStyle().candidates.get(property);
        if (slots == null) return false;
        for (var slot : slots) if (slot.origin().priority >= StyleOrigin.STYLESHEET.priority) return true;
        return false;
    }

    @Override
    public boolean hidden() {
        return cs().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE || !element().isDisplayed();
    }

    @Override
    public boolean visible() {
        return cs().get(StylePropertyRegistry.VISIBILITY) == Visibility.VISIBLE;
    }

    @Override
    public float opacity() {
        return cs().get(StylePropertyRegistry.OPACITY);
    }

    @Override
    @Nullable
    public Matrix4f transform(@Nullable CgVectorPath geometry, float vw, float vh) {
        ComputedStyle style = cs();
        // translate, rotate, scale, then transform: the composition the box path uses
        Transform transform = Transform.composed(style);
        if (transform.isIdentity()) return null;
        TransformBox space = style.get(StylePropertyRegistry.TRANSFORM_BOX);
        boolean fill = (space == TransformBox.FILL_BOX || space == TransformBox.STROKE_BOX) && geometry != null
                && !geometry.isEmpty();
        float bx = fill ? geometry.minX() : 0f, by = fill ? geometry.minY() : 0f;
        float bw = fill ? geometry.maxX() - geometry.minX() : vw, bh = fill ? geometry.maxY() - geometry.minY() : vh;
        float ox = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_X).resolve(bw);
        float oy = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_Y).resolve(bh);
        return transform.applyTo(new Matrix4f(), bx, by, bw, bh, ox, oy);
    }

    @Override
    public boolean ownBox() {
        TransformBox space = cs().get(StylePropertyRegistry.TRANSFORM_BOX);
        return (space == TransformBox.FILL_BOX || space == TransformBox.STROKE_BOX) && !Transform.composed(cs()).isIdentity();
    }

    @Override
    public SvgPointerEvents pointerEvents() {
        return switch (cs().get(StylePropertyRegistry.POINTER_EVENTS)) {
            case NONE -> SvgPointerEvents.NONE;
            case VISIBLEPAINTED -> SvgPointerEvents.VISIBLEPAINTED;
            case VISIBLEFILL -> SvgPointerEvents.VISIBLEFILL;
            case VISIBLESTROKE -> SvgPointerEvents.VISIBLESTROKE;
            case VISIBLE -> SvgPointerEvents.VISIBLE;
            case PAINTED -> SvgPointerEvents.PAINTED;
            case FILL -> SvgPointerEvents.FILL;
            case STROKE -> SvgPointerEvents.STROKE;
            case ALL -> SvgPointerEvents.ALL;
            case BOUNDING_BOX -> SvgPointerEvents.BOUNDING_BOX;
            default -> SvgPointerEvents.AUTO;
        };
    }

    @Override
    public int currentColor() {
        return cs().get(StylePropertyRegistry.COLOR);
    }

    @Override
    public float x(float vw) {
        return cs().get(SvgProperties.X).resolve(vw);
    }

    @Override
    public float y(float vh) {
        return cs().get(SvgProperties.Y).resolve(vh);
    }

    @Override
    public float cx(float vw) {
        return cs().get(SvgProperties.CX).resolve(vw);
    }

    @Override
    public float cy(float vh) {
        return cs().get(SvgProperties.CY).resolve(vh);
    }

    @Override
    public float r(float diagonal) {
        return cs().get(SvgProperties.R).resolve(diagonal);
    }

    @Override
    public float rx(float vw) {
        LengthPercent rx = cs().get(SvgProperties.RX);
        return Float.isNaN(rx.value) ? Float.NaN : rx.resolve(vw);
    }

    @Override
    public float ry(float vh) {
        LengthPercent ry = cs().get(SvgProperties.RY);
        return Float.isNaN(ry.value) ? Float.NaN : ry.resolve(vh);
    }

    @Override
    public Size width() {
        return size(cs().get(LayoutProperties.WIDTH));
    }

    @Override
    public Size height() {
        return size(cs().get(LayoutProperties.HEIGHT));
    }

    private static Size size(TaffyDimension d) {
        if (d.isCalc()) {
            float offset = d.getCalcExpression().resolve(0f);
            return new Size(Size.Kind.PERCENT, d.getCalcExpression().resolve(1f) - offset, offset);
        }
        return d.isLength() ? new Size(Size.Kind.LENGTH, d.getValue())
                : d.isPercent() ? new Size(Size.Kind.PERCENT, d.getValue()) : new Size(Size.Kind.AUTO, 0f);
    }

    @Override
    public CgVectorPath path() {
        return cs().get(SvgProperties.D).path();
    }

    @Override
    public float pathLength() {
        return cs().get(SvgProperties.PATH_LENGTH);
    }

    @Override
    public Paint fill() {
        ComputedStyle style = cs();
        return paint(style.argb(StylePropertyRegistry.FILL_COLOR), paintServer(style.get(StylePropertyRegistry.FILL_IMAGE)));
    }

    @Override
    public Paint stroke() {
        ComputedStyle style = cs();
        int argb = style.get(StylePropertyRegistry.STROKE_COLOR).colors().get(0).resolve(style.get(StylePropertyRegistry.COLOR));
        return paint(argb, paintServer(style.get(StylePropertyRegistry.STROKE_IMAGE)));
    }

    /** A child has its parent's {@code currentcolor} as a colour already, so the colour is what tells. */
    private Paint paint(int argb, @Nullable String server) {
        return new Paint(argb, server, picture && argb == AMBIENT);
    }

    /** What a paint names: {@code #id} here, or {@code file.svg#id} beside this file. */
    @Nullable
    private static String paintServer(CgUiImage image) {
        String here = server(image);
        if (here != null) return here;
        // An .svg address parses as an icon
        return image instanceof CgUiImage.Icon icon && icon.source().indexOf('#') >= 0 ? icon.source() : null;
    }

    /** The id a {@code url(#id)} picture names, or null for any other picture. */
    @Nullable
    static String server(CgUiImage image) {
        return image instanceof CgUiImage.Picture picture && picture.path().startsWith("#") ? picture.path().substring(1) : null;
    }

    @Override
    public float fillOpacity() {
        return cs().get(StylePropertyRegistry.FILL_OPACITY);
    }

    @Override
    public float strokeOpacity() {
        return cs().get(StylePropertyRegistry.STROKE_OPACITY);
    }

    @Override
    public boolean evenOdd() {
        return cs().get(SvgProperties.FILL_RULE) == SvgProperties.FillRule.EVENODD;
    }

    @Override
    public float strokeWidth(float diagonal) {
        LengthPercent width = cs().get(StylePropertyRegistry.STROKE_WIDTH).at(0);
        return width.resolve(diagonal);
    }

    @Override
    public CgStrokeCap lineCap() {
        return switch (cs().get(SvgProperties.STROKE_LINECAP)) {
            case ROUND -> CgStrokeCap.ROUND;
            case SQUARE -> CgStrokeCap.SQUARE;
            default -> CgStrokeCap.BUTT;
        };
    }

    @Override
    public CgStrokeJoin lineJoin() {
        return switch (cs().get(StylePropertyRegistry.STROKE_LINEJOIN)) {
            case ROUND -> CgStrokeJoin.ROUND;
            case BEVEL -> CgStrokeJoin.BEVEL;
            default -> CgStrokeJoin.MITER;
        };
    }

    @Override
    public float miterLimit() {
        return cs().get(SvgProperties.STROKE_MITERLIMIT);
    }

    @Override
    public float[] dashes(float diagonal) {
        return cs().get(SvgProperties.STROKE_DASHARRAY).resolve(diagonal);
    }

    @Override
    public float dashOffset(float diagonal) {
        return cs().get(SvgProperties.STROKE_DASHOFFSET).resolve(diagonal);
    }

    @Override
    public boolean strokeFirst() {
        return cs().get(StylePropertyRegistry.PAINT_ORDER).strokeBeforeFill();
    }

    @Override
    public boolean clipEvenOdd() {
        return cs().get(SvgProperties.CLIP_RULE) == SvgProperties.FillRule.EVENODD;
    }

    @Override
    @Nullable
    public CgBlendMode blendMode() {
        var mode = cs().get(StylePropertyRegistry.MIX_BLEND_MODE);
        return mode == null || mode == PaintBlend.NORMAL ? null : mode.mode();
    }

    @Override
    public boolean isolated() {
        return cs().get(StylePropertyRegistry.ISOLATION) == Isolation.ISOLATE;
    }

    @Override
    public boolean overflowVisible() {
        var overflow = cs().get(StylePropertyRegistry.OVERFLOW_X);
        return overflow == Overflow.VISIBLE
                || overflow == Overflow.AUTO;
    }

    @Override
    public boolean nonScalingStroke() {
        return cs().get(SvgProperties.VECTOR_EFFECT) == SvgProperties.VectorEffect.NON_SCALING_STROKE;
    }

    @Override
    @Nullable
    public String clipPathId() {
        return cs().get(StylePropertyRegistry.CLIP_PATH).reference();
    }

    @Override
    @Nullable
    public String maskId() {
        return server(cs().get(StylePropertyRegistry.MASK_IMAGE));
    }

    @Override
    @Nullable
    public String markerStart() {
        return markerId(cs().get(SvgProperties.MARKER_START));
    }

    @Override
    @Nullable
    public String markerMid() {
        return markerId(cs().get(SvgProperties.MARKER_MID));
    }

    @Override
    @Nullable
    public String markerEnd() {
        return markerId(cs().get(SvgProperties.MARKER_END));
    }

    /** The id of {@code url(#id)} or {@code url(file.svg#id)}, or null for anything else. */
    @Nullable
    private static String markerId(@Nullable String written) {
        if (written == null || !written.regionMatches(true, 0, "url(", 0, 4) || !written.endsWith(")")) return null;
        String id = written.substring(4, written.length() - 1).trim();
        if (id.startsWith("\"") || id.startsWith("'")) id = id.substring(1, Math.max(1, id.length() - 1)).trim();
        if (id.startsWith("#")) return id.substring(1);
        return id.contains(".svg#") || id.startsWith("data:") && id.indexOf('#') > 0 ? id : null;
    }

    @Override
    public Filters filter() {
        FilterList list = cs().get(StylePropertyRegistry.FILTER);
        return new Filters() {
            @Override
            public boolean isNone() {
                return list.isNone();
            }

            @Override
            public CgFilter toCg(int currentColor, Function<String, CgFilter> byId) {
                return list.toCg(currentColor, byId);
            }

            @Override
            public List<String> references() {
                List<String> ids = new ArrayList<>();
                for (int i = 0; i < list.size(); i++) {
                    String id = list.get(i).referenceId();
                    if (id != null) ids.add(id);
                }
                return ids;
            }
        };
    }

    @Override
    public float letterSpacing() {
        return cs().get(StylePropertyRegistry.LETTER_SPACING);
    }

    @Override
    public float wordSpacing() {
        return cs().get(StylePropertyRegistry.WORD_SPACING);
    }

    @Override
    public TextAnchor textAnchor() {
        return switch (cs().get(SvgProperties.TEXT_ANCHOR)) {
            case MIDDLE -> TextAnchor.MIDDLE;
            case END -> TextAnchor.END;
            default -> TextAnchor.START;
        };
    }

    @Override
    @Nullable
    public String alignmentBaseline() {
        AlignmentBaseline value = cs().get(SvgProperties.ALIGNMENT_BASELINE);
        return value == AlignmentBaseline.BASELINE ? null : value.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    @Override
    @Nullable
    public String baselineShift() {
        String value = cs().get(SvgProperties.BASELINE_SHIFT);
        return value.equals("0") ? null : value;
    }

    @Override
    public Baseline dominantBaseline() {
        return switch (cs().get(SvgProperties.DOMINANT_BASELINE)) {
            case TEXT_BOTTOM -> Baseline.TEXT_BOTTOM;
            case ALPHABETIC -> Baseline.ALPHABETIC;
            case IDEOGRAPHIC -> Baseline.IDEOGRAPHIC;
            case MIDDLE -> Baseline.MIDDLE;
            case CENTRAL -> Baseline.CENTRAL;
            case MATHEMATICAL -> Baseline.MATHEMATICAL;
            case HANGING -> Baseline.HANGING;
            case TEXT_TOP -> Baseline.TEXT_TOP;
            default -> Baseline.AUTO;
        };
    }

    @Override
    public void applyText(CgTextDraw draw, CgFontFamily face) {
        if (textStyle == null) textStyle = new CssTextStyle();
        textStyle.applyTo(draw, face, element().getStyle().getGeneralGroup(), cs(), cs().get(StylePropertyRegistry.COLOR));
    }

    @Override
    public CgFontFamily font() {
        return elementFont().face(element());
    }

    @Override
    public int decorations() {
        // Not inherited: each element's own lines cross the text inside it
        int lines = 0;
        for (UIElement at = element(); at instanceof SvgTwin; at = at.parent() instanceof UIElement up ? up : null) {
            lines |= declared(at);
        }
        return lines;
    }

    @Override
    public int ownDecorations() {
        return declared(element());
    }

    private static int declared(UIElement element) {
        int lines = 0;
        for (TextDecorationLine line : element.computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_LINE)) {
            if (line == TextDecorationLine.UNDERLINE) lines |= UNDERLINE;
            else if (line == TextDecorationLine.OVERLINE) lines |= OVERLINE;
            else if (line == TextDecorationLine.LINE_THROUGH) lines |= LINE_THROUGH;
        }
        return lines;
    }

    @Override
    public boolean textHidden() {
        return elementFont().hidesText(element());
    }

    private ElementFont elementFont() {
        if (font == null) font = new ElementFont();
        return font;
    }

    @Override
    public int stopColor() {
        return cs().argb(SvgProperties.STOP_COLOR);
    }

    @Override
    public float stopOpacity() {
        return cs().get(SvgProperties.STOP_OPACITY);
    }

    @Override
    public int floodColor() {
        return cs().argb(SvgProperties.FLOOD_COLOR);
    }

    @Override
    public float floodOpacity() {
        return cs().get(SvgProperties.FLOOD_OPACITY);
    }

    @Override
    public int lightingColor() {
        return cs().argb(SvgProperties.LIGHTING_COLOR);
    }

    @Override
    public boolean linearRgb() {
        return cs().get(SvgProperties.COLOR_INTERPOLATION_FILTERS) == SvgProperties.Interpolation.LINEARRGB;
    }

    @Override
    public boolean alphaMask() {
        return cs().get(SvgProperties.MASK_TYPE) == SvgProperties.MaskType.ALPHA;
    }

    @Override
    public boolean rtl() {
        // `direction` inherits by the layout's own word for it
        for (UIElement at = element(); at != null; at = at.composedParent()) {
            TaffyDirection direction = at.computedStyle().get(LayoutProperties.DIRECTION);
            if (direction != TaffyDirection.INHERIT) return direction == TaffyDirection.RTL;
        }
        return false;
    }

    @Override
    public boolean bidiOverride() {
        return cs().get(WebCompat.UNICODE_BIDI).endsWith("override");
    }

    @Override
    public boolean preservesSpace() {
        var v = cs().get(StylePropertyRegistry.WHITE_SPACE);
        return v.name().startsWith("PRE") || v.name().equals("BREAK_SPACES");
    }

    @Override
    public boolean crispEdges() {
        var v = cs().get(SvgProperties.SHAPE_RENDERING);
        return v == SvgProperties.ShapeRendering.CRISPEDGES || v == SvgProperties.ShapeRendering.OPTIMIZESPEED;
    }

    @Override
    public boolean pixelated() {
        var v = cs().get(StylePropertyRegistry.IMAGE_RENDERING);
        return v == ImageRendering.PIXELATED || v == ImageRendering.CRISP_EDGES;
    }

    @Override
    public boolean linearColor() {
        return cs().get(SvgProperties.COLOR_INTERPOLATION) == SvgProperties.Interpolation.LINEARRGB;
    }

    @Override
    @Nullable
    public Boolean maskAlpha() {
        var mode = cs().get(StylePropertyRegistry.MASK_MODE).at(0);
        return mode == MaskMode.ALPHA ? Boolean.TRUE : mode == MaskMode.LUMINANCE ? Boolean.FALSE : null;
    }

    @Override
    public List<SvgMaskLayer> maskLayers(float[] fill, float[] stroke) {
        CgUiImage image = cs().get(StylePropertyRegistry.MASK_IMAGE);
        if (image == CgUiImage.NONE || server(image) != null) return List.of();
        if (images == null) images = new CgUiImagePainter();
        List<CgUiImage> list = image instanceof CgUiImage.Layers layers ? layers.layers() : List.of(image);
        List<SvgMaskLayer> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            SvgMaskLayer layer = maskLayer(list.get(i), i, fill, stroke);
            if (layer != null) out.add(layer);
        }
        return out;
    }

    /** One layer laid over the box {@code mask-origin} names, as a box's mask is; null for one that draws nothing. */
    @Nullable
    private SvgMaskLayer maskLayer(CgUiImage source, int index, float[] fill, float[] stroke) {
        if (source == CgUiImage.NONE || images.failed(source)) return null;
        ComputedStyle style = cs();
        // border-box and stroke-box are the stroke's box; the rest are the fill's
        float[] area = style.get(StylePropertyRegistry.MASK_ORIGIN).at(index) == BoxOrigin.BORDER_BOX ? stroke : fill;
        DrawableFit size = style.get(StylePropertyRegistry.MASK_SIZE).at(index);
        if (size == DrawableFit.NONE && !images.sizesItself(source)) size = DrawableFit.FILL;
        float[] tile = new float[4], step = new float[2];
        images.fit(source, area[0], area[1], area[2], area[3], size, BoxPainter.maskPosition(style, index), tile);
        BackgroundRepeat repeat = style.get(StylePropertyRegistry.MASK_REPEAT).at(index);
        BoxPainter.fitTiles(repeat, tile, step, area);
        ImageRendering rendering = style.get(StylePropertyRegistry.IMAGE_RENDERING);
        CgPaint paint = switch (source) {
            case CgUiImage.Gradient gradient -> gradient.paint(tile[2], tile[3]);
            case CgUiImage.Paint painted -> painted.paint();
            case CgUiImage.Color color -> CgPaint.color(color.argb());
            default -> images.maskBrush(source, rendering);
        };
        if (paint == null) return null;
        CgBlendMode over = style.get(StylePropertyRegistry.MASK_COMPOSITE).at(index).blend();
        return new SvgMaskLayer(paint, tile[0], tile[1], tile[2], tile[3],
                repeat.across() && step[0] != Float.MAX_VALUE ? step[0] : 0f,
                repeat.down() && step[1] != Float.MAX_VALUE ? step[1] : 0f, over);
    }

    @Nullable
    private CgUiImagePainter images;
}
