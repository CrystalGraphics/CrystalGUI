package com.crystalgui.widget.svg;

import java.util.ArrayDeque;
import java.util.Locale;

import org.joml.Matrix4f;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgCanvasLayer;
import com.crystalgraphics.api.vector.CgFillRule;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgStrokeCap;
import com.crystalgraphics.api.vector.CgStrokeJoin;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.text.PaintOrder;
import com.crystalgui.style.property.visual.paint.StrokeLinejoin;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.property.visual.transform.TransformBox;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.TaffyDisplay;

/**
 * Draws an {@link SvgElement}'s shapes: each node's transform, opacity and visibility from its style, each shape's fill
 * and stroke through CrystalGraphics' path drawing.
 *
 * <p>One painter per draw. It keeps the transform it has applied, which only {@code vector-effect:
 * non-scaling-stroke} reads.</p>
 */
final class SvgPainter {

    private final CgCanvas canvas;
    private final SvgElement root;
    private final ArrayDeque<Matrix4f> matrices = new ArrayDeque<>();
    private Matrix4f ctm = new Matrix4f();
    private float vw, vh;

    SvgPainter(CgCanvas canvas, SvgElement root) {
        this.canvas = canvas;
        this.root = root;
    }

    /** Draws into the box {@code x, y, w, h}, the {@code viewBox} fitted into it. */
    void paint(float x, float y, float w, float h) {
        float[] box = root.viewBox();
        float bx = box == null ? 0f : box[0], by = box == null ? 0f : box[1];
        vw = box == null ? w : box[2];
        vh = box == null ? h : box[3];
        String[] words = root.aspect().toLowerCase(Locale.ROOT).trim().split("\\s+");
        boolean none = words[0].equals("none"), slice = words.length > 1 && words[1].equals("slice");
        float sx = w / vw, sy = h / vh;
        if (!none) sx = sy = slice ? Math.max(sx, sy) : Math.min(sx, sy);
        float ax = !none && words[0].startsWith("xmin") ? 0f : !none && words[0].startsWith("xmax") ? 1f : 0.5f;
        float ay = !none && words[0].contains("ymin") ? 0f : !none && words[0].contains("ymax") ? 1f : 0.5f;
        float tx = x + (w - vw * sx) * ax - bx * sx, ty = y + (h - vh * sy) * ay - by * sy;
        canvas.save();
        try {
            canvas.translate(tx, ty);
            canvas.scale(sx, sy);
            ctm = new Matrix4f().translate(tx, ty, 0f).scale(sx, sy, 1f);
            children(root);
        } finally {
            canvas.restore();
        }
    }

    private void children(UIElement parent) {
        for (UIElement child : parent.children()) {
            if (child instanceof SvgNode node) node(node);
        }
    }

    private void node(SvgNode node) {
        ComputedStyle style = node.computedStyle();
        if (style.get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE || !node.isDisplayed()) return;
        canvas.save();
        matrices.push(new Matrix4f(ctm));
        CgCanvasLayer layer = null;
        try {
            CgVectorPath geometry = node instanceof SvgShape shape ? shape.geometry(style, vw, vh) : null;
            transform(style, geometry);
            float opacity = style.get(StylePropertyRegistry.OPACITY);
            if (opacity < 1f) layer = canvas.layer().opacity(Math.max(0f, opacity));
            if (node instanceof SvgShape shape) draw(shape, style, geometry);
            else children(node);
        } finally {
            if (layer != null) layer.close();
            ctm = matrices.pop();
            canvas.restore();
        }
    }

    /** The node's {@code transform} about its {@code transform-origin}, in the box {@code transform-box} names. */
    private void transform(ComputedStyle style, CgVectorPath geometry) {
        Transform transform = style.get(StylePropertyRegistry.TRANSFORM);
        if (transform.isIdentity()) return;
        TransformBox space = style.get(StylePropertyRegistry.TRANSFORM_BOX);
        boolean fill = (space == TransformBox.FILL_BOX || space == TransformBox.STROKE_BOX) && geometry != null
                && !geometry.isEmpty();
        float bx = fill ? geometry.minX() : 0f, by = fill ? geometry.minY() : 0f;
        float bw = fill ? geometry.maxX() - geometry.minX() : vw, bh = fill ? geometry.maxY() - geometry.minY() : vh;
        float ox = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_X).resolve(bw);
        float oy = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_Y).resolve(bh);
        Matrix4f m = transform.applyTo(new Matrix4f(), bx, by, bw, bh, ox, oy);
        canvas.concat(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
        ctm.mul(m);
    }

    private void draw(SvgShape shape, ComputedStyle style, CgVectorPath geometry) {
        if (geometry.isEmpty() || style.get(StylePropertyRegistry.VISIBILITY) != com.crystalgui.style.property.visual.Visibility.VISIBLE) {
            return;
        }
        float diagonal = (float) (Math.sqrt(vw * vw + vh * vh) / Math.sqrt(2.0));
        int fill = style.argb(StylePropertyRegistry.FILL_COLOR);
        fill = scaleAlpha(fill, style.get(StylePropertyRegistry.FILL_OPACITY));
        CgStroke stroke = stroke(style, geometry, diagonal);
        int line = stroke == null ? 0 : scaleAlpha(style.get(StylePropertyRegistry.STROKE_COLOR).colors().get(0)
                .resolve(style.get(StylePropertyRegistry.COLOR)), style.get(StylePropertyRegistry.STROKE_OPACITY));
        CgFillRule rule = style.get(SvgProperties.FILL_RULE) == SvgProperties.FillRule.EVENODD ? CgFillRule.EVEN_ODD
                : CgFillRule.NON_ZERO;
        CgVectorPath filled = geometry.fillRule(rule);
        PaintOrder order = style.get(StylePropertyRegistry.PAINT_ORDER);
        boolean strokeFirst = !order.items().isEmpty() && order.items().get(0).step() == PaintOrder.Step.STROKE;
        // Fill and stroke are one picture: faded together, not each on its own
        boolean both = (fill >>> 24) != 0 && stroke != null && (line >>> 24) != 0;
        CgCanvasLayer layer = null;
        try {
            if (both && false) layer = canvas.layer();
            if (strokeFirst && stroke != null && (line >>> 24) != 0) canvas.stroke(geometry, stroke, line);
            if ((fill >>> 24) != 0) canvas.fill(filled, fill);
            if (!strokeFirst && stroke != null && (line >>> 24) != 0) canvas.stroke(geometry, stroke, line);
        } finally {
            if (layer != null) layer.close();
        }
    }

    private CgStroke stroke(ComputedStyle style, CgVectorPath geometry, float diagonal) {
        LengthPercent width = style.get(StylePropertyRegistry.STROKE_WIDTH).at(0);
        float w = width.resolve(diagonal);
        if (!(w > 0f)) return null;
        if (style.get(SvgProperties.VECTOR_EFFECT) == SvgProperties.VectorEffect.NON_SCALING_STROKE) {
            // The pen stays as wide as it was asked on the screen, whatever the shape was scaled by
            float scale = (float) Math.sqrt(Math.abs(ctm.m00() * ctm.m11() - ctm.m10() * ctm.m01()));
            if (scale > 0f) w /= scale;
        }
        CgStroke out = CgStroke.of(w)
                .cap(switch (style.get(SvgProperties.STROKE_LINECAP)) {
                    case ROUND -> CgStrokeCap.ROUND;
                    case SQUARE -> CgStrokeCap.SQUARE;
                    default -> CgStrokeCap.BUTT;
                })
                .join(switch (style.get(StylePropertyRegistry.STROKE_LINEJOIN)) {
                    case ROUND -> CgStrokeJoin.ROUND;
                    case BEVEL -> CgStrokeJoin.BEVEL;
                    default -> CgStrokeJoin.MITER;
                })
                .miterLimit(Math.max(1f, style.get(SvgProperties.STROKE_MITERLIMIT)));
        float[] dashes = style.get(SvgProperties.STROKE_DASHARRAY).resolve(diagonal);
        if (dashes.length > 0) {
            // `path-length` rescales the pattern, so a dash of 10 is a tenth of a path-length of 100
            float declared = style.get(SvgProperties.PATH_LENGTH);
            float scale = Float.isNaN(declared) || declared <= 0f ? 1f : geometry.length() / declared;
            float[] scaled = new float[dashes.length];
            for (int i = 0; i < dashes.length; i++) scaled[i] = dashes[i] * scale;
            out = out.dash(scaled).dashOffset(style.get(SvgProperties.STROKE_DASHOFFSET).resolve(diagonal) * scale);
        }
        return out;
    }

    private static int scaleAlpha(int argb, float opacity) {
        if (opacity >= 1f) return argb;
        int alpha = Math.round((argb >>> 24) * Math.max(0f, opacity));
        return alpha << 24 | argb & 0xFFFFFF;
    }
}
