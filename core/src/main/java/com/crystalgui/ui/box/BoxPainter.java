package com.crystalgui.ui.box;

import org.joml.Vector2f;
import com.crystalgui.core.data.Transform2D;
import org.joml.Matrix3f;
import org.joml.Vector4f;
import java.util.function.Consumer;
import java.util.Set;
import java.util.HashSet;
import com.crystalgui.ui.dom.ViewTransition;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgraphics.api.canvas.CgFrameHold;
import com.crystalgui.style.property.visual.AcceptedProperties;
import com.crystalgui.style.property.visual.BoxReflect;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.property.visual.LayerList;
import com.crystalgui.style.property.visual.BackgroundAttachment;
import com.crystalgui.style.property.visual.backdrop.BackdropFilterValue;
import com.crystalgui.style.property.visual.border.BorderStyle;
import com.crystalgui.style.property.visual.OutlineStyle;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.property.visual.stacking.Isolation;
import com.crystalgui.style.property.visual.paint.PaintBlendList;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;
import com.crystalgraphics.api.material.CgMaterialInterface;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgraphics.api.paint.CgPaint;
import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.variable.CgVar;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.canvas.CgCanvasBox;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPaintChunk;
import com.crystalgraphics.api.paint.effect.CgShadow;
import com.crystalgui.style.property.visual.shadow.Shadow;
import com.crystalgraphics.api.canvas.CgCanvasLayer;
import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.api.vector.CgFillRule;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.canvas.CgPictureField;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.InkOverflow;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.util.trace.CgChannels;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.Surface;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.BorderShape;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.MaskClip;
import com.crystalgui.style.property.visual.MaskMode;
import com.crystalgui.style.property.visual.BackgroundRepeat;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.property.visual.border.CornerShape;
import com.crystalgui.style.property.visual.border.CornerShapeProperties;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.image.MaskComposite;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import dev.vfyjxf.taffy.geometry.FloatRect;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import org.joml.Matrix4f;

/**
 * The paint pass over a {@link BoxTree}: every box in paint order, each drawn in its OWN space with the canvas's
 * transform set from the matrix layout composed, so the picture and the hit-test read one definition of where a box
 * is, and nothing here writes a matrix anything else will read.
 *
 * <p>A box's transform is {@code base x localToWorld}, where {@code base} is the canvas's transform when the paint
 * began (the surface's) carried into whatever node the box is drawn in; a thumbnail is a second box with a second
 * matrix (5.4).</p>
 *
 * <p>The box model is the painter's: background (fill and border together, under the children as CSS stacks them),
 * then the node's {@link UIElement#paintContent content}, the children, the node's
 * {@link UIElement#paintDecoration decoration}, {@code overlay}, and {@code outline} last. A fractional
 * {@code opacity} is a canvas layer, or folded into the draw where nothing overlaps; {@code overflow} is a canvas clip,
 * rounded to the padding box; a {@code mask} drawable masks a layer. The drawables and the compositing are the
 * canvas's: this class only decides what is drawn where.</p>
 *
 * <h3>The children are painted in CSS's stacking order</h3>
 *
 * <p>A {@linkplain Box#isStackingContext stacking context} paints, after its own background, its negative
 * {@code z-index} boxes, then its normal flow, then its {@code auto}/{@code 0} and positive boxes (CSS 2.1
 * Appendix E, from its {@link StackingOrder}). A box that is not one paints its normal flow alone: its z-ordered
 * descendants are the context's to paint, clipped on the way by every box between the two. Hit-testing searches
 * the same order backwards. @see Box#hitTest</p>
 */
public final class BoxPainter {

    private static final int WHITE = 0xFFFFFFFF;

    private static final CgVar.Bool KEEP_FILTERED = CgVar.bool("crystalgui.paint.keepFiltered", true, CgVar.DEV,
            "A filtered element that did not change shows its kept picture. Off: it is filtered every frame.");
    /* A picture is 8 bytes a pixel: past this it is filtered each frame rather than held */
    private static final int MOST_KEPT_PIXELS = 1 << 22, MOST_KEPT_SIDE = 4096;

    private static final CgVar.Bool CULL = CgVar.bool("crystalgui.paint.cull", true, CgVar.DEV,
            "Skips a subtree whose ink lies wholly outside the clip (Blink's cull rect). Off: everything paints.");
    /** Read once: a moved box's node is recorded with it, and a frame half with nodes would place it twice. */
    private static final CgVar.Bool NODES = CgVar.bool("crystalgui.paint.nodes", true, CgVar.DEV | CgVar.RESTART,
            "Records a moved box or a scroll under a node the compositor moves. Off: no node and no surface.");
    private static final CgVar.Bool REPLAY_CHECK = CgVar.bool("crystalgui.paint.replayCheck", false, CgVar.DEV,
            "Paints a segment whose key holds anyway and compares it with what it kept, naming once a box that"
                    + " drew otherwise under an unchanged key.");

    /** One per {@link BoxTree}: the scratch below is the tree's, so two documents can paint at once. */
    BoxPainter() {
    }

    /** Paints the whole tree under the canvas's transform as the surface transform. */
    void paint(BoxTree tree, CgUiPaintContext ctx) {
        Box root = tree.root();
        if (root == null) return;
        List<ViewTransition> transitions = root.node() instanceof UIDocument document ? document.viewTransitions() : List.of();
        // An element a view transition shows by its picture is not drawn where it lies
        Set<Box> hidden = null;
        for (ViewTransition transition : transitions) {
            Set<Box> some = transition.hiddenBoxes();
            if (some == null) continue;
            if (hidden == null) hidden = some;
            else hidden.addAll(some);
        }
        ViewTransition.Capture rootLive = rootLive(transitions);
        if (rootLive == null) {
            leftOut = hidden;
            paintBox(root, ctx, baseOf(ctx), true);
            leftOut = null;
        }
        for (ViewTransition transition : transitions) {
            photograph(transition, ctx);
            redraw(transition, ctx, tree);
        }
        // The page went into the root's new picture, so the screen gets the transition's own elements, over it
        if (rootLive != null) {
            for (ViewTransition transition : transitions) {
                Box overlay = tree.boxOf(transition.overlay());
                if (overlay != null) paintBox(overlay, ctx, baseOf(ctx), true);
            }
        }
    }

    /** The root's capture where the page is drawn into its new picture, or null where it is drawn to the screen. */
    @Nullable
    private static ViewTransition.Capture rootLive(List<ViewTransition> transitions) {
        for (ViewTransition transition : transitions) {
            for (ViewTransition.Capture capture : transition.liveCaptures()) {
                if (capture.isRoot()) return capture;
            }
        }
        return null;
    }

    /** Boxes left out of the picture being taken: each has a picture of its own. */
    @Nullable
    private Set<Box> leftOut;

    /** Takes each picture a view transition is waiting for: the box alone, at its own size, composited nowhere. */
    private void photograph(ViewTransition transition, CgUiPaintContext ctx) {
        List<ViewTransition.Capture> pending = transition.pending();
        if (pending.isEmpty()) return;
        Set<Box> named = new HashSet<>();
        for (ViewTransition.Capture capture : pending) {
            Box box = capture.element() == null ? null : capture.element().box();
            if (box != null) named.add(box);
        }
        CgCanvas canvas = ctx.canvas();
        for (ViewTransition.Capture capture : pending) {
            Box box = capture.element() == null ? null : capture.element().box();
            if (box == null || capture.picture() == null) continue;
            Matrix4f world = box.localToWorld();
            Matrix4f base = new Matrix4f().translation(-world.m30(), -world.m31(), 0f);
            canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
            try (CgKeptLayer.Walk walk = canvas.kept(capture.picture(), 0f, 0f, box.width, box.height, 1L)) {
                walk.opacity(0f);
                if (walk.draws()) {
                    named.remove(box);
                    leftOut = named;
                    ctx.withoutRetention(() -> paintBox(box, ctx, base, true));
                    leftOut = null;
                    named.add(box);
                }
            } finally {
                canvas.restore();
            }
        }
        transition.photographed();
    }

    /** Draws again, from the elements as they are now, each new picture of a view transition that is running. */
    private void redraw(ViewTransition transition, CgUiPaintContext ctx, BoxTree tree) {
        List<ViewTransition.Capture> live = transition.liveCaptures();
        if (live.isEmpty()) return;
        Set<Box> named = new HashSet<>();
        for (ViewTransition.Capture capture : transition.allCaptures()) {
            Box box = capture.element() == null ? null : capture.element().box();
            if (box != null) named.add(box);
        }
        CgCanvas canvas = ctx.canvas();
        Box overlay = tree.boxOf(transition.overlay());
        for (ViewTransition.Capture capture : live) {
            Box box = capture.element().box();
            if (capture.isRoot() && overlay != null) named.add(overlay);
            Matrix4f world = box.localToWorld();
            Matrix4f base = new Matrix4f().translation(-world.m30(), -world.m31(), 0f);
            canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
            try (CgKeptLayer.Walk walk = canvas.kept(capture.live(), 0f, 0f, box.width, box.height, ++liveRevision)) {
                walk.opacity(0f);
                if (walk.draws()) {
                    named.remove(box);
                    leftOut = named;
                    ctx.withoutRetention(() -> paintBox(box, ctx, base, true));
                    leftOut = null;
                    named.add(box);
                }
            } finally {
                canvas.restore();
            }
        }
    }

    /** A number no walk of a view transition's live picture has had, so each frame draws it again. */
    private long liveRevision = 1L << 20;

    /**
     * Paints ONE box and what it hosts, under the canvas's transform as the surface transform.
     *
     * <p>For a caller drawing a subtree somewhere other than where it lives: a window photographing itself, a preview.
     * Nothing about the boxes is changed by it: the transform is {@code base x localToWorld}, computed per box and
     * never written back, so drawing a subtree a second time cannot disturb where hit-testing thinks it is.</p>
     *
     * <p>A LIVE second copy wants {@link BoxTree#mirror} instead, which lays the subtree out again and gives the copy
     * boxes of its own; this is for a one-shot the caller owns.</p>
     */
    public static void paintSubtree(Box box, CgUiPaintContext ctx) {
        BoxPainter painter = box.tree().painter;
        Matrix4f base = baseOf(ctx);
        // @see CgUiPaintContext#withoutRetention -- a copy drawn at other coordinates must not become what the live
        // tree thinks it last painted. AS A CONTEXT whether or not it is one: a subtree drawn alone paints all of it.
        ctx.withoutRetention(() -> painter.paintBox(box, ctx, base, true));
    }

    /** The canvas's transform now as a base. Once a paint. */
    private static Matrix4f baseOf(CgUiPaintContext ctx) {
        float[] t = ctx.canvas().transform(new float[6]);
        return new Matrix4f().m00(t[0]).m01(t[1]).m10(t[2]).m11(t[3]).m30(t[4]).m31(t[5]);
    }

    /** Sets the canvas's transform to {@code m}'s affine part. */
    private static void pose(CgCanvas canvas, Matrix4f m) {
        float w = m.m33();
        if (w == 1f || w == 0f) canvas.setTransform(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
        else canvas.setTransform(m.m00() / w, m.m01() / w, m.m10() / w, m.m11() / w, m.m30() / w, m.m31() / w);
    }

    /** How many projected layers are open: world bounds mean nothing inside one. */
    private int projecting;

    private final Matrix4f tilt = new Matrix4f();

    /**
     * A box whose plane is in perspective: drawn flat into a layer, in its own units, and shown through the
     * perspective. Under {@code preserve-3d} only what it draws itself goes in its plane: each child is placed in the
     * same space and projected in its own right.
     */
    private void paintProjected(Box box, CgUiPaintContext ctx, Matrix4f base, boolean asContext, float opacity) {
        Matrix4f at = new Matrix4f(base).mul(box.localToWorld());
        Matrix3f placement = new Matrix3f(at.m00(), at.m01(), at.m03(), at.m10(), at.m11(), at.m13(), at.m30(),
                at.m31(), at.m33());
        boolean deep = box.preserves3d();
        float[] reach = {box.localInkL, box.localInkT, box.localInkR, box.localInkB};
        if (!deep && !box.clips()) reachOf(box, box, reach);
        CgCanvas canvas = ctx.canvas();
        UIElement node = box.node();
        ComputedStyle style = node.computedStyle();
        if (!deep) {
            // Its opacity is the picture's, so a fade leaves the picture as it is
            boolean kept = inKeptPlane(box, ctx, placement, reach, false, opacity,
                    inner -> paintBoxIn(box, ctx, inner, asContext, 1f, true));
            if (!kept) {
                inPlane(box, ctx, placement, reach, inner -> paintBoxIn(box, ctx, inner, asContext, opacity, false));
            }
            return;
        }
        Radii radii = radiiOf(style, box.width(), box.height(), new Radii());
        boolean shown = !box.turnedAway();
        Consumer<Matrix4f> before = inner -> {
            pose(canvas, poseScratch.set(inner).mul(box.localToWorld()));
            paintOwnBefore(box, style, node, ctx, radii, true);
        };
        Consumer<Matrix4f> after = inner -> {
            pose(canvas, poseScratch.set(inner).mul(box.localToWorld()));
            paintOwnAfter(box, style, node, ctx);
        };
        if (shown && !inKeptPlane(box, ctx, placement, reach, false, 1f, before)) {
            inPlane(box, ctx, placement, reach, before);
        }
        paintChildren(box, ctx, base, false, asContext);
        if (shown && !inKeptPlane(box, ctx, placement, reach, true, 1f, after)) {
            inPlane(box, ctx, placement, reach, after);
        }
    }

    /**
     * As {@link #inPlane}, into a picture kept across frames and drawn again only when the box paints differently, so a
     * still page under a moving picture, or a card being turned, costs a composite. False, having drawn nothing, for a
     * box that may change unseen, or whose drawing needs what is behind it.
     */
    private boolean inKeptPlane(Box box, CgUiPaintContext ctx, Matrix3f placement, float[] reach, boolean over,
                                float opacity, Consumer<Matrix4f> draw) {
        if (!(reach[2] > reach[0] && reach[3] > reach[1])) return true;
        if (!box.retainable() || box.hasBackdrop() || box.fadesOnCompositor()
                || blendOf(box.node().computedStyle()) != PaintBlend.NORMAL) {
            return false;
        }
        Surface surface = ctx.plane(box.planeKey(over));
        if (surface == null) return false;
        CgCanvas canvas = ctx.canvas();
        canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
        CgKeptLayer.Walk outer = walking;
        projecting++;
        // Its draws are placed in no surface: the whole picture is drawn, and the composite places itself
        walking = null;
        try (CgKeptLayer.Walk walk = surface.walk(ctx, box, box.innerRevision(), ctx.replayEpoch(),
                box.tree().stackingEpoch(), reach[0], reach[1], reach[2], reach[3], placement)) {
            if (walk == null) return true;
            walk.opacity(opacity);
            if (walk.draws()) {
                Matrix4f inner = baseOf(ctx).mul(box.worldToLocal());
                ctx.withoutRetention(() -> draw.accept(inner));
            }
        } finally {
            walking = outer;
            projecting--;
            canvas.restore();
        }
        return true;
    }

    /** {@code draw} in {@code box}'s plane, given the base that carries world coordinates into it. */
    private void inPlane(Box box, CgUiPaintContext ctx, Matrix3f placement, float[] reach, Consumer<Matrix4f> draw) {
        float width = reach[2] - reach[0], height = reach[3] - reach[1];
        if (!(width > 0f && height > 0f)) return;
        CgCanvas canvas = ctx.canvas();
        canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
        projecting++;
        try (CgCanvasLayer plane = canvas.projectedLayer(reach[0], reach[1], width, height, placement)) {
            Matrix4f inner = baseOf(ctx).mul(box.worldToLocal());
            ctx.withoutRetention(() -> draw.accept(inner));
        } finally {
            projecting--;
            canvas.restore();
        }
    }

    /** Grows {@code reach}, in {@code plane}'s units, by what {@code box}'s descendants draw. */
    private static void reachOf(Box plane, Box box, float[] reach) {
        for (Box child : box.hosted) {
            if (child.layoutHidden) continue;
            Matrix4f into = new Matrix4f(plane.worldToLocal()).mul(child.localToWorld());
            Vector4f p = new Vector4f();
            for (int corner = 0; corner < 4; corner++) {
                into.transform(p.set((corner & 1) == 0 ? child.localInkL : child.localInkR,
                        (corner & 2) == 0 ? child.localInkT : child.localInkB, 0f, 1f));
                if (!Transform2D.flat(p)) continue;
                reach[0] = Math.min(reach[0], p.x);
                reach[1] = Math.min(reach[1], p.y);
                reach[2] = Math.max(reach[2], p.x);
                reach[3] = Math.max(reach[3], p.y);
            }
            if (!child.clips()) reachOf(plane, child, reach);
        }
    }

    /**
     * One box and what it paints. {@code asContext}: its stacking context's lists as well as its normal flow, true for
     * a stacking context and for the root of a paint.
     */
    private static final int SEGMENT_KEY = CgTrace.name("segment:key"), SEGMENT_REPLAY = CgTrace.name("segment:replay"),
            SEGMENT_RECORD = CgTrace.name("segment:record"), SEGMENT_KEEP = CgTrace.name("segment:keep"),
            SEGMENT_PLACE = CgTrace.name("segment:place");

    private void paintBox(Box box, CgUiPaintContext ctx, Matrix4f base, boolean asContext) {
        if (!CgTrace.isEnabled(UiTrace.PAINT) && !CgTrace.isEnabled(CgChannels.GPU_PASSES)) {
            paintBoxNow(box, ctx, base, asContext);
            return;
        }
        String label = layerLabel(box.node());
        String outer = ctx.canvas().traceOwner(label);
        long t = CgTrace.stamp(UiTrace.PAINT);
        try {
            paintBoxNow(box, ctx, base, asContext);
        } finally {
            CgTrace.zoneDone(UiTrace.PAINT, "paint:" + label, t);
            ctx.canvas().traceOwner(outer);
        }
    }

    /**
     * Whether nothing of {@code box} can show: never one whose picture is shown elsewhere, wherever it is here, nor one
     * the compositor is moving.
     */
    private boolean outOfView(Box box, CgUiPaintContext ctx, Matrix4f base) {
        if (!CULL.get() || box.animatesOnCompositor()
                || box.node() instanceof Surface.Owner owner && owner.shownAsPicture()) return false;
        inkThrough(box, base);
        return ctx.canvas().outsideClip(ink[0], ink[1], ink[2], ink[3]);
    }

    private void paintBoxNow(Box box, CgUiPaintContext ctx, Matrix4f base, boolean asContext) {
        UiSequence.checkpoint();
        if (box.layoutHidden || leftOut != null && leftOut.contains(box)) return;
        // NOTHING OF IT CAN SHOW: a row scrolled past its list's edge draws nothing the clip would keep. Asked first, as most
        // of a long page is out of view and its style need not be read
        if (projecting == 0 && outOfView(box, ctx, base)) {
            CgTrace.add(UiTrace.FRAME, "culled", 1);
            return;
        }
        // ITS DRAWING, where a picture would be soft: painted into a chunk another frame replays
        if (!recording && box.node() instanceof Surface.Owner recorded && recorded.wantsRecording()) {
            record(box, ctx, base, asContext, recorded);
            return;
        }
        // ONLY ITS PICTURE: a minimised window a preview shows, drawn as at rest whatever its last animation left
        if (box.node() instanceof Surface.Owner pictured && pictured.pictureOnly()) {
            Matrix4f own = new Matrix4f(base);
            if (box.isTransformed()) own.mul(box.restToWorld()).mul(new Matrix4f(box.localToWorld()).invert());
            paintSurface(box, ctx, own, null, null, asContext, 1f, false);
            return;
        }
        float opacity = box.opacity();
        // Unseen, unless the compositor fades it in: then it is painted, as Chromium paints an element whose opacity
        // animation the compositor plays, so the fade has something to show
        if (opacity <= 0f && !box.fadesOnCompositor()) return;
        if (box.turnedAway() && !box.preserves3d()) return;
        // IN PERSPECTIVE, as seen from what is being drawn into: the canvas only places a picture of it
        if (box.spatial) {
            tilt.set(base).mul(box.localToWorld());
            if (Math.abs(tilt.m03()) * box.width() + Math.abs(tilt.m13()) * box.height() > 1e-4f * Math.abs(tilt.m33())) {
                paintProjected(box, ctx, base, asContext, opacity);
                return;
            }
        }
        // A BOX A COMPOSITOR MOVES (`will-change: transform`) is drawn in its own space, under a node at its corner at
        // rest, rounded to whole pixels: a move is the node's value.
        if (NODES.get() && projecting == 0 && box.willChangeTransform()) {
            Matrix4f origin = nodeOrigin.set(base).mul(box.localToWorld());
            movedWorld.set(origin);
            if (box.isTransformed()) origin.set(base).mul(box.restToWorld());
            float x = Math.round(origin.m30()), y = Math.round(origin.m31());
            CgCanvas canvas = ctx.canvas();
            canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
            try {
                Matrix4f inner = new Matrix4f(base).translateLocal(-x, -y, 0f);
                // Its pose at rest in the node, and what turns it from there: a kept picture is drawn at the first and
                // composited through the second, so a turn moves nothing in it
                Matrix4f rest = null, turn = null, unturned = inner;
                int node;
                if (box.isTransformed()) {
                    // DRAWN FROM ITS REST, the move on the node: glyphs snap to the pose they are recorded under, so drawn
                    // at each frame's transform they stepped against the edges. A compositor's flight is drawn unscaled
                    // and scaled there, as Chromium holds a layer's raster scale through a transform animation. A scale
                    // within half a pixel of 1 is drawn as 1. The node is a whole-pixel translation: a layer cannot open
                    // in a scaled node, and one inside is floored with it
                    Matrix4f delta = nodeDelta.set(movedWorld).mul(origin.invert(nodeRestInverse));
                    float extent = Math.max(box.width(), box.height()) * Math.max(Math.abs(origin.m00()), Math.abs(origin.m11()));
                    float a = delta.m00(), b = delta.m01(), c = delta.m10(), d = delta.m11();
                    if (box.animatesOnCompositor()
                            || (Math.abs(a - 1f) + Math.abs(b) + Math.abs(c) + Math.abs(d - 1f)) * extent < 0.5f) {
                        a = d = 1f;
                        b = c = 0f;
                    }
                    float toX = delta.m00() * x + delta.m10() * y + delta.m30(), toY = delta.m01() * x + delta.m11() * y + delta.m31();
                    float nodeX = Math.round(toX), nodeY = Math.round(toY);
                    node = canvas.movable(1f, 0f, 0f, 1f, nodeX, nodeY);
                    rest = new Matrix4f(origin).translateLocal(-x, -y, 0f);
                    inner.mul(box.restToWorld()).mul(nodeRestInverse.set(box.localToWorld()).invert());
                    if (a != 1f || b != 0f || c != 0f || d != 1f) {
                        // With what the node's rounding dropped, or a turning box shakes by half a pixel
                        turn = new Matrix4f().m00(a).m01(b).m10(c).m11(d).m30(toX - nodeX).m31(toY - nodeY);
                        inner = new Matrix4f(turn).mul(inner);
                    }
                    box.noteMovedNode(node, ctx.frameId(), movedWorld, x, y, turn);
                } else {
                    node = canvas.movable(1f, 0f, 0f, 1f, x, y);
                    box.noteMovedNode(node, ctx.frameId(), movedWorld, x, y, null);
                }
                // Recorded whole: its animation moves it on screen with nothing drawn again
                if (box.animatesOnCompositor()) canvas.uncull();
                // GLASS IN IT: drawn into the frame as any box, where its backdrop is the frame behind it -- a surface
                // holds only the box. Unless its picture is all that is shown of it
                Surface.Owner owner = box.node() instanceof Surface.Owner o ? o : null;
                boolean inFrame = box.hasBackdrop() && (owner == null || !owner.shownAsPicture());
                // A surface holds only the box: a blend mode has to be drawn where what it blends with is
                inFrame |= blendOf(box.node().computedStyle()) != PaintBlend.NORMAL;
                // Moved by an animation alone, and faded per draw where it fades at all: drawn in place under its node,
                // as Chromium draws a layer with no render surface. A surface of its own costs a pass and a picture
                inFrame |= owner == null && !box.keepsPicture() && (!box.fadesOnCompositor()
                        || foldsOpacity(box, box.node().computedStyle(), box.node()));
                if (inFrame || !paintSurface(box, ctx, unturned, rest, turn, asContext, opacity, true)) {
                    paintBoxIn(box, ctx, inner, asContext, opacity, false);
                }
                // ITS PICTURE TOO, while something wants it: drawn beside the frame, with only itself behind its glass.
                if (inFrame && owner != null && owner.wantsPicture()) {
                    paintSurface(box, ctx, unturned, rest, turn, asContext, opacity, false);
                }
            } finally {
                canvas.restore();
            }
            return;
        }
        paintBoxIn(box, ctx, base, asContext, opacity, false);
        reflect(box, ctx, base, opacity);
    }

    private boolean reflecting;

    /**
     * {@code -webkit-box-reflect}: the box drawn again, mirrored, in a layer a gradient mask fades. The copy is a
     * one-shot like {@link #paintSubtree}: nothing it draws is kept.
     */
    private void reflect(Box box, CgUiPaintContext ctx, Matrix4f base, float opacity) {
        if (reflecting) return;
        BoxReflect reflection = box.node().computedStyle().get(BoxReflect.PROPERTY);
        if (reflection.isNone()) return;
        float w = box.width(), h = box.height();
        if (!(w > 0f) || !(h > 0f)) return;
        boolean across = reflection.direction() == BoxReflect.Direction.LEFT || reflection.direction() == BoxReflect.Direction.RIGHT;
        float gap = reflection.offset().resolve(across ? w : h);
        Matrix4f toWorld = box.localToWorld();
        // In the box's own space
        Matrix4f mirror = new Matrix4f();
        switch (reflection.direction()) {
            case BELOW -> { mirror.translate(0f, 2f * h + gap, 0f).scale(1f, -1f, 1f); }
            case ABOVE -> { mirror.translate(0f, -gap, 0f).scale(1f, -1f, 1f); }
            case RIGHT -> { mirror.translate(2f * w + gap, 0f, 0f).scale(-1f, 1f, 1f); }
            default -> { mirror.translate(-gap, 0f, 0f).scale(-1f, 1f, 1f); }
        }
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        reflecting = true;
        try {
            // Opened under the mirror, so the mask is placed on the box and flips with it, as Chromium's does
            pose(canvas, poseScratch.set(base).mul(toWorld).mul(mirror));
            CgCanvasLayer layer = canvas.layer(0f, 0f, w, h);
            try {
                if (reflection.mask() instanceof CgUiImage.Gradient gradient) layer.mask(gradient.paint(w, h));
                Matrix4f mirrored = new Matrix4f(base).mul(toWorld).mul(mirror).mul(new Matrix4f(toWorld).invert());
                pose(canvas, mirrored);
                Matrix4f copyBase = baseOf(ctx);
                ctx.withoutRetention(() -> paintBox(box, ctx, copyBase, true));
            } finally {
                layer.close();
            }
        } finally {
            reflecting = false;
            canvas.restore();
        }
    }

    /** How far past a whole pixel a surface's region may land and still round to it. */
    private static final float REGION_SLACK = 1e-3f;

    /** The kept-layer walk drawing lands in now, while a surface is being drawn; null otherwise. */
    @Nullable
    private CgKeptLayer.Walk walking;

    /**
     * A box the compositor moves, drawn into its surface and composited from it under its node, its opacity and any
     * compositor fade applied there: false, having drawn nothing, where it has none. {@code composite} false draws its
     * picture alone, composited nowhere: the frame has the box already.
     *
     * @param base what its world is drawn through, its own {@code transform} undone
     * @param rest its pose at rest where it has a {@code transform}, else null
     * @param turn what its picture is composited through, or null: never drawn into it
     */
    private boolean paintSurface(Box box, CgUiPaintContext ctx, Matrix4f base, @Nullable Matrix4f rest,
                                 @Nullable Matrix4f turn, boolean asContext, float opacity, boolean composite) {
        if (rest == null) {
            inkThrough(box, base);
        } else {
            // Its ink is bounded as it stands, turned: taken back, that is bigger than what it paints and another size
            // at each angle
            box.tree().restInk(box, ink);
            boundsThrough(ink[0], ink[1], ink[2], ink[3], rest);
        }
        // Whole pixels, out: a region that moves in its last bits never holds its picture
        float x0 = (float) Math.floor(ink[0] + REGION_SLACK), y0 = (float) Math.floor(ink[1] + REGION_SLACK);
        float x1 = (float) Math.ceil(ink[2] - REGION_SLACK), y1 = (float) Math.ceil(ink[3] - REGION_SLACK);
        // KEYED BY ITS NODE, so a window shown again finds its picture; a mirror's box is not its node's.
        Object key = box.node().box() == box ? box.node() : box;
        Surface surface = ctx.surface(key, x0, y0, x1, y1);
        if (surface == null) return false;
        if (!box.retainable()) surface.walkAgain();
        CgCanvas canvas = ctx.canvas();
        boolean fades = composite && turn == null && box.animatesOnCompositor();
        canvas.save();
        try {
            int fade = fades ? canvas.fader(opacity) : 0;
            canvas.setTransform(1f, 0f, 0f, 1f, 0f, 0f);
            CgKeptLayer.Walk outer = walking;
            try (CgKeptLayer.Walk walk = surface.walk(ctx, box, box.innerRevision(), ctx.replayEpoch(),
                    box.tree().stackingEpoch(), x0, y0, x1, y1)) {
                // A turned box composites below, through its turn; a picture alone composites nowhere
                walk.opacity(!composite || turn != null ? 0f : fades ? 1f : opacity);
                if (walk.draws()) {
                    walking = walk;
                    try {
                        // Text still generating leaves the layer's shown picture standing and walks it again next frame
                        paintBoxIn(box, ctx, base, asContext, 1f, true);
                    } finally {
                        walking = outer;
                    }
                    // ITS PICTURE: the border box in the kept picture, whose corner is the walk's.
                    boundsThrough(0f, 0f, box.width(), box.height(), surfaceScratch.set(base).mul(box.localToWorld()));
                    // ...or all it painted, for an owner shown past that box
                    if (box.node() instanceof Surface.Owner shown && shown.picturesInk()) {
                        surface.picturedFrom(x0 - ink[0], y0 - ink[1]);
                        surface.pictured(x0 - walk.x(), y0 - walk.y(), x1 - walk.x(), y1 - walk.y(), box.width(), box.height());
                    } else {
                        surface.picturedFrom(0f, 0f);
                        surface.pictured(ink[0] - walk.x(), ink[1] - walk.y(), ink[2] - walk.x(), ink[3] - walk.y(),
                                box.width(), box.height());
                    }
                }
            }
            if (composite && turn != null) {
                if (outer != null) {
                    boundsThrough(x0, y0, x1, y1, turn);
                    box.layerPlacement().place(outer, ink[0], ink[1], ink[2] - ink[0], ink[3] - ink[1]);
                }
                pose(canvas, turn);
                canvas.opacity(opacity);
                surface.composite(ctx);
            }
            if (composite) box.noteFadedNode(fade, ctx.frameId());
        } finally {
            canvas.restore();
        }
        return true;
    }

    private boolean recording;

    /* The box and everything in it drawn into a portable chunk, nothing of it kept in surfaces */
    private void record(Box box, CgUiPaintContext ctx, Matrix4f base, boolean asContext, Surface.Owner owner) {
        CgPaintChunk drawn = new CgPaintChunk();
        CgCanvas canvas = ctx.canvas();
        Matrix4f at = new Matrix4f(base).mul(box.localToWorld());
        recording = true;
        try {
            ctx.withoutRetention(() -> {
                canvas.save();
                canvas.setTransform(1f, 0f, 0f, 1f, 0f, 0f);
                // The whole window: what replays it may show more than this frame is large
                canvas.uncull();
                canvas.beginPortableChunk();
                try {
                    paintBoxIn(box, ctx, base, asContext, 1f, true);
                } finally {
                    canvas.endChunk(drawn);
                    canvas.restore();
                }
            });
        } finally {
            recording = false;
        }
        owner.recorded(drawn, at.m30(), at.m31());
    }

    private final Matrix4f surfaceScratch = new Matrix4f();
    /** What the sliding boxes being painted have done to the world since they rested, while {@link #travelling}. */
    private final Matrix4f travel = new Matrix4f();
    private boolean travelling;

    /**
     * {@link #paintBox} once it is known to paint, in the node it draws in. {@code surface}: drawn into its own
     * surface, whose composite takes its opacity and fade, so it opens no group layer for either.
     */
    private void paintBoxIn(Box box, CgUiPaintContext ctx, Matrix4f base, boolean asContext, float opacity,
                            boolean surface) {
        UIElement node = box.node();
        ComputedStyle style = node.computedStyle();
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
        UIElement outer = ctx.paintingElement();
        ctx.paintingElement(node);
        if (box.isTransformed()) transforms++;
        canvas.pixelSnap(onWholePixels(box));
        // Its text, and its children's, is sized and snapped where it rests and travels from there. Not a will-change
        // box: that is recorded at rest and moved as a picture
        boolean wasTravelling = travelling;
        Matrix4f travelBefore = null;
        boolean tweened = !box.willChangeTransform() && box.transformMoving();
        if (!box.willChangeTransform() && (tweened || node.document().styles().animations().sliding(node))) {
            if (box.travelled == null) {
                box.travelled = new Matrix4f();
                box.travelBefore = new Matrix4f();
            }
            Matrix4f moved = box.travelled;
            if (box.movedFromRest(moved)) {
                if (travelling) {
                    travelBefore = box.travelBefore.set(travel);
                    moved.mul(travel);
                }
                travel.set(moved);
                travelling = true;
            }
        }
        // Painted until it has settled, the last of those landing it on the grid
        if (tweened) box.requestRepaint();
        // Said afresh for each box: a surface or a layer may have moved the canvas's pixels under it
        if (travelling) glyphTravel(canvas, base);
        try {
            if (!clipPath(box, style, canvas)) return;
            Radii radii = radiiOf(style, box.width(), box.height());
            boolean clips = box.clips();
            boolean shaped = clips && (!radii.isZero() || !style.get(StylePropertyRegistry.BORDER_SHAPE).isNone());
            boolean masked = style.get(StylePropertyRegistry.MASK_IMAGE) != CgUiImage.NONE
                    || style.get(StylePropertyRegistry.MASK_BORDER_SOURCE) != CgUiImage.NONE;
            boolean square = clips && !shaped;
            // A SHAPE WITH NOTHING TO CLIP: it applies to the children and to nothing else.
            if (shaped && box.children().isEmpty()) {
                CgTrace.add(UiTrace.FRAME, "masks-elided", 1);
                shaped = false;
            }
            // A compositor fading the box needs its effect node even at full opacity.
            boolean fades = !surface && box.animatesOnCompositor();
            // In a surface of its own there is nothing under it to blend with
            PaintBlend blend = surface ? PaintBlend.NORMAL : blendOf(style);
            boolean blended = blend != PaintBlend.NORMAL;
            // `isolation: isolate` is a layer only where something inside would blend through it
            boolean isolated = !surface && box.blendsWithin && style.get(StylePropertyRegistry.ISOLATION) == Isolation.ISOLATE;
            boolean group = opacity < 1f || fades || blended || isolated;
            CgFilter filter = box.filter(style);
            boolean filtered = !filter.isNone();
            if (box.filterLoading) canvas.loading();

            // AN OPACITY THAT CANNOT SELF-OVERLAP folds into the draw instead of grouping a subtree: Skia's rule, and
            // Flutter's advice to colour a container rather than wrap it in an `Opacity`. Group opacity differs from
            // per-primitive opacity only where two primitives cover the same pixel.
            if (group && !blended && !isolated && !shaped && !filtered && !masked && foldsOpacity(box, style, node)) {
                CgTrace.add(UiTrace.FRAME, "layers-elided", 1);
                // A compositor fading it changes its effect node's opacity, which every draw of it multiplies by
                if (fades) box.noteFadedNode(canvas.fader(opacity), ctx.frameId());
                else canvas.opacity(opacity);
                ctx.beginSegment();
                if (visible(style)) {
                    holdAnimations(box, style, canvas);
                    paintLines(box, style, ctx, radii);
                    canvas.hold(null);
                    paintOverlay(box, style, ctx);
                    paintOutline(box, style, ctx);
                }
                ctx.endSegment();
                place(box, ctx, BoxReplay.BEFORE, true);
                return;
            }

            if (!group && !filtered && !masked) {
                boolean keepable = box.replay != null && box.replay.layers && box.children().isEmpty() && !box.hasBackdrop
                        && !box.blendsWithin;
                if (!keepable) {
                    paintContents(box, style, ctx, base, radii, shaped, square, asContext, true);
                    return;
                }
                inkThrough(box, base);
                if (walking != null) {
                    canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
                    box.layerPlacement().place(walking, ink[0], ink[1], ink[2] - ink[0], ink[3] - ink[1]);
                    canvas.restore();
                }
                if (keptFiltered(box, style, filter, ctx, base, radii, shaped, square, asContext, 1f)) return;
                long unfinished = canvas.degradedDraws(), live = canvas.liveDraws();
                pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
                paintContents(box, style, ctx, base, radii, shaped, square, asContext, true);
                box.replay.filterDrawn(canvas.degradedDraws() == unfinished && canvas.liveDraws() == live);
                return;
            }

            // A GROUP: the subtree composited as one picture at its opacity and through its filter, over its ink.
            if (group) CgTrace.add(UiTrace.FRAME, "layers-opacity", 1);
            if (filtered) CgTrace.add(UiTrace.FRAME, "layers-filter", 1);
            inkThrough(box, base);
            // Who pays the layer, on the blame channel: its kilopixels, by element.
            if (CgTrace.isEnabled(UiTrace.BLAME)) {
                CgTrace.add(UiTrace.FRAME, (filtered ? "~layer-kpx filter " : "~layer-kpx opacity ") + layerLabel(node),
                        (long) ((ink[2] - ink[0]) * (ink[3] - ink[1]) / 1000f));
            }
            if (walking != null) {
                // ITS COMPOSITE lands in the surface at its ink, every walk: neither its opacity nor its filter is in
                // its segments' keys
                canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
                box.layerPlacement().place(walking, ink[0], ink[1], ink[2] - ink[0], ink[3] - ink[1]);
                canvas.restore();
            }
            // ITS OWN GLASS IS UNDER ITS FILTER, and its opacity fades both: Blink's Filter node is a child of the
            // Effect node that holds the other two.
            boolean glass = filtered && backdrop(node, style) != CgBackdropFilter.NONE;
            if (filtered && !glass && !blended && keptFiltered(box, style, filter, ctx, base, radii, shaped, square,
                    asContext, group ? opacity : 1f)) return;
            if (!group) {
                paintMasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass);
                return;
            }
            int fade = fades ? canvas.fader(opacity) : 0;
            pose(canvas, base);
            // Drawn at once where nothing comes between the filter and the opacity: the layer adds the filter's reach
            float x0 = glass ? box.inkX0 : box.sourceX0, y0 = glass ? box.inkY0 : box.sourceY0;
            float x1 = glass ? box.inkX1 : box.sourceX1, y1 = glass ? box.inkY1 : box.sourceY1;
            long unfinished = canvas.degradedDraws(), live = canvas.liveDraws();
            try (CgCanvasLayer layer = projecting > 0 ? canvas.layer() : canvas.layer(x0, y0, x1 - x0, y1 - y0)) {
                if (!fades) layer.opacity(opacity);
                // Added with its coverage, as the web's plus-lighter composites an element
                if (blended) layer.blend(blend == PaintBlend.PLUS_LIGHTER ? CgBlendMode.PLUS : blend.mode());
                pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
                if (glass || masked) {
                    paintMasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass);
                } else {
                    if (filtered) layer.filter(filter);
                    paintContents(box, style, ctx, base, radii, shaped, square, asContext, true);
                }
            }
            if (filtered && box.replay != null) {
                box.replay.filterDrawn(canvas.degradedDraws() == unfinished && canvas.liveDraws() == live);
            }
            box.noteFadedNode(fade, ctx.frameId());
        } finally {
            if (box.isTransformed()) transforms--;
            travelling = wasTravelling;
            if (travelBefore != null) travel.set(travelBefore);
            ctx.paintingElement(outer);
            canvas.restore();
        }
    }

    /** {@link #travel}, which is of the world, said in the canvas's pixels through {@code base}. */
    private void glyphTravel(CgCanvas canvas, Matrix4f base) {
        Matrix4f m = travelScratch.set(base).invertAffine().mulLocal(travel).mulLocal(base);
        canvas.glyphTravel(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
    }

    private final Matrix4f travelScratch = new Matrix4f();

    /**
     * The box through its filter as a picture kept from frame to frame, so a blur that comes out as it did is drawn
     * again for the price of one quad, as Chromium keeps a filtered render surface. Answers false where it painted
     * nothing: the box changed since last frame, or its picture cannot be kept, and it is drawn as ever. What
     * {@link #inkThrough} last answered is its ink.
     */
    private boolean keptFiltered(Box box, ComputedStyle style, CgFilter filter, CgUiPaintContext ctx, Matrix4f base,
                                 Radii radii, boolean shaped, boolean square, boolean asContext, float opacity) {
        if (!KEEP_FILTERED.get() || !ctx.retains() || projecting > 0 || !box.retainable() || box.fadesOnCompositor()
                || box.animatesOnCompositor() || clippedToText(box) != null) {
            return false;
        }
        float x0 = (float) Math.floor(ink[0] + REGION_SLACK), y0 = (float) Math.floor(ink[1] + REGION_SLACK);
        float w = (float) Math.ceil(ink[2] - REGION_SLACK) - x0, h = (float) Math.ceil(ink[3] - REGION_SLACK) - y0;
        if (!(w > 0f && h > 0f) || w * h > MOST_KEPT_PIXELS || w > MOST_KEPT_SIDE || h > MOST_KEPT_SIDE) return false;
        if (box.replay == null) box.replay = new BoxReplay();
        BoxReplay.Picture kept = box.replay.picture();
        Matrix4f m = poseScratch.set(base).mul(box.localToWorld());
        // Where the box sits within its picture's pixels, and not where the picture is: a whole-pixel scroll holds it
        if (!kept.holds(style, box.innerRevision(), ctx.replayEpoch(), box.tree().stackingEpoch(), w, h, m.m00(),
                m.m01(), m.m10(), m.m11(), m.m30() - x0, m.m31() - y0)) {
            return false;
        }
        CgCanvas canvas = ctx.canvas();
        canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
        CgKeptLayer.Walk outer = walking;
        // Placed in no surface of its own: a blur spreads, so the whole picture is drawn or none of it
        walking = null;
        try (CgKeptLayer.Walk walk = canvas.kept(kept.layer, x0, y0, w, h, kept.revision)) {
            walk.opacity(opacity);
            CgTrace.add(UiTrace.FRAME, walk.draws() ? "filters-painted" : "filters-kept", 1);
            if (walk.draws()) {
                // With no filter or mask nothing further down places it, and the picture would be drawn off itself
                pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
                long unfinished = canvas.degradedDraws(), live = canvas.liveDraws();
                paintMasked(box, style, filter, ctx, base, radii, shaped, square, asContext, false);
                // Baked on the frame it changed, no direct paint has said whether the picture is final
                kept.drawn(canvas.degradedDraws() == unfinished && canvas.liveDraws() == live);
            }
        } finally {
            walking = outer;
            canvas.restore();
        }
        return true;
    }

    /**
     * The box through its {@code mask} and its {@code filter}, either of which may be none: the whole element, filtered
     * first, as CSS orders them. {@code glass}: its own glass goes under the filter, inside the mask.
     *
     * <p>The mask lies on its own rect and hides what is outside it. A colour, a gradient, a stretched picture or sheet
     * entry is one paint over that rect; anything else, a list of layers included, is drawn into a layer whose alpha
     * keeps the box.</p>
     */
    private void paintMasked(Box box, ComputedStyle style, CgFilter filter, CgUiPaintContext ctx, Matrix4f base,
                             Radii radii, boolean shaped, boolean square, boolean asContext, boolean glass) {
        CgUiImage slices = style.get(StylePropertyRegistry.MASK_BORDER_SOURCE);
        if (slices == CgUiImage.NONE) {
            paintImageMasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass);
            return;
        }
        // mask-border over everything mask-image leaves: nine slices of the image over the border box and its outset
        CgCanvas canvas = ctx.canvas();
        images.in(box.node().getStyle().environment().theme());
        images.at(canvas.deviceScale());
        sidesOutsets(box, style.get(StylePropertyRegistry.MASK_BORDER_OUTSET), maskOutsets);
        float x = -maskOutsets[0], y = -maskOutsets[1];
        float w = box.width() + maskOutsets[0] + maskOutsets[2], h = box.height() + maskOutsets[1] + maskOutsets[3];
        long loading = canvas.incompleteDraws();
        try (CgCanvasLayer layer = canvas.layer(x, y, w, h)) {
            paintImageMasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass);
            pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
            FloatRect b = box.border();
            try (CgCanvasLayer alpha = canvas.layer(x, y, w, h).blend(CgBlendMode.MASK)) {
                alphaOf(canvas, style.get(StylePropertyRegistry.MASK_BORDER_MODE), x, y, w, h,
                        () -> images.borderImage(ctx, slices, style.get(StylePropertyRegistry.MASK_BORDER_SLICE),
                                style.get(StylePropertyRegistry.MASK_BORDER_WIDTH),
                                style.get(StylePropertyRegistry.MASK_BORDER_REPEAT), x, y, w, h, b.left, b.top,
                                b.right, b.bottom, WHITE, maskRendering(style), null, () -> { }));
            }
        }
        paintAgainIfLoading(box, ctx, loading);
    }

    private final float[] maskOutsets = new float[4];

    /** Brightness as alpha, times the pixel's own: what the matrix reads once the mask is laid over black. */
    private static final CgFilter LUMINANCE_TO_ALPHA = CgFilter.matrix(new float[] {
            0f, 0f, 0f, 0f, 1f,
            0f, 0f, 0f, 0f, 1f,
            0f, 0f, 0f, 0f, 1f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f});

    /** {@code draw} into the open mask layer, its alpha or its brightness as {@code mode} says. */
    private static void alphaOf(CgCanvas canvas, MaskMode mode, float x, float y, float w, float h, Runnable draw) {
        if (mode != MaskMode.LUMINANCE) {
            draw.run();
            return;
        }
        try (CgCanvasLayer bright = canvas.layer(x, y, w, h).filter(LUMINANCE_TO_ALPHA)) {
            canvas.fill(x, y, w, h, 0xFF000000);
            draw.run();
        }
    }

    private void paintImageMasked(Box box, ComputedStyle style, CgFilter filter, CgUiPaintContext ctx, Matrix4f base,
                                  Radii radii, boolean shaped, boolean square, boolean asContext, boolean glass) {
        CgCanvas canvas = ctx.canvas();
        CgUiImage source = style.get(StylePropertyRegistry.MASK_IMAGE);
        // The mask is sized by the value written, an image-set's natural size being its resolution's
        CgUiImage written = source;
        if (source != CgUiImage.NONE) {
            images.in(box.node().getStyle().environment().theme());
            images.at(canvas.deviceScale());
            while (source instanceof CgUiImage.ImageSet set) source = CgUiImagePainter.chosen(set, canvas.deviceScale());
        }
        if (source == CgUiImage.NONE) {
            paintUnmasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass);
            return;
        }
        if (source instanceof CgUiImage.Picture picture && picture.path().startsWith("#")) {
            BoxReference reference = BoxReference.named(box.node(), picture.path().substring(1));
            if (reference != null) {
                reference.mask(canvas, box.width(), box.height(),
                        () -> paintUnmasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass));
            }
            return;
        }
        // A mask that can't be read lets nothing through, as CSS has it
        if (images.failed(source)) return;
        CgTrace.add(UiTrace.FRAME, "layers-mask", 1);
        // Several layers, or several values for them: each is laid by its own, over the whole area
        maskPerLayer = source instanceof CgUiImage.Layers || source instanceof CgUiImage.Change
                || source instanceof CgUiImage.CrossFade || listed(style);
        layMask(box, style, written, 0, canvas);
        // Copied: what the box holds is laid through the same scratch
        System.arraycopy(laid, 0, maskTile, 0, 4);
        System.arraycopy(step, 0, maskStep, 0, 2);
        BackgroundRepeat repeat = style.get(StylePropertyRegistry.MASK_REPEAT).at(0);
        // Tiled only where one copy leaves part of the area bare and repeat fills it
        maskTiled = repeat.across() && (laid[0] > maskArea[0] || laid[0] + laid[2] < maskArea[0] + maskArea[2])
                || repeat.down() && (laid[1] > maskArea[1] || laid[1] + laid[3] < maskArea[1] + maskArea[3]);
        if (!maskTiled && onWholePixels(box)) tileOnPixels(canvas, maskTile);
        float[] bounds = maskTiled || maskPerLayer ? maskArea : maskTile;
        float x = bounds[0], y = bounds[1], w = bounds[2], h = bounds[3];
        boolean bright = !maskPerLayer && style.get(StylePropertyRegistry.MASK_MODE).at(0) == MaskMode.LUMINANCE;
        // One clip for the whole mask, unless the layers say different ones
        MaskClip clipped = style.get(StylePropertyRegistry.MASK_CLIP).values().size() > 1 ? MaskClip.NO_CLIP
                : style.get(StylePropertyRegistry.MASK_CLIP).at(0);
        boolean flat = !maskPerLayer && !bright && source instanceof CgUiImage.Color;
        long loading = canvas.incompleteDraws();
        canvas.save();
        try {
            canvas.clip(x, y, w, h);
            if (clipped != MaskClip.NO_CLIP) clipMask(box, style, clipped, canvas);
            try (CgCanvasLayer layer = canvas.layer(x, y, w, h)) {
                CgPaint paint = maskTiled || maskPerLayer || bright ? null : switch (source) {
                    case CgUiImage.Gradient gradient -> gradient.paint(w, h);
                    case CgUiImage.Paint painted -> painted.paint();
                    default -> images.maskBrush(source, maskRendering(style));
                };
                if (flat) layer.opacity((((CgUiImage.Color) source).argb() >>> 24) / 255f);
                else if (paint != null) layer.mask(paint);
                paintUnmasked(box, style, filter, ctx, base, radii, shaped, square, asContext, glass);
                if (paint == null && !flat) {
                    pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
                    CgUiImage drawn = maskPerLayer ? written : source;
                    try (CgCanvasLayer alpha = canvas.layer(x, y, w, h).blend(CgBlendMode.MASK)) {
                        if (maskPerLayer) drawMask(ctx, drawn, box, style, 0, x, y, w, h);
                        else alphaOf(canvas, style.get(StylePropertyRegistry.MASK_MODE).at(0), x, y, w, h,
                                () -> drawMask(ctx, drawn, box, style, 0, x, y, w, h));
                    }
                }
            }
        } finally {
            canvas.restore();
        }
        paintAgainIfLoading(box, ctx, loading);
    }

    /**
     * The mask's alpha into the open layer: a list composited from its bottom layer up, each by its
     * {@code mask-composite} operator. The bottom one has nothing under it, so its operator is not applied.
     */
    private void drawMask(CgUiPaintContext ctx, CgUiImage mask, Box box, ComputedStyle style, int index, float x, float y,
                          float w, float h) {
        CgCanvas canvas = ctx.canvas();
        if (mask instanceof CgUiImage.Layers layers) {
            MaskComposite composite = style.get(StylePropertyRegistry.MASK_COMPOSITE);
            List<CgUiImage> list = layers.layers();
            int bottom = list.size() - 1;
            for (int i = bottom; i >= 0; i--) {
                CgBlendMode blend = i == bottom ? CgBlendMode.PREMULTIPLIED : composite.at(i).blend();
                if (blend == CgBlendMode.PREMULTIPLIED) {
                    drawMaskLayer(ctx, list.get(i), box, style, i, x, y, w, h);
                    continue;
                }
                try (CgCanvasLayer layer = canvas.layer(x, y, w, h).blend(blend)) {
                    drawMaskLayer(ctx, list.get(i), box, style, i, x, y, w, h);
                }
            }
        } else if (mask instanceof CgUiImage.Change change) {
            CgMaterialInterface via = CgUiImagePainter.changing(canvas, change);
            if (via == null) {
                drawMask(ctx, change.faded(), box, style, index, x, y, w, h);
            } else {
                try (CgCanvasLayer layer = canvas.layer(x, y, w, h).transition(via, change.t())) {
                    drawMask(ctx, change.from(), box, style, index, x, y, w, h);
                    layer.next();
                    drawMask(ctx, change.to(), box, style, index, x, y, w, h);
                }
            }
        } else if (mask instanceof CgUiImage.CrossFade fade
                && (fade.from() instanceof CgUiImage.Layers || fade.to() instanceof CgUiImage.Layers)) {
            // A list in transition: each end composited by itself, then the two faded
            try (CgCanvasLayer both = canvas.layer(x, y, w, h)) {
                try (CgCanvasLayer from = canvas.layer(x, y, w, h).blend(CgBlendMode.PLUS).opacity(1f - fade.t())) {
                    drawMask(ctx, fade.from(), box, style, index, x, y, w, h);
                }
                try (CgCanvasLayer to = canvas.layer(x, y, w, h).blend(CgBlendMode.PLUS).opacity(fade.t())) {
                    drawMask(ctx, fade.to(), box, style, index, x, y, w, h);
                }
            }
        } else {
            drawMaskLayer(ctx, mask, box, style, index, x, y, w, h);
        }
    }

    /** One layer; {@code none} or a picture that cannot be read is transparent, as CSS has it. */
    private void drawMaskLayer(CgUiPaintContext ctx, CgUiImage layer, Box box, ComputedStyle style, int index, float x,
                               float y, float w, float h) {
        CgCanvas canvas = ctx.canvas();
        // Its natural size is the value written: an image-set's is its resolution's
        CgUiImage written = layer;
        while (layer instanceof CgUiImage.ImageSet set) layer = CgUiImagePainter.chosen(set, canvas.deviceScale());
        if (layer == CgUiImage.NONE || images.failed(layer)) return;
        if (!maskPerLayer) {
            if (!maskTiled) {
                images.image(ctx, layer, x, y, w, h).rendering(maskRendering(style)).draw();
                return;
            }
            tiles(ctx, layer, WHITE, maskRendering(style), style.get(StylePropertyRegistry.MASK_REPEAT).at(0),
                    maskStep, maskTile[0], maskTile[1], maskTile[2], maskTile[3], x, y, w, h);
            return;
        }
        LayerList<MaskClip> clips = style.get(StylePropertyRegistry.MASK_CLIP);
        canvas.save();
        try {
            if (clips.values().size() > 1 && clips.at(index) != MaskClip.NO_CLIP) clipMask(box, style, clips.at(index), canvas);
            layMask(box, style, written, index, canvas);
            CgUiImage drawn = layer;
            float tx = laid[0], ty = laid[1], tw = laid[2], th = laid[3];
            alphaOf(canvas, style.get(StylePropertyRegistry.MASK_MODE).at(index), x, y, w, h,
                    () -> tiles(ctx, drawn, WHITE, maskRendering(style), style.get(StylePropertyRegistry.MASK_REPEAT).at(index),
                            step, tx, ty, tw, th, x, y, w, h));
        } finally {
            canvas.restore();
        }
    }

    /** Whether any of the mask's lists says more than one value. */
    private static boolean listed(ComputedStyle style) {
        return style.get(StylePropertyRegistry.MASK_SIZE).values().size() > 1
                || style.get(StylePropertyRegistry.MASK_POSITION).values().size() > 1
                || style.get(StylePropertyRegistry.MASK_REPEAT).values().size() > 1
                || style.get(StylePropertyRegistry.MASK_ORIGIN).values().size() > 1
                || style.get(StylePropertyRegistry.MASK_MODE).values().size() > 1
                || style.get(StylePropertyRegistry.MASK_CLIP).values().size() > 1;
    }

    /** A mask is smooth unless its element asks for hard pixels: {@code auto} here is a browser's, at any size. */
    private static ImageRendering maskRendering(ComputedStyle style) {
        ImageRendering rendering = rendering(style);
        return rendering == ImageRendering.AUTO ? ImageRendering.SMOOTH : rendering;
    }

    private void paintUnmasked(Box box, ComputedStyle style, CgFilter filter, CgUiPaintContext ctx, Matrix4f base,
                               Radii radii, boolean shaped, boolean square, boolean asContext, boolean glass) {
        if (glass && paintBackdrop(box, style, ctx, radii)) placeGlass(box, ctx, true);
        if (filter.isNone()) paintContents(box, style, ctx, base, radii, shaped, square, asContext, !glass);
        else paintFiltered(box, style, filter, ctx, base, radii, shaped, square, asContext, !glass);
    }

    /** {@link #paintContents} as one picture through {@code filter}, its lengths in the box's own space. */
    private void paintFiltered(Box box, ComputedStyle style, CgFilter filter, CgUiPaintContext ctx, Matrix4f base,
                               Radii radii, boolean shaped, boolean square, boolean asContext, boolean glass) {
        CgCanvas canvas = ctx.canvas();
        pose(canvas, base);
        long unfinished = canvas.degradedDraws(), live = canvas.liveDraws();
        // In a projected plane the source bounds, which are the world's, would cut the picture off
        try (CgCanvasLayer layer = projecting > 0 ? canvas.layer() : canvas.layer(box.sourceX0, box.sourceY0,
                box.sourceX1 - box.sourceX0, box.sourceY1 - box.sourceY0)) {
            pose(canvas, poseScratch.set(base).mul(box.localToWorld()));
            layer.filter(filter);
            paintContents(box, style, ctx, base, radii, shaped, square, asContext, glass);
        }
        // After the layer closed, which is where a material filter runs. What its picture may be kept from
        if (box.replay != null) {
            box.replay.filterDrawn(canvas.degradedDraws() == unfinished && canvas.liveDraws() == live);
        }
    }

    /**
     * What the box paints and what it hosts, at its pose, the outline last: CSS puts it in the box's group, so it fades
     * and filters with the box. {@code glass}: its own glass under them too.
     */
    private void paintContents(Box box, ComputedStyle style, CgUiPaintContext ctx, Matrix4f base, Radii radii,
                               boolean shaped, boolean square, boolean asContext, boolean glass) {
        ComputedStyle outer = ctx.textBehind();
        Box outerBox = behindBox;
        ComputedStyle own = clippedToText(box);
        if (own != null) {
            ctx.textBehind(own);
            behindBox = box;
        }
        try {
            paintOwnBefore(box, style, box.node(), ctx, radii, glass);
            paintDocument(box, ctx);
            if (shaped) clipChildren(box, style, ctx, base, asContext);
            else paintChildren(box, ctx, base, square, asContext);
            paintOwnAfter(box, style, box.node(), ctx);
        } finally {
            ctx.textBehind(outer);
            behindBox = outerBox;
        }
    }

    /**
     * The document {@code box}'s node shows in it. Between its segments, not in one: a segment holds no other, so the
     * document's boxes would keep nothing. They are placed in the surface being walked, as this tree's are.
     */
    private void paintDocument(Box box, CgUiPaintContext ctx) {
        UIDocument shown = box.node().shownDocument();
        if (shown == null || !visible(box.node().computedStyle())) return;
        BoxPainter inner = shown.boxes().painter;
        inner.walking = walking;
        inner.projecting = projecting;
        try {
            box.node().paintDocument(ctx, box);
        } finally {
            inner.walking = null;
            inner.projecting = 0;
        }
    }

    /** {@link #paintBoxIn}'s transform scratch: set on the canvas at once, never read after a child paints. */
    private final Matrix4f poseScratch = new Matrix4f();

    /**
     * {@code clip-path: inset()} over the box and everything it hosts, as a clip in the box's own space; false when
     * nothing is left to draw.
     *
     * <p>Grown by the box's own outline, which {@link #paintOutline} rings around the clip rather than the box: a panel
     * revealed by its clip keeps its rim on every edge of what shows.</p>
     */
    private boolean clipPath(Box box, ComputedStyle style, CgCanvas canvas) {
        String id = style.get(StylePropertyRegistry.CLIP_PATH).reference();
        if (id != null) {
            BoxReference reference = BoxReference.named(box.node(), id);
            CgVectorPath outline = reference == null ? null : reference.clip(box.width(), box.height());
            if (outline != null) canvas.clip(outline);
            return true;
        }
        if (!clipRect(box, style, clipPathRect)) return true;
        ClipPath clip = style.get(StylePropertyRegistry.CLIP_PATH);
        if (clip.isOutlined()) {
            canvas.clip(ClipGeometry.path(clip, box, clipPathRect));
            return true;
        }
        float left = clipPathRect[0], top = clipPathRect[1], width = clipPathRect[2], height = clipPathRect[3];
        if (width <= 0f || height <= 0f) return false;
        float ring = outlineReach(box, style);
        float[] g = clipPathRect;
        CgCornerRadii r = box.clipPathRadii;
        if (r == null || r.topLeftX() != ringed(g[4], ring) || r.topLeftY() != ringed(g[5], ring)
                || r.topRightX() != ringed(g[6], ring) || r.topRightY() != ringed(g[7], ring)
                || r.bottomRightX() != ringed(g[8], ring) || r.bottomRightY() != ringed(g[9], ring)
                || r.bottomLeftX() != ringed(g[10], ring) || r.bottomLeftY() != ringed(g[11], ring)) {
            box.clipPathRadii = r = new CgCornerRadii(ringed(g[4], ring), ringed(g[5], ring), ringed(g[6], ring),
                    ringed(g[7], ring), ringed(g[8], ring), ringed(g[9], ring), ringed(g[10], ring), ringed(g[11], ring));
        }
        canvas.clip(left - ring, top - ring, width + 2f * ring, height + 2f * ring, r);
        return true;
    }

    /** Grown as the ring's own corners are, a square clip staying square. */
    private static float ringed(float radius, float ring) {
        return radius <= 0f ? 0f : radius + ring;
    }

    /** The box's {@code clip-path} as {@link ClipGeometry#rect} writes it, or false for none. */
    static boolean clipRect(Box box, ComputedStyle style, float[] into) {
        ClipPath clip = style.get(StylePropertyRegistry.CLIP_PATH);
        if (clip == null || clip.isNone()) return false;
        ClipGeometry.rect(clip, box, into);
        return true;
    }

    private static float outlineStroke(ComputedStyle style, float width) {
        return style.get(StylePropertyRegistry.OUTLINE_STYLE).draws() ? outlineBand(style, width) : 0f;
    }

    /** {@code outline-width}, whatever the style: an outline picture's area and number widths go by it. */
    // In the box's CSS pixels, snapped to whole device pixels at its zoom (ZoomedLengths.lineWidth)
    private static float outlineBand(ComputedStyle style, float width) {
        LengthPercent lp = style.get(StylePropertyRegistry.OUTLINE_WIDTH);
        if (lp == null) return 0f;
        float zoom = style.effectiveZoom();
        return ZoomedLengths.lineWidth(lp.resolve(width), zoom) / zoom;
    }

    // An outline offset in the box's CSS pixels, snapped to whole device pixels (ZoomedLengths.offset)
    private static float outlineOffset(ComputedStyle style, StyleProperty<LengthPercent> side, float against) {
        float zoom = style.effectiveZoom();
        return ZoomedLengths.offset(resolve(style.get(side), against), zoom) / zoom;
    }

    /** How far an outline picture's area reaches: {@code outline-width} where one is set, not the stroke's medium. */
    private static float pictureBand(ComputedStyle style, float width) {
        return style.isSet(StylePropertyRegistry.OUTLINE_WIDTH) ? outlineBand(style, width) : 0f;
    }

    /** How far past its offset edge the box's outline is drawn; negative for no outline. */
    private static float outlineGrowth(ComputedStyle style, float width) {
        if (style.get(StylePropertyRegistry.OUTLINE_IMAGE_SOURCE) != CgUiImage.NONE) return pictureBand(style, width);
        float stroke = outlineStroke(style, width);
        return stroke > 0f ? stroke : -1f;
    }

    /** How far past its edge a box's outline reaches, offsets included; zero with none, and never inwards. */
    private static float outlineReach(Box box, ComputedStyle style) {
        float growth = outlineGrowth(style, box.width());
        if (growth < 0f) return 0f;
        float w = box.width(), h = box.height();
        return Math.max(0f, growth + Math.max(Math.max(outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_TOP, h),
                        outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_BOTTOM, h)),
                Math.max(outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_LEFT, w),
                        outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_RIGHT, w))));
    }

    /** @see #clipPath -- {@code left, top, width, height, rx, ry}. */
    private final float[] clipPathRect = new float[ClipGeometry.RECT];

    /**
     * A shaped box's children, clipped to its padding box with its inner corners. The canvas's transform on entry is the
     * box's own, and is again on return.
     */
    private void clipChildren(Box box, ComputedStyle style, CgUiPaintContext ctx, Matrix4f base, boolean asContext) {
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        try {
            shapeClip(box, style, canvas);
            CgTrace.add(UiTrace.FRAME, "clips-rounded", 1);
            paintChildren(box, ctx, base, false, asContext);
        } finally {
            canvas.restore();
        }
    }

    /**
     * A box's glass where {@code glass}, then its own paint under its children as one segment.
     * @see CgUiPaintContext#beginSegment
     */
    private void paintOwnBefore(Box box, ComputedStyle style, UIElement node, CgUiPaintContext ctx, Radii radii,
                                boolean glass) {
        long t = CgTrace.stamp(UiTrace.PAINT);
        int key = keyOf(box, node, ctx, BoxReplay.BEFORE);
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_KEY, t);
        // Outside the segment, which a pass of its own would keep from being replayed
        if (glass && visible(style) && paintBackdrop(box, style, ctx, radii)) placeGlass(box, ctx, key != SAME);
        if (key == SAME && !box.paintsByPlace && !checked(box, BoxReplay.BEFORE) && replayed(box, ctx, BoxReplay.BEFORE)) {
            place(box, ctx, BoxReplay.BEFORE, false);
            return;
        }
        t = CgTrace.stamp(UiTrace.PAINT);
        ctx.beginSegment();
        if (visible(style)) {
            holdAnimations(box, style, ctx.canvas());
            paintLines(box, style, ctx, radii);
            node.paintContent(ctx, box);
            ctx.canvas().hold(null);
        }
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_RECORD, t);
        endSegment(box, node, ctx, BoxReplay.BEFORE, key);
        place(box, ctx, BoxReplay.BEFORE, true);
    }

    /** A box's own paint over its children, as one segment. */
    private void paintOwnAfter(Box box, ComputedStyle style, UIElement node, CgUiPaintContext ctx) {
        long t = CgTrace.stamp(UiTrace.PAINT);
        int key = keyOf(box, node, ctx, BoxReplay.AFTER);
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_KEY, t);
        if (key == SAME && !checked(box, BoxReplay.AFTER) && replayed(box, ctx, BoxReplay.AFTER)) {
            place(box, ctx, BoxReplay.AFTER, false);
            return;
        }
        t = CgTrace.stamp(UiTrace.PAINT);
        ctx.beginSegment();
        if (visible(style)) {
            // Over the children: an inline element's own background is under its words
            if (box.inlineRuns != null) paintInline(box, ctx);
            node.paintDecoration(ctx, box);
            paintPictureTint(box, node, ctx);
            paintOverlay(box, style, ctx);
            if (box.hasScrollbars()) Scrollbars.paint(box, style, ctx.canvas());
            paintOutline(box, style, ctx);
        }
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_RECORD, t);
        endSegment(box, node, ctx, BoxReplay.AFTER, key);
        place(box, ctx, BoxReplay.AFTER, true);
    }

    private static boolean replayed(Box box, CgUiPaintContext ctx, int segment) {
        long t = CgTrace.stamp(UiTrace.PAINT);
        boolean replayed = box.replay.replay(segment, ctx);
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_REPLAY, t);
        return replayed;
    }

    /** The lines of a box's inline runs. */
    private static void paintInline(Box box, CgUiPaintContext ctx) {
        // The words are the box's content: they scroll with it and are clipped as its children are
        CgCanvas canvas = ctx.canvas().save();
        if (box.clips()) {
            FloatRect edge = box.border();
            canvas.clip(edge.left, edge.top, Math.max(0f, box.width() - edge.left - edge.right),
                    Math.max(0f, box.height() - edge.top - edge.bottom));
        }
        canvas.translate(-box.deviceScrollLeft() / box.zoom(), -box.deviceScrollTop() / box.zoom());
        List<Ink> inks = paintSelected(box, ctx);
        for (InlineLayout.Run run : box.inlineRuns) {
            InlineLayout.Drawn drawn = box.tree.inline.drawn(box.tree.taffy, run);
            if (drawn == null) continue;
            InlineLayout.Columns columns = drawn.columns();
            if (columns == null) {
                if (box.writing() == null) {
                    drawn.lead().inlineDraw(ctx, drawn.layout(), drawn.x(), drawn.y(), drawn.shadows());
                    paintInk(ctx, box, inks, drawn, drawn.x(), drawn.y());
                } else {
                    box.drawTurned(canvas, drawn.y(), drawn.layout(), () -> drawn.lead().inlineDraw(ctx,
                            drawn.layout(), drawn.x(), drawn.y(), drawn.shadows()));
                }
                continue;
            }
            // The same lines once for each column: clipped to it, and moved up by the columns before
            for (int i = 0; i < columns.count(); i++) {
                float across = i * (columns.width() + columns.gap());
                canvas.save().clip(drawn.x() + across, drawn.y(), columns.width() + columns.gap() / 2f, columns.tall());
                drawn.lead().inlineDraw(ctx, drawn.layout(), drawn.x() + across, drawn.y() - i * columns.tall(), drawn.shadows());
                paintInk(ctx, box, inks, drawn, drawn.x() + across, drawn.y() - i * columns.tall());
                canvas.restore();
            }
        }
        canvas.restore();
    }

    /** Over a selected picture, the selection's colour, seen through: a browser's tint. */
    private static void paintPictureTint(Box box, UIElement node, CgUiPaintContext ctx) {
        UIDocument document = node.document();
        if (document == null || !document.selection().tints(node)) return;
        // Its content box alone, not its padding or border
        FloatRect border = box.border(), padding = box.padding();
        float left = border.left + padding.left, top = border.top + padding.top;
        float width = box.width() - left - border.right - padding.right;
        float height = box.height() - top - border.bottom - padding.bottom;
        ctx.canvas().fill(left, top, Math.max(0f, width), Math.max(0f, height), SelectionPaint.wash(node));
    }

    // The slot's highlight less what the picture's tint covers: two see-through layers would read as a darker square
    private static void paintAround(CgCanvas canvas, Box paragraph, UIElement picture, float x, float y, float width,
                                    float height) {
        int color = SelectionPaint.background(picture);
        Box box = picture.box();
        if (box == null) return;
        Vector2f at = Box.originIn(box, paragraph);
        FloatRect border = box.border(), padding = box.padding();
        float left = at.x + paragraph.node().scrollLeft() + border.left + padding.left;
        float top = at.y + paragraph.node().scrollTop() + border.top + padding.top;
        float right = left + box.width() - border.left - padding.left - border.right - padding.right;
        float bottom = top + box.height() - border.top - padding.top - border.bottom - padding.bottom;
        float end = x + width, foot = y + height;
        float from = Math.max(y, Math.min(foot, top)), to = Math.max(from, Math.min(foot, bottom));
        float near = Math.max(x, Math.min(end, left)), far = Math.max(near, Math.min(end, right));
        if (from > y) canvas.fill(x, y, width, from - y, color);
        if (foot > to) canvas.fill(x, to, width, foot - to, color);
        if (near > x) canvas.fill(x, from, near - x, to - from, color);
        if (end > far) canvas.fill(far, from, end - far, to - from, color);
    }

    /** A selected stretch of a line whose letters take a look of their own. */
    private record Ink(float x, float y, float width, float height, SelectionPaint.Look look) {
    }

    /** Under the words of a paragraph, what each of its texts has selected; and where the letters change. */
    private static List<Ink> paintSelected(Box box, CgUiPaintContext ctx) {
        List<Ink> inks = new ArrayList<>(0);
        // The line is highlighted around a selected picture too: its own tint is all that covers it
        UIDocument document = box.node().document();
        if (document != null && box.inlineRuns != null) {
            box.tree.inline.atomics(box, document.selection()::tints, (item, x, y, width, height) ->
                    paintAround(ctx.canvas(), box, item, x, y, width, height));
        }
        box.tree.inline.lines(box, hit -> {
            TextLine line = (TextLine) hit;
            for (TextLine.Piece piece : line.pieces()) {
                if (!(piece.node() instanceof UIText text) || text.selectionEnd() <= text.selectionStart()) continue;
                int behind = SelectionPaint.background(text);
                SelectionPaint.Look look = SelectionPaint.look(text);
                line.spans(text, text.selectionStart(), text.selectionEnd(), (x0, x1) -> {
                    ctx.canvas().fill(x0, line.y(), x1 - x0, line.height(), behind);
                    if (look != null) inks.add(new Ink(x0, line.y(), x1 - x0, line.height(), look));
                });
            }
        });
        return inks;
    }

    private static void paintInk(CgUiPaintContext ctx, Box box, List<Ink> inks, InlineLayout.Drawn drawn, float x, float y) {
        for (Ink ink : inks) {
            ink.look().paint(ctx.canvas(), ink.x(), ink.y(), ink.width(), ink.height(), box.zoom(),
                    (dx, dy, argb) -> drawn.lead().inlineDrawSolid(ctx, drawn.layout(), x + dx, y + dy, argb));
        }
    }

    /**
     * Where {@code segment} just drew in the surface being walked, if one is: the bounds of its draws, or its own ink
     * where those are not known. {@code changed}: painted, not replayed. @see Surface
     */
    private void place(Box box, CgUiPaintContext ctx, int segment, boolean changed) {
        CgKeptLayer.Walk walk = walking;
        if (walk == null) return;
        long began = CgTrace.stamp(UiTrace.PAINT);
        // WHAT IT DREW, not what it might: an overlay sized to a whole canvas that drew one outline damages the outline.
        if (!ctx.segmentDrawn(ink)) {
            float[] t = ctx.canvas().transform(affine);
            boundsThrough(box.localInkL, box.localInkT, box.localInkR, box.localInkB, t[0], t[1], t[2], t[3], t[4], t[5]);
        }
        if (box.replay == null) box.replay = new BoxReplay();
        box.replay.place(ctx.canvas(), walk, segment, ink[0], ink[1], ink[2], ink[3], changed);
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_PLACE, began);
    }

    /**
     * Where {@code box}'s glass just drew in the surface being walked, if one is: {@code changed} when its key is not
     * the last walk's. Anything behind it that changed damages its own place, which the kept layer grows over the glass.
     */
    private void placeGlass(Box box, CgUiPaintContext ctx, boolean changed) {
        CgKeptLayer.Walk walk = walking;
        if (walk == null) return;
        float[] t = ctx.canvas().transform(affine);
        boundsThrough(0f, 0f, box.width(), box.height(), t[0], t[1], t[2], t[3], t[4], t[5]);
        if (box.replay == null) box.replay = new BoxReplay();
        box.replay.place(ctx.canvas(), walk, BoxReplay.GLASS, ink[0], ink[1], ink[2], ink[3], changed);
    }

    /** Check mode: a segment whose key holds is painted and compared rather than replayed. */
    private static boolean checked(Box box, int segment) {
        return REPLAY_CHECK.get() && box.replay.kept(segment);
    }

    /** Ends a box's segment, keeping what it drew when a key speaks for it, or comparing it in check mode. */
    private static void endSegment(Box box, UIElement node, CgUiPaintContext ctx, int segment, int key) {
        long t = CgTrace.stamp(UiTrace.PAINT);
        landSegment(box, node, ctx, segment, key);
        CgTrace.zoneDone(UiTrace.PAINT, SEGMENT_KEEP, t);
    }

    private static void landSegment(Box box, UIElement node, CgUiPaintContext ctx, int segment, int key) {
        if (key == UNKEYED) {
            ctx.endSegment();
        } else if (key == SAME && checked(box, segment)) {
            String differs = box.replay.check(segment, ctx);
            if (differs == null) return;
            CgTrace.add(UiTrace.FRAME, "replay-check-differs", 1);
            CrystalGuiCore.LOGGER.warn("[replay-check] {} drew {} its children otherwise under an unchanged key: {}",
                    layerLabel(node), segment == BoxReplay.BEFORE ? "under" : "over", differs);
        } else {
            box.replay.kept(segment, ctx.endSegment(box.replay.chunk(segment)));
            if (segment == BoxReplay.BEFORE) box.replay.layers = ctx.segmentOpenedPass();
        }
    }

    /** A layer's owner as a profile names it: its tag, then its first class. */
    private static String layerLabel(UIElement node) {
        String tag = node.tagName();
        for (String cls : node.getClasses()) return tag + "." + cls;
        return tag;
    }

    /**
     * Whether {@code opacity} can be multiplied into this box's own draw rather than grouping it through a layer.
     *
     * <p>It can when nothing the box paints can land on top of anything else it paints: one background, or one
     * overlay, or one outline, and no children. Two primitives over one pixel is exactly where group opacity and
     * per-primitive opacity part company: {@code 0.5} over {@code 0.5} composites to {@code 0.75} drawn separately and
     * to {@code 0.5} drawn as a group.</p>
     *
     * <p><b>A node that paints its own content is never folded</b>, even a leaf: what it draws (a label's fill under
     * its outline and shadow, a field's text over its selection) overlaps itself, and the box cannot see how. That is
     * why the question is asked of the CLASS rather than of the style. {@code backdrop-filter} is excluded for its own reason: it composites what
     * is behind the element, which is not this element's paint to scale.</p>
     */
    private static boolean foldsOpacity(Box box, ComputedStyle style, UIElement node) {
        if (!box.children().isEmpty()) return false;
        if (node.paintsItsOwnContent()) return false;
        if (backdrop(node, style) != CgBackdropFilter.NONE) return false;
        // A shaped box draws its border over its background, as paths
        if (!style.get(StylePropertyRegistry.BORDER_SHAPE).isNone()
                || !style.get(CornerShapeProperties.TOP_LEFT).equals(CornerShape.ROUND)
                || !style.get(CornerShapeProperties.TOP_RIGHT).equals(CornerShape.ROUND)
                || !style.get(CornerShapeProperties.BOTTOM_RIGHT).equals(CornerShape.ROUND)
                || !style.get(CornerShapeProperties.BOTTOM_LEFT).equals(CornerShape.ROUND)) {
            return false;
        }

        // Its shadows overlap each other and the background
        if (!style.get(StylePropertyRegistry.BOX_SHADOW).isEmpty()) return false;

        int primitives = 0;
        CgUiImage background = style.get(StylePropertyRegistry.BACKGROUND_IMAGE);
        CgUiImage overlay = style.get(StylePropertyRegistry.OVERLAY);
        // An image that covers a pixel twice is already two primitives on its own: a stack, a cross-fade, a vector
        // whose paths cross. @see CgUiImage#onePrimitive
        if (!background.onePrimitive() || !overlay.onePrimitive()) return false;
        if (background != CgUiImage.NONE) primitives++;
        // Nine pieces over the background
        if (style.get(StylePropertyRegistry.BORDER_IMAGE_SOURCE) != CgUiImage.NONE) return false;
        if ((style.get(StylePropertyRegistry.BACKGROUND_COLOR) >>> 24) != 0) primitives++;
        // A background that doesn't cover the box has its border drawn separately, over it
        FloatRect b = box.border();
        if (primitives > 0 && (b.left > 0f || b.top > 0f || b.right > 0f || b.bottom > 0f)
                && (clipAt(style, 0) != BoxOrigin.BORDER_BOX
                || background != CgUiImage.NONE
                && (style.get(StylePropertyRegistry.BACKGROUND_ORIGIN).at(0) != BoxOrigin.BORDER_BOX
                || style.get(StylePropertyRegistry.BACKGROUND_SIZE).at(0) != DrawableFit.FILL))) {
            return false;
        }
        if (overlay != CgUiImage.NONE) primitives++;
        if (outlineGrowth(style, box.width()) >= 0f) {
            primitives++;
        }
        return primitives <= 1;
    }

    /** The lines in a box's gaps, over its background. */
    private void paintColumnRules(Box box, ComputedStyle style, CgUiPaintContext ctx) {
        GapRules.paint(box, style, ctx.canvas());
    }

    /** Whether the box paints its own: a hidden one's children may still show. */
    private static boolean visible(ComputedStyle style) {
        return style.get(StylePropertyRegistry.VISIBILITY) == Visibility.VISIBLE;
    }

    private static PaintBlend blendOf(ComputedStyle style) {
        return style.get(StylePropertyRegistry.MIX_BLEND_MODE);
    }

    /**
     * The box's subtree ink bounds carried through {@code base} into the device pixels of the node drawn in, written to
     * {@link #ink} as {@code x0, y0, x1, y1}. Asked per box by the cull, so into scratch rather than a new rectangle.
     */
    private void inkThrough(Box box, Matrix4f base) {
        boundsThrough(box.inkX0(), box.inkY0(), box.inkX1(), box.inkY1(), base);
    }

    /** The rectangle {@code (x0, y0)-(x1, y1)} through {@code base}, its bounding box written to {@link #ink}. */
    private void boundsThrough(float x0, float y0, float x1, float y1, Matrix4f base) {
        boundsThrough(x0, y0, x1, y1, base.m00(), base.m01(), base.m10(), base.m11(), base.m30(), base.m31());
    }

    /** The rectangle through {@code x' = a x + c y + tx, y' = b x + d y + ty}, its bounding box written to {@link #ink}. */
    private void boundsThrough(float x0, float y0, float x1, float y1, float a, float b, float c, float d, float tx,
                               float ty) {
        float ax = a * x0 + c * y0 + tx, ay = b * x0 + d * y0 + ty;
        float bx = a * x1 + c * y0 + tx, by = b * x1 + d * y0 + ty;
        float cx = a * x1 + c * y1 + tx, cy = b * x1 + d * y1 + ty;
        float dx = a * x0 + c * y1 + tx, dy = b * x0 + d * y1 + ty;
        ink[0] = Math.min(Math.min(ax, bx), Math.min(cx, dx));
        ink[1] = Math.min(Math.min(ay, by), Math.min(cy, dy));
        ink[2] = Math.max(Math.max(ax, bx), Math.max(cx, dx));
        ink[3] = Math.max(Math.max(ay, by), Math.max(cy, dy));
    }

    /** {@link #keyOf}'s answers: no key speaks for the segment, it differs from last time, or it is the same. */
    private static final int UNKEYED = 0, CHANGED = 1, SAME = 2;

    /**
     * Whether {@code segment} would draw what it drew last time, counted: `segments-unchanged` against `-changed`, and
     * `-dynamic`, a widget painting what the tree cannot see, which no key speaks for.
     */
    private int keyOf(Box box, UIElement node, CgUiPaintContext ctx, int segment) {
        // A scrollbar's thumb moves with a scroll, which changes nothing a key sees
        if (node.paintsDynamically() || segment == BoxReplay.AFTER && box.hasScrollbars()) {
            CgTrace.add(UiTrace.FRAME, "segments-dynamic", 1);
            if (box.replay != null) box.replay.forget(segment);
            return UNKEYED;
        }
        CgCanvas canvas = ctx.canvas();
        float[] t = canvas.transform(affine);
        float[] clip = canvas.clipBounds(segmentClip);
        boundsThrough(box.localInkL, box.localInkT, box.localInkR, box.localInkB, t[0], t[1], t[2], t[3], t[4], t[5]);
        float[] k = segmentKey;
        System.arraycopy(t, 0, k, 0, 6);
        k[6] = Math.max(ink[0], clip[0]);
        k[7] = Math.max(ink[1], clip[1]);
        k[8] = Math.min(ink[2], clip[2]);
        k[9] = Math.min(ink[3], clip[3]);
        k[10] = canvas.currentOpacity();
        // Letters keep drawing a background set above them, so another one records them again
        ComputedStyle behind = ctx.textBehind();
        k[11] = behind == null ? 0f : behindKey(box, ctx, behind);
        k[12] = onWholePixels(box) ? 1f : 0f;
        if (box.replay == null) box.replay = new BoxReplay();
        boolean same = box.replay.sameAs(segment, k, box.contentRevision, ctx.replayEpoch());
        CgTrace.add(UiTrace.FRAME, same ? "segments-unchanged" : "segments-changed", 1);
        return same ? SAME : CHANGED;
    }

    private final float[] segmentKey = new float[BoxReplay.KEY_FLOATS], segmentClip = new float[4];
    private final float[] affine = new float[6];

    /** {@link #inkThrough}'s answer. Read immediately: a tree paints one box at a time. */
    private final float[] ink = new float[4];

    /**
     * What {@code box} hosts, inside its clip: its negative {@code z-index} boxes, its normal flow and its other
     * z-ordered boxes when it paints as a context, and its normal flow alone otherwise.
     */
    private void paintChildren(Box box, CgUiPaintContext ctx, Matrix4f base, boolean square, boolean asContext) {
        if (box.children().isEmpty()) return;
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        try {
            // The PADDING box, as CSS clips: border excluded, padding included. In this box's own space.
            if (square) paddingClip(box, canvas);
            // SCROLLED CONTENT IS RECORDED IN ITS OWN SPACE, under a node whose value is the scroll: a compositor scrolls
            // it by moving the node, with nothing recorded again. A scroll-exempt child does not move with it.
            // A TRANSLATION BY WHOLE PIXELS, the scale left in the transform: text snaps to the pixel grid through it.
            int content = 0;
            Matrix4f contentBase = base;
            if (NODES.get() && box.isScrollContainer()
                    && (box.maxScrollLeft() > box.minScrollLeft() || box.maxScrollTop() > 0f)) {
                Matrix4f origin = nodeOrigin.set(base).mul(box.localToWorld())
                        .translate(-box.deviceScrollLeft() / box.zoom(), -box.deviceScrollTop() / box.zoom(), 0f);
                float x = Math.round(origin.m30()), y = Math.round(origin.m31());
                canvas.save().setTransform(1f, 0f, 0f, 1f, 0f, 0f);
                content = canvas.movable(1f, 0f, 0f, 1f, x, y);
                canvas.restore();
                contentBase = new Matrix4f(base).translateLocal(-x, -y, 0f);
                box.noteScrolledNode(content, ctx.frameId());
            }
            StackingOrder order = asContext ? box.stackingOrder() : null;
            if (order != null) paintLiftedIn(order.negative, box, ctx, content, contentBase, base);
            List<Box> children = box.paintOrder();
            boolean inside = false;
            try {
                for (int i = 0; i < children.size(); i++) {
                    Box child = children.get(i);
                    if (child.isZOrdered()) continue;
                    boolean scrolls = content != 0 && !child.node().isScrollExempt();
                    if (scrolls != inside) {
                        if (inside) canvas.restore();
                        else canvas.save().enter(content);
                        inside = scrolls;
                    }
                    paintBox(child, ctx, scrolls ? contentBase : base, false);
                }
            } finally {
                if (inside) canvas.restore();
            }
            if (order != null) {
                paintLiftedIn(order.zero, box, ctx, content, contentBase, base);
                paintLiftedIn(order.positive, box, ctx, content, contentBase, base);
                paintLiftedIn(order.top, box, ctx, content, contentBase, base);
            }
        } finally {
            canvas.restore();
        }
    }

    /**
     * A context's list painted in its scrolled content's node, when it has one, but for what its scroll doesn't move: a
     * fixed box, or a scrollbar, recorded in there would be drawn again at each step to stay where it is.
     */
    private void paintLiftedIn(List<Box> lifted, Box context, CgUiPaintContext ctx, int content, Matrix4f contentBase,
                               Matrix4f base) {
        if (lifted.isEmpty()) return;
        if (content == 0) {
            paintLifted(lifted, context, ctx, contentBase);
            return;
        }
        CgCanvas canvas = ctx.canvas();
        for (int from = 0, to; from < lifted.size(); from = to) {
            boolean scrolls = scrollsWith(lifted.get(from), context);
            for (to = from + 1; to < lifted.size() && scrollsWith(lifted.get(to), context) == scrolls; to++) ;
            List<Box> some = to - from == lifted.size() ? lifted : lifted.subList(from, to);
            if (!scrolls) {
                paintLifted(some, context, ctx, base);
                continue;
            }
            canvas.save().enter(content);
            try {
                paintLifted(some, context, ctx, contentBase);
            } finally {
                canvas.restore();
            }
        }
    }

    /** Whether {@code scroller}'s own scroll moves {@code box}, somewhere inside it. */
    private static boolean scrollsWith(Box box, Box scroller) {
        for (Box at = box; at != null; at = at.placedIn()) {
            if (at.fixedIn != null ? at.screenFixed : at.host() == scroller && at.node().isScrollExempt()) return false;
            if (at.placedIn() == scroller) return true;
        }
        return false;
    }

    /** {@link #paintChildren}'s scratch for a scroll node's origin, read at once. */
    private final Matrix4f nodeOrigin = new Matrix4f();
    /** A moved box's node: from its rest to where its transform puts it. */
    private final Matrix4f nodeDelta = new Matrix4f(), nodeRestInverse = new Matrix4f();
    /** A moved box's world before rounding, handed to the box at once. */
    private final Matrix4f movedWorld = new Matrix4f();

    /** How many boxes with a {@code transform} what is painted now is inside, itself included. */
    private int transforms;

    /**
     * Whether {@code box}'s edges go to whole device pixels, as Blink snaps every box it paints, unless
     * {@code pixel-snap: none}. Not under a transform, which Blink applies after snapping, so a box it moves by part of
     * a pixel shows that.
     */
    private boolean onWholePixels(Box box) {
        return transforms == 0 && box.node().getStyle().wholePixels();
    }

    private final float[] onPixels = new float[4];

    /**
     * The box's padding box in its own space, which is the transform now, as {@code x, y, width, height}: inside its
     * border as {@link #onWholePixels} moved it.
     */
    private float[] paddingBox(Box box, CgCanvas canvas) {
        FloatRect b = box.overflowEdges();
        float x0 = 0f, y0 = 0f, x1 = box.width(), y1 = box.height();
        float[] t = canvas.transform(affine);
        if (onWholePixels(box) && t[1] == 0f && t[2] == 0f && t[0] > 0f && t[3] > 0f) {
            x0 = (Math.round(t[4]) - t[4]) / t[0];
            y0 = (Math.round(t[5]) - t[5]) / t[3];
            x1 = (Math.round(x1 * t[0] + t[4]) - t[4]) / t[0];
            y1 = (Math.round(y1 * t[3] + t[5]) - t[5]) / t[3];
        }
        float[] out = onPixels;
        out[0] = x0 + b.left;
        out[1] = y0 + b.top;
        out[2] = Math.max(0f, x1 - x0 - b.left - b.right);
        out[3] = Math.max(0f, y1 - y0 - b.top - b.bottom);
        return out;
    }

    /** Moves {@code rect}'s edges, {@code x, y, width, height}, to the nearest whole device pixels. */
    private static void onPixels(CgCanvas canvas, float[] rect) {
        float x = canvas.snapX(rect[0]), y = canvas.snapY(rect[1]);
        rect[2] = canvas.snapX(rect[0] + rect[2]) - x;
        rect[3] = canvas.snapY(rect[1] + rect[3]) - y;
        rect[0] = x;
        rect[1] = y;
    }

    /** Gives a picture fitted into an area on whole pixels a whole size, then a whole place: a half goes to the left and up. */
    private static void tileOnPixels(CgCanvas canvas, float[] tile) {
        if (!canvas.rectilinear()) return;
        float nudge = 0.01f / Math.max(canvas.deviceScale(), 1e-4f);
        float w = canvas.snapX(canvas.snapX(0f) + tile[2]) - canvas.snapX(0f);
        float h = canvas.snapY(canvas.snapY(0f) + tile[3]) - canvas.snapY(0f);
        tile[0] = canvas.snapX(tile[0] - nudge);
        tile[1] = canvas.snapY(tile[1] - nudge);
        tile[2] = w;
        tile[3] = h;
    }

    private static float clipped(float radius, float inset, CornerShape shape) {
        return radius <= 0f ? 0f : Math.max(0f, radius - inset * shape.innerShrink());
    }

    /** Clips to the box's padding box, in its own space: the transform now. */
    private void paddingClip(Box box, CgCanvas canvas) {
        float[] p = paddingBox(box, canvas);
        canvas.clip(p[0], p[1], p[2], p[3]);
    }

    /**
     * Clips to the box's padding box with its inner corners, CSS's overflow clip of a rounded box: each outer radius
     * less the border on its side. The transform now is the box's own.
     */
    private void shapeClip(Box box, ComputedStyle style, CgCanvas canvas) {
        BorderShape shape = style.get(StylePropertyRegistry.BORDER_SHAPE);
        if (!shape.isNone()) {
            canvas.clip(ClipGeometry.path(shape.inner() != null ? shape.inner() : shape.outer(), box, clipPathRect));
            return;
        }
        float[] p = paddingBox(box, canvas);
        cornerClip(box, radiiOf(style, box.width(), box.height()), canvas, p[0], p[1], p[2], p[3]);
    }

    /**
     * Clips to the inner corners of {@code box}'s border, where it has round ones: what an element whose
     * {@link UIElement#paintContent} fills it calls, as its children are clipped without asking. The transform now is the
     * box's own.
     *
     * <pre>{@code
     * canvas.save();
     * if (box.clips()) BoxPainter.clipCorners(box, computedStyle(), canvas);
     * }</pre>
     */
    public static void clipCorners(Box box, ComputedStyle style, CgCanvas canvas) {
        Radii r = radiiOf(style, box.width(), box.height(), new Radii());
        if (r.isZero()) return;
        FloatRect b = box.overflowEdges();
        cornerClip(box, r, canvas, b.left, b.top, Math.max(0f, box.width() - b.left - b.right),
                Math.max(0f, box.height() - b.top - b.bottom));
    }

    private static void cornerClip(Box box, Radii r, CgCanvas canvas, float x, float y, float w, float h) {
        FloatRect b = box.overflowEdges();
        if (r.shaped()) {
            canvas.clip(CornerShapes.inner(box.width(), box.height(), r, b.top, b.right, b.bottom, b.left));
            return;
        }
        // A square corner stays square, however far out the clip reaches
        float tlx = clipped(r.rxTL, b.left, r.shapeTL), tly = clipped(r.ryTL, b.top, r.shapeTL);
        float trx = clipped(r.rxTR, b.right, r.shapeTR), try_ = clipped(r.ryTR, b.top, r.shapeTR);
        float brx = clipped(r.rxBR, b.right, r.shapeBR), bry = clipped(r.ryBR, b.bottom, r.shapeBR);
        float blx = clipped(r.rxBL, b.left, r.shapeBL), bly = clipped(r.ryBL, b.bottom, r.shapeBL);
        CgCornerRadii kept = box.clipRadii;
        if (kept == null || kept.topLeftX() != tlx || kept.topLeftY() != tly || kept.topRightX() != trx
                || kept.topRightY() != try_ || kept.bottomRightX() != brx || kept.bottomRightY() != bry
                || kept.bottomLeftX() != blx || kept.bottomLeftY() != bly || kept.cuts() != r.cuts()) {
            box.clipRadii = kept = new CgCornerRadii(tlx, tly, trx, try_, brx, bry, blx, bly, r.cuts());
        }
        canvas.clip(x, y, w, h, kept);
    }

    /** A context's list, each box painted through the clips of every box between it and {@code context}. */
    private void paintLifted(List<Box> lifted, Box context, CgUiPaintContext ctx, Matrix4f base) {
        for (int i = 0; i < lifted.size(); i++) {
            Box box = lifted.get(i);
            // CULLED BEFORE THE WALK UP: a context lists every realised row of every virtualised list under it.
            if (outOfView(box, ctx, base)) continue;
            List<Box> clips = clipsBetween(box, context);
            try {
                paintClipped(box, clips, clips.size() - 1, ctx, base);
            } finally {
                clipDepth--;
            }
        }
    }

    /**
     * The boxes between {@code lifted} and {@code context} that clip, innermost first, in a list held for this nesting
     * depth: a lifted box's paint can reach another context's lifted boxes before it is done with its own. The caller
     * releases it by decrementing {@link #clipDepth}.
     */
    private List<Box> clipsBetween(Box lifted, Box context) {
        if (clipDepth == clipLists.size()) clipLists.add(new ArrayList<>(4));
        List<Box> clips = clipLists.get(clipDepth++);
        clips.clear();
        // Nothing between a fixed box and what it is placed against cuts it
        Box escaping = lifted.fixedIn;
        for (Box between = lifted.host(); between != null && between != context; between = between.host()) {
            if (between == escaping) escaping = null;
            if (escaping == null && (between.clips() || hasClipPath(between))) clips.add(between);
            if (between.fixedIn != null) escaping = between.fixedIn;
        }
        return clips;
    }

    private static boolean hasClipPath(Box box) {
        ClipPath clip = box.node().computedStyle().get(StylePropertyRegistry.CLIP_PATH);
        return clip != null && (!clip.isNone() || clip.reference() != null);
    }

    /** @see #clipsBetween */
    private final List<List<Box>> clipLists = new ArrayList<>();
    private int clipDepth;

    /**
     * {@code lifted} under {@code clips[0..at]}, outermost applied first: each clip in its own box's space, as the box
     * would have clipped it had the lifted box stayed in its flow.
     */
    private void paintClipped(Box lifted, List<Box> clips, int at, CgUiPaintContext ctx, Matrix4f base) {
        if (at < 0) {
            paintBox(lifted, ctx, base, lifted.isStackingContext());
            return;
        }
        Box clip = clips.get(at);
        ComputedStyle style = clip.node().computedStyle();
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        try {
            pose(canvas, poseScratch.set(base).mul(clip.localToWorld()));
            if (clip.clips()) {
                if (radiiOf(style, clip.width(), clip.height()).isZero()
                        && style.get(StylePropertyRegistry.BORDER_SHAPE).isNone()) paddingClip(clip, canvas);
                else shapeClip(clip, style, canvas);
            }
            // false when its clip-path leaves nothing
            if (clipPath(clip, style, canvas)) paintClipped(lifted, clips, at - 1, ctx, base);
        } finally {
            canvas.restore();
        }
    }

    // ── Background ───────────────────────────────────────────────────────────

    /**
     * The glass under a box, if it has any. It is not the background: {@code backdrop-filter} acts on what is BEHIND the
     * element, so the element's own background is drawn over the result. It clips itself to the radii.
     *
     * @return whether it drew glass: a solid colour in its place is not
     */
    private boolean paintBackdrop(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii) {
        CgBackdropFilter backdrop = backdrop(box.node(), style);
        if (backdrop == CgBackdropFilter.NONE) return false;
        float[][] over = box.node().backdropOver();
        if (over == null) return paintGlass(box, style, ctx, radii, backdrop);
        boolean drawn = false;
        for (float[] r : over) {
            ctx.canvas().save().clip(r[0], r[1], r[2], r[3]);
            drawn |= paintGlass(box, style, ctx, radii, backdrop);
            ctx.canvas().restore();
        }
        return drawn;
    }

    private boolean paintGlass(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii, CgBackdropFilter backdrop) {
        boolean solid = BackdropFilterValue.solid(backdrop);
        CgCanvasBox pane = ctx.canvas().box(0f, 0f, box.width(), box.height());
        if (solid) pane.fill(backdrop.fallback());
        else pane.backdropFilter(backdrop);
        BorderShape shape = style.get(StylePropertyRegistry.BORDER_SHAPE);
        if (!shape.isNone() || radii.shaped() || radii.cuts() != 0) {
            ctx.canvas().save();
            ctx.canvas().clip(!shape.isNone() ? ClipGeometry.path(shape.outer(), box, clipPathRect)
                    : CornerShapes.outline(0f, 0f, box.width(), box.height(), radii));
            pane.draw();
            ctx.canvas().restore();
            return !solid;
        }
        CgCornerRadii corners = corners(box, radii);
        if (corners != null) pane.radii(corners);
        pane.draw();
        return !solid;
    }

    /**
     * {@code image-animation}: {@code stopped} draws the element's own animated pictures on their first frame,
     * {@code paused} on the frame they showed when it first drew them; {@code normal} and {@code running} play. The
     * hold is the element's, so the file's clock and every other drawing of it are untouched.
     */
    private static void holdAnimations(Box box, ComputedStyle style, CgCanvas canvas) {
        AcceptedProperties.ImageAnimation mode = style.get(AcceptedProperties.IMAGE_ANIMATION);
        if (mode == AcceptedProperties.ImageAnimation.NORMAL || mode == AcceptedProperties.ImageAnimation.RUNNING) {
            box.animationHold = null;
            box.animationHoldMode = mode;
            return;
        }
        if (box.animationHold == null || box.animationHoldMode != mode) {
            box.animationHold = mode == AcceptedProperties.ImageAnimation.STOPPED
                    ? CgFrameHold.first() : CgFrameHold.current();
            box.animationHoldMode = mode;
        }
        canvas.hold(box.animationHold);
    }

    /**
     * {@link #paintSelf}, once per line for an inline element over several: CSS's {@code box-decoration-break: slice},
     * the box as if set on one long line and then cut.
     */
    private void paintLines(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii) {
        float[] lines = box.fragments;
        if (lines == null) {
            Box legend = Fieldsets.legend(box);
            // A legend's middle is on the border, and a table's captions are outside its box
            float above = legend != null ? Math.max(0f, (legend.height - box.border.top) / 2f) : TableLayout.captions(box, false);
            float below = legend != null ? 0f : TableLayout.captions(box, true);
            if (legend == null && above == 0f && below == 0f) {
                paintSelf(box, style, ctx, radii);
                return;
            }
            float height = box.height;
            box.height = Math.max(0f, height - above - below);
            ctx.canvas().save().translate(0f, above / box.zoom);
            try {
                Radii own = radiiOf(style, box.width(), box.height(), new Radii());
                if (legend == null) paintSelf(box, style, ctx, own);
                else paintFieldset(box, legend, above / box.zoom, style, ctx, own);
            } finally {
                ctx.canvas().restore();
                box.height = height;
            }
            return;
        }
        float width = box.width, height = box.height, total = 0f, before = 0f;
        for (int i = 0; i < lines.length; i += 4) total += lines[i + 2];
        float zoom = box.zoom;
        // Room for what reaches past the box, as a shadow does; never past a join between two lines
        float reach = 64f;
        for (int i = 0; i < lines.length; i += 4) {
            float x = lines[i] / zoom, y = lines[i + 1] / zoom, w = lines[i + 2] / zoom, h = lines[i + 3] / zoom;
            float left = i == 0 ? reach : 0f, right = i + 4 == lines.length ? reach : 0f;
            box.width = total;
            box.height = lines[i + 3];
            ctx.canvas().save().clip(x - left, y - reach, w + left + right, h + 2f * reach)
                    .translate(x - before / zoom, y);
            try {
                paintSelf(box, style, ctx, radiiOf(style, box.width(), box.height(), new Radii()));
            } finally {
                ctx.canvas().restore();
                box.width = width;
                box.height = height;
            }
            before += lines[i + 2];
        }
    }

    /** {@link #paintSelf} with no border behind {@code legend}, which starts {@code above} the box. */
    private void paintFieldset(Box box, Box legend, float above, ComputedStyle style, CgUiPaintContext ctx, Radii radii) {
        CgCanvas canvas = ctx.canvas();
        long loading = canvas.incompleteDraws();
        float width = box.width(), height = box.height(), reach = 64f;
        paintBoxShadow(box, style, ctx, radii, false);
        paintBackground(box, style, ctx, radii, false);
        paintBoxShadow(box, style, ctx, radii, true);
        CgCornerRadii corners = corners(box, radii);
        float left = legend.x(), top = -above, right = left + legend.width(), bottom = top + Math.max(legend.height(), box.border().top);
        canvas.save().clip(CgVectorPath.builder()
                .moveTo(-reach, -reach).lineTo(width + reach, -reach).lineTo(width + reach, height + reach).lineTo(-reach, height + reach).close()
                .moveTo(left, top).lineTo(right, top).lineTo(right, bottom).lineTo(left, bottom).close()
                .fillRule(CgFillRule.EVEN_ODD).build());
        CgUiImage borderImage = style.get(StylePropertyRegistry.BORDER_IMAGE_SOURCE);
        if (borderImage != CgUiImage.NONE) paintBorderImage(box, style, ctx, borderImage, radii);
        else bordered(images.image(ctx, CgUiImage.NONE, 0f, 0f, width, height).radii(corners), ctx, box, style, corners);
        canvas.restore();
        paintAgainIfLoading(box, ctx, loading);
    }

    private void paintSelf(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii) {
        long loading = ctx.canvas().incompleteDraws();
        CgUiImage borderImage = style.get(StylePropertyRegistry.BORDER_IMAGE_SOURCE);
        BorderShape shape = style.get(StylePropertyRegistry.BORDER_SHAPE);
        if (!shape.isNone()) {
            paintBorderShape(box, style, ctx, shape);
            paintAgainIfLoading(box, ctx, loading);
            return;
        }
        if (radii.shaped() || radii.cuts() != 0 && (borderImage != CgUiImage.NONE || !plainBorder(box, style))) {
            paintShaped(box, style, ctx, radii, borderImage);
            paintAgainIfLoading(box, ctx, loading);
            return;
        }
        // CSS's order: outer shadows under the background, inset ones over it
        paintBoxShadow(box, style, ctx, radii, false);
        paintBackground(box, style, ctx, radii, borderImage == CgUiImage.NONE);
        paintColumnRules(box, style, ctx);
        paintBoxShadow(box, style, ctx, radii, true);
        if (borderImage != CgUiImage.NONE) paintBorderImage(box, style, ctx, borderImage, radii);
        paintAgainIfLoading(box, ctx, loading);
    }

    /** Never filled: what a background already clipped to its shape is painted with. */
    private static final Radii SQUARE = new Radii();

    /**
     * Whether one ring draws the box's whole border, so its corners may be cut: a dashed line follows a cut corner only
     * as a path.
     */
    private static boolean plainBorder(Box box, ComputedStyle style) {
        FloatRect b = box.border();
        return (b.top <= 0f || plain(style.get(StylePropertyRegistry.BORDER_TOP_STYLE)))
                && (b.right <= 0f || plain(style.get(StylePropertyRegistry.BORDER_RIGHT_STYLE)))
                && (b.bottom <= 0f || plain(style.get(StylePropertyRegistry.BORDER_BOTTOM_STYLE)))
                && (b.left <= 0f || plain(style.get(StylePropertyRegistry.BORDER_LEFT_STYLE)));
    }

    /** {@link #paintSelf} for corners only a path can draw: the same order, each part held to the outline. */
    private void paintShaped(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii, CgUiImage borderImage) {
        CgCanvas canvas = ctx.canvas();
        float width = box.width(), height = box.height();
        FloatRect b = box.border();
        float[] widths = {b.top, b.right, b.bottom, b.left};
        CornerShapes.shadows(canvas, width, height, radii, widths, box.boxShadows(style, false), false);
        CgVectorPath outline = CornerShapes.outline(0f, 0f, width, height, radii);
        paintBackgroundIn(outline, box, style, ctx);
        CornerShapes.shadows(canvas, width, height, radii, widths, box.boxShadows(style, true), true);
        if (borderImage != CgUiImage.NONE) {
            canvas.save();
            canvas.clip(outline);
            paintBorderImage(box, style, ctx, borderImage, SQUARE);
            canvas.restore();
            return;
        }
        if (b.left <= 0f && b.top <= 0f && b.right <= 0f && b.bottom <= 0f) return;
        int current = style.get(StylePropertyRegistry.COLOR);
        CornerShapes.border(canvas, width, height, widths,
                new int[]{style.get(StylePropertyRegistry.BORDER_TOP_COLOR).resolve(current),
                        style.get(StylePropertyRegistry.BORDER_RIGHT_COLOR).resolve(current),
                        style.get(StylePropertyRegistry.BORDER_BOTTOM_COLOR).resolve(current),
                        style.get(StylePropertyRegistry.BORDER_LEFT_COLOR).resolve(current)},
                new BorderStyle[]{style.get(StylePropertyRegistry.BORDER_TOP_STYLE),
                        style.get(StylePropertyRegistry.BORDER_RIGHT_STYLE),
                        style.get(StylePropertyRegistry.BORDER_BOTTOM_STYLE),
                        style.get(StylePropertyRegistry.BORDER_LEFT_STYLE)},
                radii);
    }

    /** {@code border-shape}: the shadows and background to the outer shape, then the border along it. */
    private void paintBorderShape(Box box, ComputedStyle style, CgUiPaintContext ctx, BorderShape shape) {
        CgCanvas canvas = ctx.canvas();
        float width = box.width(), height = box.height();
        CgVectorPath outer = ClipGeometry.path(shape.outer(), box, clipPathRect);
        CornerShapes.shadows(canvas, width, height, outer, box.boxShadows(style, false), false);
        canvas.save();
        canvas.clip(outer);
        paintBackground(box, style, ctx, SQUARE, false);
        canvas.restore();
        CornerShapes.shadows(canvas, width, height, outer, box.boxShadows(style, true), true);
        float stroke = box.border().top;
        if (stroke <= 0f) return;
        int colour = style.get(StylePropertyRegistry.BORDER_TOP_COLOR).resolve(style.get(StylePropertyRegistry.COLOR));
        if (shape.inner() != null) {
            CgVectorPath between = CgVectorPath.builder().add(outer).add(ClipGeometry.path(shape.inner(), box, clipPathRect))
                    .fillRule(CgFillRule.EVEN_ODD).build();
            canvas.fill(between, colour);
            return;
        }
        BorderStyle line = style.get(StylePropertyRegistry.BORDER_TOP_STYLE);
        canvas.stroke(outer, BorderLines.stroked(line)
                ? BorderLines.dashes(line, stroke, 2f * (width + height), true) : CgStroke.of(stroke), colour);
    }

    /** One side of CSS {@code box-shadow}: the canvas clips an outer one out of the box and an inset one into it. */
    private void paintBoxShadow(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii, boolean inset) {
        CgShadow[] shadows = box.boxShadows(style, inset);
        if (box.shadowLoading && !style.get(StylePropertyRegistry.BOX_SHADOW).isEmpty()) ctx.canvas().loading();
        if (shadows == null) return;
        CgCanvasBox shape = ctx.canvas().box(0f, 0f, box.width(), box.height()).shadows(shadows);
        if (!radii.isZero()) shape.radii(corners(box, radii));
        if (inset) {
            // No colour: the widths alone say where the padding box is
            FloatRect b = box.border();
            shape.border(b.top, b.right, b.bottom, b.left, 0, 0, 0, 0);
        } else {
            UIElement from = backgroundNode(box.node());
            if (from == box.node() && style.get(StylePropertyRegistry.BACKGROUND_COLOR) >>> 24 == 255
                    && colorClip(style, style.get(StylePropertyRegistry.BACKGROUND_IMAGE)) == BoxOrigin.BORDER_BOX) {
                shape.covered();
            }
        }
        shape.draw();
    }

    /**
     * A {@code material()} draws nothing until it has loaded, and counts as incomplete on the canvas: the element paints
     * again, as a label with a glyph still generating does.
     */
    private static ImageRendering rendering(ComputedStyle style) {
        return style.get(StylePropertyRegistry.IMAGE_RENDERING);
    }

    private static void paintAgainIfLoading(Box box, CgUiPaintContext ctx, long incompleteBefore) {
        if (ctx.canvas().incompleteDraws() != incompleteBefore) box.node().repaint();
    }

    /** CSS {@code border-image}, in the border's place; the border itself where the image cannot be read. */
    private void paintBorderImage(Box box, ComputedStyle style, CgUiPaintContext ctx, CgUiImage source, Radii radii) {
        // The background may have been another node's, in its theme
        images.in(box.node().getStyle().environment().theme());
        images.at(ctx.canvas().deviceScale());
        borderImageOutsets(box, style, outsets);
        FloatRect b = box.border();
        images.borderImage(ctx, source, style.get(StylePropertyRegistry.BORDER_IMAGE_SLICE),
                style.get(StylePropertyRegistry.BORDER_IMAGE_WIDTH), style.get(StylePropertyRegistry.BORDER_IMAGE_REPEAT),
                -outsets[0], -outsets[1], box.width() + outsets[0] + outsets[2], box.height() + outsets[1] + outsets[3],
                b.left, b.top, b.right, b.bottom, WHITE, rendering(style), outsetCorners(corners(box, radii), outsets),
                () -> bordered(images.image(ctx, CgUiImage.NONE, 0f, 0f, box.width(), box.height())
                        .radii(corners(box, radii)), ctx, box, style, corners(box, radii)));
    }

    private final float[] outsets = new float[4];

    /** The box's curves carried out to the border image area: each radius grown by its side's outset. */
    @Nullable
    private static CgCornerRadii outsetCorners(@Nullable CgCornerRadii r, float[] ltrb) {
        if (r == null || ltrb[0] == 0f && ltrb[1] == 0f && ltrb[2] == 0f && ltrb[3] == 0f) return r;
        float left = ltrb[0], top = ltrb[1], right = ltrb[2], bottom = ltrb[3];
        return new CgCornerRadii(
                grown(r.topLeftX(), left), grown(r.topLeftY(), top), grown(r.topRightX(), right), grown(r.topRightY(), top),
                grown(r.bottomRightX(), right), grown(r.bottomRightY(), bottom), grown(r.bottomLeftX(), left),
                grown(r.bottomLeftY(), bottom));
    }

    /** A square corner stays square however far it is carried out. */
    private static float grown(float radius, float by) {
        return radius > 0f ? radius + by : 0f;
    }

    /** How far {@code border-image-outset} grows the box on each side, as {@code left, top, right, bottom}. */
    private static void borderImageOutsets(Box box, ComputedStyle style, float[] ltrb) {
        sidesOutsets(box, style.get(StylePropertyRegistry.BORDER_IMAGE_OUTSET), ltrb);
    }

    private static void sidesOutsets(Box box, BorderImageSides sides, float[] ltrb) {
        FloatRect b = box.border();
        ltrb[0] = sides.left().resolve(b.left, 0f, 0f);
        ltrb[1] = sides.top().resolve(b.top, 0f, 0f);
        ltrb[2] = sides.right().resolve(b.right, 0f, 0f);
        ltrb[3] = sides.bottom().resolve(b.bottom, 0f, 0f);
    }

    /**
     * The background held to {@code outline}. One flat colour fills the path itself, and none draws nothing: a path clip
     * is a layer, which costs passes and a texture and cannot be kept from one frame to the next.
     */
    private void paintBackgroundIn(CgVectorPath outline, Box box, ComputedStyle style, CgUiPaintContext ctx) {
        CgCanvas canvas = ctx.canvas();
        ComputedStyle painted = paintedBackground(box, style);
        if (painted == null) return;
        if (painted.get(StylePropertyRegistry.BACKGROUND_IMAGE) == CgUiImage.NONE) {
            int color = painted.get(StylePropertyRegistry.BACKGROUND_COLOR);
            if ((color >>> 24) == 0) return;
            if (wholeBox(box, colorClip(painted, CgUiImage.NONE))) {
                canvas.fill(outline, color);
                return;
            }
        }
        canvas.save();
        canvas.clip(outline);
        paintBackground(box, style, ctx, SQUARE, false);
        canvas.restore();
    }

    /** The style whose background {@code box} paints, or null when it paints none. */
    @Nullable
    private static ComputedStyle paintedBackground(Box box, ComputedStyle style) {
        // A canvas paints its root's background, which the root then leaves out. @see UIElement#backgroundFrom
        UIElement from = backgroundNode(box.node());
        ComputedStyle painted = from == null ? null : from == box.node() ? style : from.computedStyle();
        // The letters draw this one, those of this element and everything in it
        return painted != null && painted.get(StylePropertyRegistry.BACKGROUND_CLIP).at(0) == BoxOrigin.TEXT
                ? null : painted;
    }

    /** The box whose clipped background the letters being painted draw, or null. */
    @Nullable
    private Box behindBox;

    /**
     * Places {@link #behindBox}'s padding box in {@code box}'s coordinates, and answers a key for what its letters
     * draw, so a move or a resize records them again.
     */
    private float behindKey(Box box, CgUiPaintContext ctx, ComputedStyle behind) {
        float x = 0f, y = 0f, width = 0f, height = 0f;
        // A block draws the lines in it itself, and they seldom fill it
        if (behindBox != null && (behindBox != box || box.inlineRuns != null)) {
            Vector2f at = Box.originIn(box, behindBox);
            FloatRect border = behindBox.border();
            x = border.left - at.x;
            y = border.top - at.y;
            width = behindBox.width() - border.left - border.right;
            height = behindBox.height() - border.top - border.bottom;
        }
        ctx.textBehindArea(x, y, width, height);
        int key = System.identityHashCode(behind);
        key = 31 * key + Float.floatToIntBits(x);
        key = 31 * key + Float.floatToIntBits(y);
        key = 31 * key + Float.floatToIntBits(width);
        key = 31 * key + Float.floatToIntBits(height);
        return key >>> 8;
    }

    /** The style whose background {@code box} draws through its letters and its subtree's, or null. */
    @Nullable
    private static ComputedStyle clippedToText(Box box) {
        UIElement from = backgroundNode(box.node());
        if (from == null) return null;
        ComputedStyle style = from.computedStyle();
        return style.get(StylePropertyRegistry.BACKGROUND_CLIP).at(0) == BoxOrigin.TEXT ? style : null;
    }

    private void paintBackground(Box box, ComputedStyle style, CgUiPaintContext ctx, Radii radii, boolean bordered) {
        float width = box.width(), height = box.height();
        CgCornerRadii corners = corners(box, radii);

        // CSS's order: the colour, then the image over it, then the border. The tint multiplies the image alone.
        UIElement from = backgroundNode(box.node());
        ComputedStyle painted = paintedBackground(box, style);
        if (from != null) images.in(from.getStyle().environment().theme());
        CgUiImage background = painted == null ? CgUiImage.NONE : painted.get(StylePropertyRegistry.BACKGROUND_IMAGE);
        int backgroundColor = painted == null ? 0 : painted.get(StylePropertyRegistry.BACKGROUND_COLOR);
        boolean filled = (backgroundColor >>> 24) != 0;
        // An icon, a mark or a painter rounds nothing itself, so a rounded box cuts it
        if (painted != null && (!coversBox(box, painted, ctx, background, filled)
                || corners != null && drawsSquare(background))) {
            paintPlacedBackground(box, style, painted, ctx, background, backgroundColor, bordered, corners);
            return;
        }
        if (background == CgUiImage.NONE) {
            CgUiImagePainter.Draw draw = filled ? images.fill(ctx, backgroundColor, 0f, 0f, width, height)
                    : images.image(ctx, CgUiImage.NONE, 0f, 0f, width, height);
            if (bordered) bordered(draw.radii(corners), ctx, box, style, corners);
            else draw.radii(corners).draw();
            return;
        }
        PaintBlendList blends = painted.get(StylePropertyRegistry.BACKGROUND_BLEND_MODE);
        if (!blends.equals(PaintBlendList.NORMAL)) {
            paintBlendedBackground(box, painted, ctx, background, backgroundColor, blends, corners);
            if (bordered) bordered(images.image(ctx, CgUiImage.NONE, 0f, 0f, width, height).radii(corners), ctx, box, style, corners);
            return;
        }
        if (filled) images.fill(ctx, backgroundColor, 0f, 0f, width, height).radii(corners).draw();
        CgUiImagePainter.Draw draw = images.image(ctx, background, 0f, 0f, width, height)
                .color(painted.get(StylePropertyRegistry.BACKGROUND_TINT)).radii(corners).rendering(rendering(style));
        if (bordered) bordered(draw, ctx, box, style, corners);
        else draw.draw();
    }

    /**
     * Whether the background is the border box and nothing else, so one primitive draws it with the border: no clip
     * inside the border, and one tile of every image exactly over the box.
     */
    private boolean coversBox(Box box, ComputedStyle painted, CgUiPaintContext ctx, CgUiImage background, boolean filled) {
        if (filled && !wholeBox(box, colorClip(painted, background))) return false;
        if (background == CgUiImage.NONE) return true;
        images.at(ctx.canvas().deviceScale());
        if (background instanceof CgUiImage.Layers layers) {
            for (int i = 0; i < layers.layers().size(); i++) {
                if (!tileCoversBox(box, painted, layers.layers().get(i), i)) return false;
            }
            return true;
        }
        return tileCoversBox(box, painted, background, 0);
    }

    /** Whether cutting at {@code clip} cuts nothing off the box. */
    private boolean wholeBox(Box box, BoxOrigin clip) {
        if (clip == BoxOrigin.BORDER_BOX) return true;
        originBox(box, clip, originBox);
        return originBox[2] == box.width() && originBox[3] == box.height();
    }

    private boolean tileCoversBox(Box box, ComputedStyle painted, CgUiImage layer, int index) {
        if (!wholeBox(box, clipAt(painted, index))) return false;
        layBackground(box, painted, layer, index);
        return laid[0] == 0f && laid[1] == 0f && laid[2] == box.width() && laid[3] == box.height();
    }

    /** Whether {@code image} is drawn without heed to the box's corners. */
    private static boolean drawsSquare(CgUiImage image) {
        return switch (image) {
            case CgUiImage.Icon i -> true;
            case CgUiImage.Mark m -> true;
            case CgUiImage.Painted p -> true;
            case CgUiImage.Layers l -> {
                for (CgUiImage layer : l.layers()) if (drawsSquare(layer)) yield true;
                yield false;
            }
            default -> false;
        };
    }

    /** Where layer {@code index} is cut off: {@code border-area} paints as the whole box. */
    private static BoxOrigin clipAt(ComputedStyle painted, int index) {
        BoxOrigin clip = painted.get(StylePropertyRegistry.BACKGROUND_CLIP).at(index);
        return clip == BoxOrigin.BORDER_AREA ? BoxOrigin.BORDER_BOX : clip;
    }

    /** The colour is cut where the bottom layer is. */
    private static BoxOrigin colorClip(ComputedStyle painted, CgUiImage background) {
        int bottom = background instanceof CgUiImage.Layers l ? l.layers().size() - 1 : 0;
        return clipAt(painted, bottom);
    }

    /** One tile of layer {@code index}, as its origin, size, position and attachment put it, in {@link #laid}. */
    private void layBackground(Box box, ComputedStyle painted, CgUiImage layer, int index) {
        UIElement area = box.node().backgroundArea();
        BackgroundAttachment attachment = painted.get(StylePropertyRegistry.BACKGROUND_ATTACHMENT).at(index);
        Box page = box.tree.root();
        if (attachment == BackgroundAttachment.FIXED && page != null && !underTransform(box)) {
            // The viewport is the document's box, seen from this one
            box.paintsByPlace = true;
            Vector2f at = Box.originIn(page, box);
            originBox[0] = at.x;
            originBox[1] = at.y;
            originBox[2] = page.width() * page.zoom() / box.zoom();
            originBox[3] = page.height() * page.zoom() / box.zoom();
        } else if (area != null && area.box() != null) {
            originBox(area.box(), painted.get(StylePropertyRegistry.BACKGROUND_ORIGIN).at(index), originBox);
            Vector2f at = Box.originIn(area.box(), box);
            originBox[0] += at.x;
            originBox[1] += at.y;
        } else {
            originBox(box, painted.get(StylePropertyRegistry.BACKGROUND_ORIGIN).at(index), originBox);
        }
        if (attachment == BackgroundAttachment.LOCAL) {
            // Over everything the box scrolls, and moving with it
            originBox[0] -= box.scrollLeft();
            originBox[1] -= box.scrollTop();
            originBox[2] += Math.max(0f, box.scrollWidth() - box.clientWidth());
            originBox[3] += Math.max(0f, box.scrollHeight() - box.clientHeight());
        }
        DrawableFit size = painted.get(StylePropertyRegistry.BACKGROUND_SIZE).at(index);
        if (size == DrawableFit.NONE && !images.sizesItself(layer)) size = DrawableFit.FILL;
        DrawableAlign.Axis across = painted.get(StylePropertyRegistry.BACKGROUND_POSITION_X).at(index);
        DrawableAlign.Axis down = painted.get(StylePropertyRegistry.BACKGROUND_POSITION_Y).at(index);
        images.fit(layer, originBox[0], originBox[1], originBox[2], originBox[3], size,
                across.factor(), across.offset(), down.factor(), down.offset(), laid);
        fitTiles(painted.get(StylePropertyRegistry.BACKGROUND_REPEAT).at(index), laid, step, originBox);
    }

    /** Whether {@code box} or what holds it is transformed: a fixed background in there moves with it, as in CSS. */
    private static boolean underTransform(Box box) {
        for (Box each = box; each != null; each = each.host()) {
            if (!each.transform().isIdentity()) return true;
        }
        return false;
    }

    /** {@code mask-position} of a layer, one axis of it replaced by {@code -webkit-mask-position-x} or {@code -y} where set. */
    /** Where {@code mask-position} puts layer {@code index}, the {@code -webkit-} per-axis properties included. */
    public static DrawableAlign maskPosition(ComputedStyle style, int index) {
        DrawableAlign align = style.get(StylePropertyRegistry.MASK_POSITION).at(index);
        if (style.isSet(WebkitAxisProperties.WEBKIT_MASK_POSITION_X)) {
            DrawableAlign.Axis across = style.get(WebkitAxisProperties.WEBKIT_MASK_POSITION_X).at(index);
            align = DrawableAlign.of(across.factor(), across.offset(), align.yFactor(), align.yOffset());
        }
        if (style.isSet(WebkitAxisProperties.WEBKIT_MASK_POSITION_Y)) {
            DrawableAlign.Axis down = style.get(WebkitAxisProperties.WEBKIT_MASK_POSITION_Y).at(index);
            align = DrawableAlign.of(align.xFactor(), align.xOffset(), down.factor(), down.offset());
        }
        return align;
    }

    /** How far each tile laid last is from the next, across and down: its size, unless {@code space} puts air between. */
    private final float[] step = new float[2];

    /**
     * {@code round} and {@code space}, over the area {@code origin} a tile is placed in: resizes or moves the first
     * tile in {@code tile}, and sets {@code step} to what the next is from it.
     */
    public static void fitTiles(BackgroundRepeat repeat, float[] tile, float[] step, float[] origin) {
        for (int axis = 0; axis < 2; axis++) {
            float size = tile[axis + 2], room = origin[axis + 2];
            step[axis] = size;
            if (!(size > 0f) || !(room > 0f)) continue;
            BackgroundRepeat.Mode mode = axis == 0 ? repeat.x() : repeat.y();
            if (mode == BackgroundRepeat.Mode.ROUND) {
                tile[axis + 2] = step[axis] = room / Math.max(1, Math.round(room / size));
                tile[axis] = origin[axis];
            } else if (mode == BackgroundRepeat.Mode.SPACE) {
                int fit = (int) (room / size);
                // Fewer than two have no gap to share: one stays where its position put it, and is not repeated
                if (fit < 2) {
                    step[axis] = Float.MAX_VALUE;
                } else {
                    tile[axis] = origin[axis];
                    step[axis] = size + (room - fit * size) / (fit - 1);
                }
            }
        }
    }

    /** A background that is tiled, placed or clipped: the colour, each image's tiles inside the clip, then the border. */
    private void paintPlacedBackground(Box box, ComputedStyle style, ComputedStyle painted, CgUiPaintContext ctx,
                                       CgUiImage background, int color, boolean bordered,
                                       @Nullable CgCornerRadii corners) {
        CgCanvas canvas = ctx.canvas();
        float width = box.width(), height = box.height();
        images.at(canvas.deviceScale());
        // Layers cut in different places each push their own clip
        boolean cutApart = painted.get(StylePropertyRegistry.BACKGROUND_CLIP).values().size() > 1;
        canvas.save();
        try {
            if (!cutApart) cut(canvas, box, clipAt(painted, 0), corners);
            PaintBlendList blends = painted.get(StylePropertyRegistry.BACKGROUND_BLEND_MODE);
            if (blends.equals(PaintBlendList.NORMAL)) {
                paintLayers(box, painted, ctx, background, color, blends, cutApart, corners);
            } else {
                try (CgCanvasLayer group = canvas.layer(0f, 0f, width, height)) {
                    paintLayers(box, painted, ctx, background, color, blends, cutApart, corners);
                }
            }
        } finally {
            canvas.restore();
        }
        if (bordered) bordered(images.image(ctx, CgUiImage.NONE, 0f, 0f, width, height).radii(corners), ctx, box, style, corners);
    }

    /** Cuts to the box {@code clip} names, following the corners in. */
    private void cut(CgCanvas canvas, Box box, BoxOrigin clip, @Nullable CgCornerRadii corners) {
        originBox(box, clip, originBox);
        float x = originBox[0], y = originBox[1], w = originBox[2], h = originBox[3];
        if (corners == null) {
            canvas.clip(x, y, w, h);
        } else {
            canvas.clip(x, y, w, h, clip == BoxOrigin.BORDER_BOX ? corners
                    : insetCorners(corners, x, y, box.width() - x - w, box.height() - y - h));
        }
    }

    private void paintLayers(Box box, ComputedStyle painted, CgUiPaintContext ctx, CgUiImage background, int color,
                             PaintBlendList blends, boolean cutApart, @Nullable CgCornerRadii corners) {
        CgCanvas canvas = ctx.canvas();
        if ((color >>> 24) != 0) {
            canvas.save();
            try {
                BoxOrigin clip = colorClip(painted, background);
                if (cutApart) cut(canvas, box, clip, corners);
                originBox(box, clip, originBox);
                images.fill(ctx, color, originBox[0], originBox[1], originBox[2], originBox[3]).draw();
            } finally {
                canvas.restore();
            }
        }
        if (background == CgUiImage.NONE) return;
        List<CgUiImage> layers = background instanceof CgUiImage.Layers l ? l.layers() : List.of(background);
        int tint = painted.get(StylePropertyRegistry.BACKGROUND_TINT);
        ImageRendering rendering = rendering(painted);
        for (int i = layers.size() - 1; i >= 0; i--) {
            CgUiImage layer = layers.get(i);
            BoxOrigin clip = clipAt(painted, i);
            canvas.save();
            try {
                if (cutApart) cut(canvas, box, clip, corners);
                originBox(box, clip, originBox);
                float x = originBox[0], y = originBox[1], w = originBox[2], h = originBox[3];
                BackgroundRepeat repeat = painted.get(StylePropertyRegistry.BACKGROUND_REPEAT).at(i);
                layBackground(box, painted, layer, i);
                PaintBlend blend = blends.at(i);
                if (blend == PaintBlend.NORMAL) {
                    tiles(ctx, layer, tint, rendering, repeat, step, laid[0], laid[1], laid[2], laid[3], x, y, w, h);
                    continue;
                }
                try (CgCanvasLayer over = canvas.layer(x, y, w, h)
                        .blend(blend == PaintBlend.PLUS_LIGHTER ? CgBlendMode.PLUS : blend.mode())) {
                    tiles(ctx, layer, tint, rendering, repeat, step, laid[0], laid[1], laid[2], laid[3], x, y, w, h);
                }
            } finally {
                canvas.restore();
            }
        }
    }

    /** At most this many copies of one image, so a one-pixel tile on a screen-sized box cannot stall a frame. */
    private static final int MOST_TILES = 4096;

    /** {@code image} at {@code tx, ty, tw, th}, and again across {@code x, y, w, h} the ways {@code repeat} says. */
    private void tiles(CgUiPaintContext ctx, CgUiImage image, int tint, ImageRendering rendering, BackgroundRepeat repeat,
                       float[] apart, float tx, float ty, float tw, float th, float x, float y, float w, float h) {
        if (!(tw > 0f) || !(th > 0f)) return;
        float left = tx, top = ty, right = tx + tw, bottom = ty + th;
        float across = apart[0] > 0f ? apart[0] : tw, down = apart[1] > 0f ? apart[1] : th;
        if (repeat.across() && across != Float.MAX_VALUE) {
            left = tx - (float) Math.ceil((tx - x) / across) * across;
            right = x + w;
        }
        if (repeat.down() && down != Float.MAX_VALUE) {
            top = ty - (float) Math.ceil((ty - y) / down) * down;
            bottom = y + h;
        }
        int drawn = 0;
        for (float at = top; at < bottom && drawn < MOST_TILES; at += down) {
            for (float along = left; along < right && drawn < MOST_TILES; along += across, drawn++) {
                images.image(ctx, image, along, at, tw, th).color(tint).rendering(rendering).draw();
            }
        }
    }

    /** Each corner less the inset on its sides: the curve of a box inside a rounded one. */
    static CgCornerRadii insetCorners(CgCornerRadii r, float left, float top, float right, float bottom) {
        return r.inset(top, right, bottom, left);
    }

    /**
     * The colour and the image layers in a group of their own, each layer blended with what the group holds under it:
     * CSS's isolated background.
     */
    private void paintBlendedBackground(Box box, ComputedStyle painted, CgUiPaintContext ctx, CgUiImage background,
                                        int color, PaintBlendList blends, @Nullable CgCornerRadii corners) {
        CgCanvas canvas = ctx.canvas();
        float width = box.width(), height = box.height();
        int tint = painted.get(StylePropertyRegistry.BACKGROUND_TINT);
        List<CgUiImage> layers = background instanceof CgUiImage.Layers l ? l.layers() : List.of(background);
        try (CgCanvasLayer group = canvas.layer(0f, 0f, width, height)) {
            if ((color >>> 24) != 0) images.fill(ctx, color, 0f, 0f, width, height).radii(corners).draw();
            for (int i = layers.size() - 1; i >= 0; i--) {
                PaintBlend blend = blends.at(i);
                CgUiImagePainter.Draw draw;
                if (blend == PaintBlend.NORMAL) {
                    draw = images.image(ctx, layers.get(i), 0f, 0f, width, height);
                    draw.color(tint).radii(corners).rendering(rendering(painted)).draw();
                    continue;
                }
                try (CgCanvasLayer layer = canvas.layer(0f, 0f, width, height)
                        .blend(blend == PaintBlend.PLUS_LIGHTER ? CgBlendMode.PLUS : blend.mode())) {
                    draw = images.image(ctx, layers.get(i), 0f, 0f, width, height);
                    draw.color(tint).radii(corners).rendering(rendering(painted)).draw();
                }
            }
        }
    }

    /** The filter {@code node} draws over what is behind it: none where its window does. @see UIElement#isBackdropBehind */
    static CgBackdropFilter backdrop(UIElement node, ComputedStyle style) {
        return node.isBackdropBehind() && node.backdropOver() == null ? CgBackdropFilter.NONE
                : style.get(StylePropertyRegistry.BACKDROP_FILTER);
    }

    /** Whose background {@code node} paints: its own, a child's it was handed, or none when its parent paints it. */
    @Nullable
    private static UIElement backgroundNode(UIElement node) {
        UIElement parent = node.parentElement();
        if (node.backgroundTaken() || parent != null && parent.backgroundFrom() == node) return null;
        UIElement from = node.backgroundFrom();
        return from != null && (from.parentElement() == node || from.backgroundTaken()) ? from : node;
    }

    /** Draws {@code draw} with the box's border, each side its own width, colour and line style. */
    private static void bordered(CgUiImagePainter.Draw draw, CgUiPaintContext ctx, Box box, ComputedStyle style,
                                 @Nullable CgCornerRadii corners) {
        if (CollapsedBorders.of(box)) {
            draw.draw();
            CollapsedBorders.paint(ctx.canvas(), box);
            return;
        }
        FloatRect b = box.border();
        if (b.left <= 0f && b.top <= 0f && b.right <= 0f && b.bottom <= 0f) {
            draw.draw();
            return;
        }
        int current = style.get(StylePropertyRegistry.COLOR);
        BorderStyle top = style.get(StylePropertyRegistry.BORDER_TOP_STYLE);
        BorderStyle right = style.get(StylePropertyRegistry.BORDER_RIGHT_STYLE);
        BorderStyle bottom = style.get(StylePropertyRegistry.BORDER_BOTTOM_STYLE);
        BorderStyle left = style.get(StylePropertyRegistry.BORDER_LEFT_STYLE);
        int topColour = style.get(StylePropertyRegistry.BORDER_TOP_COLOR).resolve(current);
        int rightColour = style.get(StylePropertyRegistry.BORDER_RIGHT_COLOR).resolve(current);
        int bottomColour = style.get(StylePropertyRegistry.BORDER_BOTTOM_COLOR).resolve(current);
        int leftColour = style.get(StylePropertyRegistry.BORDER_LEFT_COLOR).resolve(current);
        draw.border(BorderLines.edgeWidth(left, b.left), BorderLines.edgeWidth(top, b.top),
                BorderLines.edgeWidth(right, b.right), BorderLines.edgeWidth(bottom, b.bottom),
                BorderLines.edgeColour(left, leftColour, true), BorderLines.edgeColour(top, topColour, true),
                BorderLines.edgeColour(right, rightColour, false), BorderLines.edgeColour(bottom, bottomColour, false))
                .draw();
        if (plain(top) && plain(right) && plain(bottom) && plain(left)) return;
        BorderLines.paint(ctx.canvas(), box.width(), box.height(), new float[]{b.top, b.right, b.bottom, b.left},
                new int[]{topColour, rightColour, bottomColour, leftColour}, new BorderStyle[]{top, right, bottom, left},
                corners);
    }

    /** Whether one ring draws the whole side. */
    private static boolean plain(BorderStyle style) {
        return style != BorderStyle.DOUBLE && style != BorderStyle.GROOVE && style != BorderStyle.RIDGE
                && !BorderLines.stroked(style);
    }

    /**
     * A side of {@code inset} or {@code outset}: lit from the top left, so {@code inset} darkens the top and left and
     * lights the others, and {@code outset} the other way. Chromium's {@code CalculateInsetOutsetColor}, from
     * {@code box_border_painter.cc}, and {@code Color::Light} and {@code Dark}, from {@code color.cc} (BSD-3-Clause).
     */
    static int shaded(int argb, BorderStyle style, boolean topLeft) {
        if (style != BorderStyle.INSET && style != BorderStyle.OUTSET) return argb;
        boolean darken = (style == BorderStyle.INSET) == topLeft;
        float light = 0.2126f * linear(argb >> 16) + 0.7152f * linear(argb >> 8) + 0.0722f * linear(argb);
        // Near black there is nothing darker, so both are lit, one more than the other
        if (light <= 0.014443844f) return darken ? lit(argb, 0.33f) : lit(lit(argb, 0.33f), 0.33f);
        return darken ? lit(argb, -0.33f) : light > 0.83077f ? argb : lit(argb, 0.33f);
    }

    private static float linear(int channel) {
        float c = (channel & 0xFF) / 255f;
        return c <= 0.04045f ? c / 12.92f : (float) Math.pow((c + 0.055f) / 1.055f, 2.4f);
    }

    /** {@code argb} with its brightest channel {@code by} brighter, and the others in proportion. */
    private static int lit(int argb, float by) {
        int r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
        float v = Math.max(r, Math.max(g, b)) / 255f;
        if (v == 0f) return by < 0f ? argb : argb & 0xFF000000 | 0x545454;
        float times = Math.min(1f, Math.max(0f, v + by)) / v;
        return argb & 0xFF000000 | Math.round(r * times) << 16 | Math.round(g * times) << 8 | Math.round(b * times);
    }

    /** The box's corners as the canvas takes them, kept on the box while they hold; null when square. */
    @Nullable
    private static CgCornerRadii corners(Box box, Radii r) {
        if (r.isZero()) return null;
        return box.paintRadii = keep(box.paintRadii, r);
    }

    /** What every image of the tree is drawn by: its resolved resources are shared, its scratch is this painter's. */
    private final CgUiImagePainter images = new CgUiImagePainter();


    // ── Mask ─────────────────────────────────────────────────────────────────

    /** Lays the {@code mask} drawable's rectangle out into {@link #laid}. */
    /** The {@code mask-clip} box, grown by {@code mask-offset} as the mask's own area is. */
    private void clipMask(Box box, ComputedStyle style, MaskClip clip, CgCanvas canvas) {
        originBox(box, clip == MaskClip.PADDING_BOX ? BoxOrigin.PADDING_BOX
                : clip == MaskClip.CONTENT_BOX ? BoxOrigin.CONTENT_BOX : BoxOrigin.BORDER_BOX, originBox);
        LengthPercent offset = style.get(StylePropertyRegistry.MASK_OFFSET);
        float dx = offset == null ? 0f : offset.resolve(box.width());
        float dy = offset == null ? 0f : offset.resolve(box.height());
        canvas.clip(originBox[0] - dx, originBox[1] - dy, Math.max(0f, originBox[2] + 2f * dx),
                Math.max(0f, originBox[3] + 2f * dy));
    }

    private void layMask(Box box, ComputedStyle style, CgUiImage source, int index, CgCanvas canvas) {
        originBox(box, style.get(StylePropertyRegistry.MASK_ORIGIN).at(index), originBox);
        LengthPercent offset = style.get(StylePropertyRegistry.MASK_OFFSET);
        float offsetX = offset == null ? 0f : offset.resolve(originBox[2]);
        float offsetY = offset == null ? 0f : offset.resolve(originBox[3]);
        DrawableFit size = style.get(StylePropertyRegistry.MASK_SIZE).at(index);
        if (size == DrawableFit.NONE && !images.sizesItself(source)) size = DrawableFit.FILL;
        float[] into = maskInto;
        into[0] = originBox[0] - offsetX;
        into[1] = originBox[1] - offsetY;
        into[2] = Math.max(0f, originBox[2] + 2f * offsetX);
        into[3] = Math.max(0f, originBox[3] + 2f * offsetY);
        // On the pixels the box is on, or the fraction of one between them is cut off the mask's edges. Before the fit,
        // as Blink's BackgroundImageGeometry has it
        boolean whole = onWholePixels(box);
        if (whole) onPixels(canvas, into);
        images.fit(source, into[0], into[1], into[2], into[3], size, maskPosition(style, index), laid);
        fitTiles(style.get(StylePropertyRegistry.MASK_REPEAT).at(index), laid, step, originBox);
        // What the mask can reveal: the border box, grown or shrunk by mask-offset
        maskArea[0] = -offsetX;
        maskArea[1] = -offsetY;
        maskArea[2] = Math.max(0f, box.width() + 2f * offsetX);
        maskArea[3] = Math.max(0f, box.height() + 2f * offsetY);
        if (whole) onPixels(canvas, maskArea);
    }

    private final float[] maskInto = new float[4];

    /** The mask's one tile, and the area it repeats over, from the last {@link #layMask}. */
    private final float[] maskTile = new float[4], maskArea = new float[4], maskStep = new float[2];
    private boolean maskTiled;
    /** Whether each mask layer is laid by its own values rather than as one tile. */
    private boolean maskPerLayer;

    // ── Overlay and outline ──────────────────────────────────────────────────

    private void paintOverlay(Box box, ComputedStyle style, CgUiPaintContext ctx) {
        CgUiImage overlay = style.get(StylePropertyRegistry.OVERLAY);
        if (overlay == CgUiImage.NONE) return;
        images.in(box.node().getStyle().environment().theme());
        images.at(ctx.canvas().deviceScale());
        originBox(box, style.get(StylePropertyRegistry.OVERLAY_ORIGIN), originBox);
        images.fit(overlay, originBox[0], originBox[1], originBox[2], originBox[3],
                style.get(StylePropertyRegistry.OVERLAY_SIZE), style.get(StylePropertyRegistry.OVERLAY_POSITION), laid);
        // Cut by the box's corners as its background is, and by its padding box's overflow
        Radii shape = radiiOf(style, box.width(), box.height());
        BorderShape outlined = style.get(StylePropertyRegistry.BORDER_SHAPE);
        boolean cut = !outlined.isNone() || !shape.isZero() || box.clips() && (laid[0] < 0f || laid[1] < 0f
                || laid[0] + laid[2] > box.width() || laid[1] + laid[3] > box.height());
        if (cut) {
            ctx.canvas().save();
            if (!outlined.isNone()) ctx.canvas().clip(ClipGeometry.path(outlined.outer(), box, clipPathRect));
            else if (shape.isZero()) ctx.canvas().clip(0f, 0f, box.width(), box.height());
            else if (shape.shaped()) ctx.canvas().clip(CornerShapes.outline(0f, 0f, box.width(), box.height(), shape));
            else ctx.canvas().clip(0f, 0f, box.width(), box.height(), corners(box, shape));
        }
        // A mark takes the box's `color`; a picture keeps its own palette, multiplied by `overlay-tint`
        int color = overlay.followsColor() ? style.get(StylePropertyRegistry.COLOR) : WHITE;
        long loading = ctx.canvas().incompleteDraws();
        // A picture's strokes and picture-shadow, from its silhouette: those under it, the picture, those over it
        CgEffect effect = pictureEffect(box, style, color);
        ImageRendering rendering = rendering(style);
        CgPictureField field = images.pictureEffectsUnder(ctx, overlay, laid[0], laid[1], laid[2], laid[3], effect,
                rendering);
        images.image(ctx, overlay, laid[0], laid[1], laid[2], laid[3]).ink(style.get(StylePropertyRegistry.COLOR))
                .pictureTint(style.get(StylePropertyRegistry.OVERLAY_TINT)).rendering(rendering).draw();
        if (field != null) ctx.canvas().pictureEffects(field, laid[0], laid[1], laid[2], laid[3], effect, WHITE, true);
        if (cut) ctx.canvas().restore();
        paintAgainIfLoading(box, ctx, loading);
    }

    /** {@code outline-image-source} where there is one, else the stroke ring. */
    private void paintOutline(Box box, ComputedStyle style, CgUiPaintContext ctx) {
        CgUiImage source = style.get(StylePropertyRegistry.OUTLINE_IMAGE_SOURCE);
        if (source == CgUiImage.NONE) paintOutlineStroke(box, style, ctx);
        else paintOutlineImage(box, style, ctx, source);
    }

    /** Nothing under {@code outline-style: none} or with no width. */
    private void paintOutlineStroke(Box box, ComputedStyle style, CgUiPaintContext ctx) {
        float stroke = outlineStroke(style, box.width());
        if (stroke <= 0f) return;
        // The stroke measures inward from the shape's outer edge, a CSS outline grows outward from the offset edge: the
        // area is the offset edge grown by the width, and the inward stroke lands in the band
        Radii ring = outlineArea(box, style, stroke);
        int color = style.argb(StylePropertyRegistry.OUTLINE_COLOR);
        CgCornerRadii corners = ring.isZero() ? null : (ringRadii = keep(ringRadii, ring));
        BorderStyle line = lineStyle(style.get(StylePropertyRegistry.OUTLINE_STYLE));
        if (ring.shaped() || ring.cuts() != 0 && !plain(line)) {
            ctx.canvas().save().translate(outlineArea[0], outlineArea[1]);
            CornerShapes.border(ctx.canvas(), outlineArea[2], outlineArea[3], new float[]{stroke, stroke, stroke, stroke},
                    new int[]{color, color, color, color}, new BorderStyle[]{line, line, line, line}, ring);
            ctx.canvas().restore();
            return;
        }
        float edge = BorderLines.edgeWidth(line, stroke);
        int topLeft = BorderLines.edgeColour(line, color, true), bottomRight = BorderLines.edgeColour(line, color, false);
        CgCanvasBox rim = ctx.canvas().box(outlineArea[0], outlineArea[1], outlineArea[2], outlineArea[3])
                .fill(color & 0x00FFFFFF)
                .border(edge, edge, edge, edge, topLeft, bottomRight, bottomRight, topLeft);
        if (corners != null) rim.radii(corners);
        rim.draw();
        if (plain(line)) return;
        ctx.canvas().save().translate(outlineArea[0], outlineArea[1]);
        BorderLines.paint(ctx.canvas(), outlineArea[2], outlineArea[3], new float[]{stroke, stroke, stroke, stroke},
                new int[]{color, color, color, color}, new BorderStyle[]{line, line, line, line}, corners);
        ctx.canvas().restore();
    }

    /** An outline's line as a border's: {@code auto} is a solid line here. */
    private static BorderStyle lineStyle(OutlineStyle style) {
        return style == OutlineStyle.AUTO ? BorderStyle.SOLID : BorderStyle.valueOf(style.name());
    }

    /**
     * Over the offset edge grown by {@code outline-width}, so sliced edges of one width each fill the stroke's ring.
     * Whole, it is clipped to the area's curves; sliced, bent round them, and the stroke where it cannot be read.
     */
    private void paintOutlineImage(Box box, ComputedStyle style, CgUiPaintContext ctx, CgUiImage source) {
        float band = pictureBand(style, box.width());
        Radii ring = outlineArea(box, style, band);
        float x = outlineArea[0], y = outlineArea[1];
        float width = Math.max(0f, outlineArea[2]), height = Math.max(0f, outlineArea[3]);
        CgCornerRadii corners = ring.isZero() ? null : (ringRadii = keep(ringRadii, ring));
        images.in(box.node().getStyle().environment().theme());
        images.at(ctx.canvas().deviceScale());
        long loading = ctx.canvas().incompleteDraws();
        BorderImageSlice slice = style.get(StylePropertyRegistry.OUTLINE_IMAGE_SLICE);
        if (slice.isNone()) {
            images.image(ctx, source, x, y, width, height).radii(corners).rendering(rendering(style)).draw();
        } else {
            images.borderImage(ctx, source, slice, style.get(StylePropertyRegistry.OUTLINE_IMAGE_WIDTH),
                    style.get(StylePropertyRegistry.OUTLINE_IMAGE_REPEAT), x, y, width, height, band, band, band, band,
                    WHITE, rendering(style), corners, () -> paintOutlineStroke(box, style, ctx));
        }
        paintAgainIfLoading(box, ctx, loading);
    }

    /**
     * Lays the outline's outer rect into {@link #outlineArea} as {@code x, y, width, height}, the offset edge grown by
     * {@code band}, and answers its radii: the box's, each grown or shrunk by as much.
     */
    private Radii outlineArea(Box box, ComputedStyle style, float band) {
        float width = box.width(), height = box.height();
        float top = outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_TOP, height) + band;
        float bottom = outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_BOTTOM, height) + band;
        float left = outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_LEFT, width) + band;
        float right = outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_RIGHT, width) + band;
        // AROUND WHAT SHOWS while a clip-path cuts the box, its corners the clip's: the rim follows the reveal. A clip
        // reaching past the box (room for a shadow) cuts nothing there, and the rim stays on the box.
        float x = 0f, y = 0f;
        // RESOLVED AGAIN rather than carried from paintBox: the children painted in between share the one scratch.
        Radii ring = radiiOf(style, width, height);
        if (clipRect(box, style, outlineClip)) {
            float l = outlineClip[0], t = outlineClip[1], r = l + outlineClip[2], b = t + outlineClip[3];
            boolean cutLeft = l >= 0f, cutTop = t >= 0f, cutRight = r <= width, cutBottom = b <= height;
            x = Math.max(0f, l);
            y = Math.max(0f, t);
            width = Math.max(0f, Math.min(width, r) - x);
            height = Math.max(0f, Math.min(height, b) - y);
            if (cutTop || cutLeft) {
                ring.rxTL = outlineClip[4];
                ring.ryTL = outlineClip[5];
                ring.shapeTL = CornerShape.ROUND;
            }
            if (cutTop || cutRight) {
                ring.rxTR = outlineClip[6];
                ring.ryTR = outlineClip[7];
                ring.shapeTR = CornerShape.ROUND;
            }
            if (cutBottom || cutRight) {
                ring.rxBR = outlineClip[8];
                ring.ryBR = outlineClip[9];
                ring.shapeBR = CornerShape.ROUND;
            }
            if (cutBottom || cutLeft) {
                ring.rxBL = outlineClip[10];
                ring.ryBL = outlineClip[11];
                ring.shapeBL = CornerShape.ROUND;
            }
        }
        outlineArea[0] = x - left;
        outlineArea[1] = y - top;
        outlineArea[2] = width + left + right;
        outlineArea[3] = height + top + bottom;
        return ring.expand((left + right) * 0.5f, (top + bottom) * 0.5f);
    }

    /** @see #outlineArea -- the clip it rings, apart from {@link #clipPathRect}, which a child overwrites. */
    private final float[] outlineClip = new float[ClipGeometry.RECT];

    /** @see #outlineArea */
    private final float[] outlineArea = new float[4];

    /** {@code box}'s overlay picture's effect, or null when it draws the picture alone. */
    @Nullable
    private static CgEffect pictureEffect(Box box, ComputedStyle style, int color) {
        if (!CssEffects.affectsPictures(style)) return null;   // most boxes
        if (box.pictureEffects == null) box.pictureEffects = new CssEffects();
        return box.pictureEffects.pictureEffectOrNull(box.node().getStyle().getGeneralGroup(), style, color);
    }

    private static float resolve(@Nullable LengthPercent lp, float against) {
        return lp == null ? 0f : lp.resolve(against);
    }

    /**
     * How far this box paints in its OWN space, as {@code left, top, right, bottom}: its border box grown by the
     * outline and by whatever the node says it draws beyond it.
     *
     * <p>Here rather than in {@link BoxTree} because it is the same arithmetic {@link #paintOutline} does, and a layer
     * sized from a different answer than the one the painter draws is a clipped outline nobody looks for. The
     * subtree's share, and the clip {@code overflow} imposes on it, are the tree's: this is one box.</p>
     */
    static void localInk(Box box, float[] ltrb) {
        ComputedStyle style = box.node().computedStyle();
        float width = box.width(), height = box.height();
        float left = 0f, top = 0f, right = width, bottom = height;

        float grow = outlineGrowth(style, width);
        if (grow >= 0f) {
            // Offsets are commonly NEGATIVE here (`*` sets -2px), so this can subtract
            left = Math.min(left, -(outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_LEFT, width) + grow));
            right = Math.max(right, width + outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_RIGHT, width) + grow);
            top = Math.min(top, -(outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_TOP, height) + grow));
            bottom = Math.max(bottom, height + outlineOffset(style, StylePropertyRegistry.OUTLINE_OFFSET_BOTTOM, height) + grow);
        }

        if (style.get(StylePropertyRegistry.BORDER_IMAGE_SOURCE) != CgUiImage.NONE) {
            BorderImageSides sides = style.get(StylePropertyRegistry.BORDER_IMAGE_OUTSET);
            FloatRect b = box.border();
            left = Math.min(left, -sides.left().resolve(b.left, 0f, 0f));
            top = Math.min(top, -sides.top().resolve(b.top, 0f, 0f));
            right = Math.max(right, width + sides.right().resolve(b.right, 0f, 0f));
            bottom = Math.max(bottom, height + sides.bottom().resolve(b.bottom, 0f, 0f));
        }

        // An outer shadow: its offset and spread, and three sigma of its blur, one and a half blur radii
        ShadowList boxShadow = style.get(StylePropertyRegistry.BOX_SHADOW);
        for (int i = 0; i < boxShadow.size(); i++) {
            Shadow s = boxShadow.get(i);
            if (s.inset()) continue;
            float reach = s.spread() + 1.5f * s.blur();
            left = Math.min(left, s.x() - reach);
            top = Math.min(top, s.y() - reach);
            right = Math.max(right, width + s.x() + reach);
            bottom = Math.max(bottom, height + s.y() + reach);
        }

        // The overlay picture's strokes and shadows reach past the box by the effect's reach
        CgUiImage overlay = style.get(StylePropertyRegistry.OVERLAY);
        if (overlay != CgUiImage.NONE) {
            CgEffect effect = pictureEffect(box, style,
                    overlay.followsColor() ? style.get(StylePropertyRegistry.COLOR) : WHITE);
            if (effect != null) {
                float reach = effect.reach();
                left = Math.min(left, -reach);
                top = Math.min(top, -reach);
                right = Math.max(right, width + reach);
                bottom = Math.max(bottom, height + reach);
            }
        }

        InkOverflow declared = box.node().inkOverflow();
        if (!declared.isZero()) {
            left = Math.min(left, -declared.left());
            top = Math.min(top, -declared.top());
            right = Math.max(right, width + declared.right());
            bottom = Math.max(bottom, height + declared.bottom());
        }

        ltrb[0] = left;
        ltrb[1] = top;
        ltrb[2] = right;
        ltrb[3] = bottom;
    }

    /** One of the CSS box-model boxes, in the box's own space, as {@code x, y, width, height}. */
    private static void originBox(Box box, @Nullable BoxOrigin origin, float[] out) {
        float width = box.width(), height = box.height();
        if (origin == null || origin == BoxOrigin.BORDER_BOX) {
            out[0] = 0f;
            out[1] = 0f;
            out[2] = width;
            out[3] = height;
            return;
        }
        FloatRect b = box.border();
        float l = b.left, t = b.top, r = b.right, bo = b.bottom;
        if (origin == BoxOrigin.CONTENT_BOX) {
            FloatRect p = box.padding();
            l += p.left;
            t += p.top;
            r += p.right;
            bo += p.bottom;
        }
        out[0] = l;
        out[1] = t;
        out[2] = Math.max(0f, width - l - r);
        out[3] = Math.max(0f, height - t - bo);
    }

    // ── Fills and radii ──────────────────────────────────────────────────────

    /** The outline ring's corners as last drawn: a run of equal rings shares one. */
    @Nullable
    private CgCornerRadii ringRadii;

    /** {@code kept} while it equals {@code r}, else {@code r} as the canvas takes it. */
    private static CgCornerRadii keep(@Nullable CgCornerRadii kept, Radii r) {
        if (kept != null && kept.topLeftX() == r.rxTL && kept.topLeftY() == r.ryTL && kept.topRightX() == r.rxTR
                && kept.topRightY() == r.ryTR && kept.bottomRightX() == r.rxBR && kept.bottomRightY() == r.ryBR
                && kept.bottomLeftX() == r.rxBL && kept.bottomLeftY() == r.ryBL && kept.cuts() == r.cuts()) {
            return kept;
        }
        return new CgCornerRadii(r.rxTL, r.ryTL, r.rxTR, r.ryTR, r.rxBR, r.ryBR, r.rxBL, r.ryBL, r.cuts());
    }


    /**
     * The corners of a box's content box, as CSS clips replaced content such as an {@code <img>}: each outer radius less
     * the border and padding on its side. Null when every corner is square.
     *
     * <pre>{@code
     * corners = BoxPainter.contentCorners(box, computedStyle(), corners);   // keeps it while nothing moved
     * canvas.clip(left, top, width, height, corners);
     * }</pre>
     */
    @Nullable
    public static CgCornerRadii contentCorners(Box box, ComputedStyle style, @Nullable CgCornerRadii kept) {
        Radii r = radiiOf(style, box.width(), box.height(), new Radii());
        if (r.isZero()) return null;
        FloatRect b = box.border(), p = box.padding();
        float left = b.left + p.left, top = b.top + p.top, right = b.right + p.right, bottom = b.bottom + p.bottom;
        float tlx = clipped(r.rxTL, left, r.shapeTL), tly = clipped(r.ryTL, top, r.shapeTL);
        float trx = clipped(r.rxTR, right, r.shapeTR), try_ = clipped(r.ryTR, top, r.shapeTR);
        float brx = clipped(r.rxBR, right, r.shapeBR), bry = clipped(r.ryBR, bottom, r.shapeBR);
        float blx = clipped(r.rxBL, left, r.shapeBL), bly = clipped(r.ryBL, bottom, r.shapeBL);
        if (tlx + tly + trx + try_ + brx + bry + blx + bly == 0f) return null;
        if (kept != null && kept.topLeftX() == tlx && kept.topLeftY() == tly && kept.topRightX() == trx
                && kept.topRightY() == try_ && kept.bottomRightX() == brx && kept.bottomRightY() == bry
                && kept.bottomLeftX() == blx && kept.bottomLeftY() == bly && kept.cuts() == r.cuts()) {
            return kept;
        }
        return new CgCornerRadii(tlx, tly, trx, try_, brx, bry, blx, bly, r.cuts());
    }

    /** The eight resolved corner radii of a box. Filled by {@link #radiiOf}. */
    static final class Radii {
        float rxTL, ryTL, rxTR, ryTR, rxBR, ryBR, rxBL, ryBL;
        CornerShape shapeTL = CornerShape.ROUND, shapeTR = CornerShape.ROUND, shapeBR = CornerShape.ROUND,
                shapeBL = CornerShape.ROUND;

        /** Whether any corner is neither round nor cut straight, which only a path draws. @see CornerShapes */
        boolean shaped() {
            return shaped(rxTL, ryTL, shapeTL) || shaped(rxTR, ryTR, shapeTR) || shaped(rxBR, ryBR, shapeBR)
                    || shaped(rxBL, ryBL, shapeBL);
        }

        private static boolean shaped(float rx, float ry, CornerShape shape) {
            return rx > 0f && ry > 0f && !shape.equals(CornerShape.ROUND) && !shape.equals(CornerShape.BEVEL);
        }

        /** The corners cut straight, {@code corner-shape: bevel}, as {@link CgCornerRadii#cuts} has them. */
        int cuts() {
            return cut(rxTL, ryTL, shapeTL, CgCornerRadii.TOP_LEFT) | cut(rxTR, ryTR, shapeTR, CgCornerRadii.TOP_RIGHT)
                    | cut(rxBR, ryBR, shapeBR, CgCornerRadii.BOTTOM_RIGHT)
                    | cut(rxBL, ryBL, shapeBL, CgCornerRadii.BOTTOM_LEFT);
        }

        private static int cut(float rx, float ry, CornerShape shape, int corner) {
            return rx > 0f && ry > 0f && shape.equals(CornerShape.BEVEL) ? corner : 0;
        }

        /** A copy for the outline that many units inside this one; negative grows it. */
        Radii inset(float top, float right, float bottom, float left) {
            Radii in = new Radii();
            in.rxTL = shrink(rxTL, left, shapeTL); in.ryTL = shrink(ryTL, top, shapeTL);
            in.rxTR = shrink(rxTR, right, shapeTR); in.ryTR = shrink(ryTR, top, shapeTR);
            in.rxBR = shrink(rxBR, right, shapeBR); in.ryBR = shrink(ryBR, bottom, shapeBR);
            in.rxBL = shrink(rxBL, left, shapeBL); in.ryBL = shrink(ryBL, bottom, shapeBL);
            in.shapeTL = shapeTL;
            in.shapeTR = shapeTR;
            in.shapeBR = shapeBR;
            in.shapeBL = shapeBL;
            return in;
        }

        private static float shrink(float r, float by, CornerShape shape) {
            return r <= 0f ? 0f : Math.max(0f, r - by * shape.innerShrink());
        }

        boolean isZero() {
            return rxTL == 0f && ryTL == 0f && rxTR == 0f && ryTR == 0f && rxBR == 0f && ryBR == 0f && rxBL == 0f && ryBL == 0f;
        }

        /** Grows every non-zero radius IN PLACE, for the outline ring. */
        Radii expand(float dx, float dy) {
            rxTL = grow(rxTL, dx); ryTL = grow(ryTL, dy);
            rxTR = grow(rxTR, dx); ryTR = grow(ryTR, dy);
            rxBR = grow(rxBR, dx); ryBR = grow(ryBR, dy);
            rxBL = grow(rxBL, dx); ryBL = grow(ryBL, dy);
            return this;
        }

        private static float grow(float r, float d) {
            return r <= 0f ? 0f : Math.max(0f, r + d);
        }
    }

    /**
     * <b>The radii scratch, and the rule that makes it safe: it is filled immediately before it is read, and never
     * read across anything that can paint another box.</b> So {@link #paintSelf} takes it (it runs before this box's
     * children) while {@link #paintOutline} resolves it again (it runs after them).
     */
    private final Radii radii = new Radii();

    /** @see #radii */
    private final float[] originBox = new float[4];

    /** @see #radii */
    private final float[] laid = new float[4];

    /** Resolves a box's radii into this painter's scratch and answers it. */
    private Radii radiiOf(ComputedStyle style, float width, float height) {
        return radiiOf(style, width, height, radii);
    }

    /** Resolves a box's radii into {@code into} and answers it. */
    static Radii radiiOf(ComputedStyle style, float width, float height, Radii into) {
        into.rxTL = resolve(style.get(BorderRadiusProperties.TOP_LEFT_X), width);
        into.ryTL = resolve(style.get(BorderRadiusProperties.TOP_LEFT_Y), height);
        into.rxTR = resolve(style.get(BorderRadiusProperties.TOP_RIGHT_X), width);
        into.ryTR = resolve(style.get(BorderRadiusProperties.TOP_RIGHT_Y), height);
        into.rxBR = resolve(style.get(BorderRadiusProperties.BOTTOM_RIGHT_X), width);
        into.ryBR = resolve(style.get(BorderRadiusProperties.BOTTOM_RIGHT_Y), height);
        into.rxBL = resolve(style.get(BorderRadiusProperties.BOTTOM_LEFT_X), width);
        into.ryBL = resolve(style.get(BorderRadiusProperties.BOTTOM_LEFT_Y), height);
        // OVERLAPPING CURVES, CSS Backgrounds 3 section 5.5: where two radii on one side add up past it, EVERY radius is
        // scaled by the one factor that makes them fit.
        float f = fit(1f, width, into.rxTL + into.rxTR);
        f = fit(f, width, into.rxBL + into.rxBR);
        f = fit(f, height, into.ryTL + into.ryBL);
        f = fit(f, height, into.ryTR + into.ryBR);
        if (f < 1f) {
            into.rxTL *= f; into.ryTL *= f; into.rxTR *= f; into.ryTR *= f;
            into.rxBR *= f; into.ryBR *= f; into.rxBL *= f; into.ryBL *= f;
        }
        into.shapeTL = style.get(CornerShapeProperties.TOP_LEFT);
        into.shapeTR = style.get(CornerShapeProperties.TOP_RIGHT);
        into.shapeBR = style.get(CornerShapeProperties.BOTTOM_RIGHT);
        into.shapeBL = style.get(CornerShapeProperties.BOTTOM_LEFT);
        // A square corner has no radius to draw, whatever it was given
        if (into.shapeTL.square()) into.rxTL = into.ryTL = 0f;
        if (into.shapeTR.square()) into.rxTR = into.ryTR = 0f;
        if (into.shapeBR.square()) into.rxBR = into.ryBR = 0f;
        if (into.shapeBL.square()) into.rxBL = into.ryBL = 0f;
        return into;
    }

    /** {@code f} lowered to what fits radii summing to {@code sum} on a side of {@code length}. */
    static float fit(float f, float length, float sum) {
        return sum > 0f && length >= 0f && sum > length ? Math.min(f, length / sum) : f;
    }
}
