package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.property.visual.border.LengthPercent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * CSS's {@code transform}, 2D and 3D, applied on top of whatever layout computed, without disturbing it.
 *
 * <p>Layout-free by construction: Taffy never sees this, so transforming an element cannot reflow its
 * siblings. That is what makes it usable for a zoomable canvas, and it is how LDLib2's node graph zooms
 * a whole subtree — by putting a scale on one container rather than rescaling the window.</p>
 *
 * <h3>Why an ordered list rather than translate/scale/rotate fields</h3>
 * <p>CSS composes transform functions left-to-right as matrix multiplication, so
 * {@code translate(10px) scale(2)} and {@code scale(2) translate(10px)} are different transforms — the
 * first translates by 10 and then scales the already-translated space, the second scales first so the
 * translate lands at 20. A fixed field-per-function decomposition cannot represent that distinction at
 * all. Storing the functions in the order they were written is the only faithful reading, and it is
 * what makes {@code transform:} in a stylesheet mean what an author expects.</p>
 *
 * <h3>Origin</h3>
 * <p>Deliberately NOT stored here. The origin is CSS's {@code transform-origin}, a separate cascading
 * property ({@code transform-origin-x}/{@code -y}), so it can be themed and transitioned on its own.
 * {@link #applyTo} takes it already resolved to pixels.</p>
 *
 * <h3>Known divergences from CSS</h3>
 * <ul>
 *   <li>{@code matrix()} and {@code matrix3d()} are one function kept as sixteen numbers, which blends as a matrix;
 *       one that is flat writes back as {@code matrix()}.</li>
 *   <li>The axis variants <b>collapse</b> into their two-argument form at parse time —
 *       {@code translateX(5px)} becomes {@code translate(5px, 0)}. CSS keeps them distinct so that
 *       interpolation only matches identical function names; collapsing means {@code translateX(10px)}
 *       can smoothly interpolate against {@code translate(20px, 5px)} instead of snapping, which is
 *       strictly the better behaviour and the only place this leans away from the spec on purpose.</li>
 * </ul>
 *
 * <p>Immutable. Build with {@link #IDENTITY} and {@link #then}, or the {@link #scale}/{@link #translate}
 * shorthands; {@link #isIdentity()} is the fast path callers check before doing any matrix work at all.</p>
 */
public final class Transform {

    /** No-op. The default for every element, and the value {@link #isIdentity()} short-circuits on. */
    public static final Transform IDENTITY = new Transform(Collections.emptyList());

    /** Which CSS function an {@link Op} is, and therefore which of its fields carry meaning. */
    public enum Kind {
        /** Uses {@link Op#lx}/{@link Op#ly}. Percentages resolve against the element's own box. */
        TRANSLATE,
        /** Uses {@link Op#fx}/{@link Op#fy} as unitless multipliers. */
        SCALE,
        /** Uses {@link Op#fx} as radians, clockwise. */
        ROTATE,
        /** Uses {@link Op#fx}/{@link Op#fy} as radians of shear along X and Y. */
        SKEW,
        /** Uses {@link Op#fx} as pixels toward the viewer. */
        TRANSLATE_Z,
        /** Uses {@link Op#fx} as a multiplier of depth. */
        SCALE_Z,
        /** About the horizontal axis; {@link Op#fx} radians. */
        ROTATE_X,
        /** About the vertical axis; {@link Op#fx} radians. */
        ROTATE_Y,
        /** About any axis: {@link Op#fx} radians, {@link Op#lx}, {@link Op#ly}, {@link Op#fy} its x, y and z. */
        ROTATE_AXIS,
        /** {@code perspective()}: {@link Op#fx} pixels from the viewer, 0 for {@code none}. */
        PERSPECTIVE,
        /** {@code matrix3d()}: {@link Op#cells}, column by column. */
        MATRIX_3D;

        /** The 2D function this is a form of, or null: what a tool dividing a transform by function files it under. */
        @Nullable
        public Kind family() {
            return switch (this) {
                case TRANSLATE, TRANSLATE_Z -> TRANSLATE;
                case SCALE, SCALE_Z -> SCALE;
                case ROTATE, ROTATE_X, ROTATE_Y, ROTATE_AXIS -> ROTATE;
                case SKEW -> SKEW;
                case PERSPECTIVE, MATRIX_3D -> null;
            };
        }
    }

    /** Which of CSS's three skew functions an {@link Op} was written as; {@link #SKEW} for every other kind. */
    public enum SkewAs {
        SKEW, SKEW_X, SKEW_Y
    }

    /**
     * One CSS transform function. Only the fields its {@link Kind} documents are meaningful; the rest
     * hold the identity value for that slot so {@code equals} stays well-defined.
     */
    public record Op(Kind kind, LengthPercent lx, LengthPercent ly, float fx, float fy, @Nullable List<Float> cells,
                     SkewAs skewAs) {

        public Op(Kind kind, LengthPercent lx, LengthPercent ly, float fx, float fy, @Nullable List<Float> cells) {
            this(kind, lx, ly, fx, fy, cells, SkewAs.SKEW);
        }

        public Op(Kind kind, LengthPercent lx, LengthPercent ly, float fx, float fy) {
            this(kind, lx, ly, fx, fy, null);
        }

        private static Op of(Kind kind, float value) {
            return new Op(kind, LengthPercent.ZERO, LengthPercent.ZERO, value, 0f);
        }

        public static Op translateZ(float pixels) {
            return of(Kind.TRANSLATE_Z, pixels);
        }

        public static Op scaleZ(float z) {
            return of(Kind.SCALE_Z, z);
        }

        public static Op rotateX(float radians) {
            return of(Kind.ROTATE_X, radians);
        }

        public static Op rotateY(float radians) {
            return of(Kind.ROTATE_Y, radians);
        }

        /** {@code rotate3d(x, y, z, angle)}; an axis of no length turns nothing. */
        public static Op rotate3d(float x, float y, float z, float radians) {
            float length = (float) Math.sqrt(x * x + y * y + z * z);
            if (length == 0f) return rotate(0f);
            return new Op(Kind.ROTATE_AXIS, LengthPercent.px(x / length), LengthPercent.px(y / length), radians, z / length);
        }

        /** @param pixels how far the viewer is, or 0 for {@code perspective(none)}; below 1 counts as 1. */
        public static Op perspective(float pixels) {
            return of(Kind.PERSPECTIVE, pixels);
        }

        public static Op matrix3d(List<Float> sixteen) {
            return new Op(Kind.MATRIX_3D, LengthPercent.ZERO, LengthPercent.ZERO, 0f, 0f, List.copyOf(sixteen));
        }

        /**
         * Two {@link #matrix3d}s as {@code animation-composition: accumulate} has them, their parts added; null where
         * either cannot be taken apart.
         */
        public static Op accumulatedMatrix(Op under, Op over) {
            return MatrixBlend.accumulate(under, over);
        }

        /** As {@link #accumulatedMatrix(Op, Op)}, of each list as one matrix. */
        @Nullable
        public static Op accumulatedMatrix(List<Op> under, List<Op> over) {
            return MatrixBlend.accumulate(under, over);
        }

        public static Op translate(LengthPercent x, LengthPercent y) {
            return new Op(Kind.TRANSLATE, x, y, 0f, 0f);
        }

        public static Op scale(float x, float y) {
            return new Op(Kind.SCALE, LengthPercent.ZERO, LengthPercent.ZERO, x, y);
        }

        /** @param radians clockwise, since Y grows downward here. */
        public static Op rotate(float radians) {
            return new Op(Kind.ROTATE, LengthPercent.ZERO, LengthPercent.ZERO, radians, 0f);
        }

        /** {@code skewX()}: {@link #skew} along X alone, which CSS blends only with another {@code skewX()}. */
        public static Op skewX(float radians) {
            return new Op(Kind.SKEW, LengthPercent.ZERO, LengthPercent.ZERO, radians, 0f, null, SkewAs.SKEW_X);
        }

        /** {@code skewY()}, as {@link #skewX} is. */
        public static Op skewY(float radians) {
            return new Op(Kind.SKEW, LengthPercent.ZERO, LengthPercent.ZERO, 0f, radians, null, SkewAs.SKEW_Y);
        }

        /** @param radiansX shear along X; {@code radiansY} along Y. */
        public static Op skew(float radiansX, float radiansY) {
            return new Op(Kind.SKEW, LengthPercent.ZERO, LengthPercent.ZERO, radiansX, radiansY);
        }
    }

    private final List<Op> ops;

    private Transform(List<Op> ops) {
        this.ops = ops;
    }

    /** Wraps an already-ordered function list. The list is defensively copied. */
    /**
     * What an element's style transforms by: {@code translate}, {@code rotate} and {@code scale}, then {@code transform}'s
     * own functions, as CSS applies them. The one composition the box tree and SVG elements both use.
     *
     * <pre>{@code
     * Transform t = Transform.composed(node.computedStyle());      // translate, rotate, scale, then transform
     * t.applyTo(matrix, left, top, width, height, aboutX, aboutY); // about the origin the caller resolved
     * }</pre>
     */
    public static Transform composed(com.crystalgui.style.ComputedStyle style) {
        return composed(style.get(com.crystalgui.style.property.StylePropertyRegistry.TRANSFORM),
                style.get(com.crystalgui.style.property.StylePropertyRegistry.TRANSLATE),
                style.get(com.crystalgui.style.property.StylePropertyRegistry.ROTATE),
                style.get(com.crystalgui.style.property.StylePropertyRegistry.SCALE));
    }

    /** {@code translate}, {@code rotate} and {@code scale}, then {@code all}: CSS's order for the four properties. */
    public static Transform composed(Transform all, Transform translate, Transform rotate, Transform scale) {
        if (translate.isIdentity() && rotate.isIdentity() && scale.isIdentity()) return all;
        List<Op> ops = new ArrayList<>(translate.ops());
        ops.addAll(rotate.ops());
        ops.addAll(scale.ops());
        ops.addAll(all.ops());
        return of(ops);
    }

    public static Transform of(List<Op> ops) {
        if (ops == null || ops.isEmpty()) return IDENTITY;
        return new Transform(Collections.unmodifiableList(new ArrayList<>(ops)));
    }

    public static Transform of(Op... ops) {
        return of(Arrays.asList(ops));
    }

    public static Transform scale(float uniform) {
        return of(Op.scale(uniform, uniform));
    }

    public static Transform scale(float x, float y) {
        return of(Op.scale(x, y));
    }

    public static Transform translate(float x, float y) {
        return of(Op.translate(LengthPercent.px(x), LengthPercent.px(y)));
    }

    /** @param radians clockwise, since Y grows downward here. */
    public static Transform rotate(float radians) {
        return of(Op.rotate(radians));
    }

    /** Appends {@code op} after everything already here — i.e. CSS's left-to-right order. */
    public Transform then(Op op) {
        List<Op> next = new ArrayList<>(ops.size() + 1);
        next.addAll(ops);
        next.add(op);
        return new Transform(Collections.unmodifiableList(next));
    }

    public Transform withTranslate(float x, float y) {
        return then(Op.translate(LengthPercent.px(x), LengthPercent.px(y)));
    }

    public Transform withScale(float x, float y) {
        return then(Op.scale(x, y));
    }

    /** @param radians clockwise, since Y grows downward here. */
    public Transform withRotation(float radians) {
        return then(Op.rotate(radians));
    }

    /** The functions in the order they were written. Unmodifiable. */
    public List<Op> ops() {
        return ops;
    }

    /**
     * True when this transform would change nothing — the check every caller makes before touching a
     * matrix or pushing a pose, so an untransformed tree (which is nearly all of them) pays nothing.
     */
    public boolean isIdentity() {
        return ops.isEmpty();
    }

    /**
     * Post-multiplies this transform into {@code target}, about the given already-resolved origin.
     *
     * <p><b>Single definition, used by both consumers.</b> {@code UIElement} calls this once for the
     * transform chain that hit-testing inverts, and once for the {@code PoseStack} that rendering
     * uses. They must produce the identical matrix or a click would land somewhere other than what
     * the user sees — which is exactly the class of bug that made the root transform authoritative in
     * {@code UIWindow} rather than letting the pose and the cache each derive their own scale.</p>
     *
     * <p>Each JOML call here post-multiplies ({@code M = M · T}), so walking {@link #ops} in order
     * <i>is</i> CSS's left-to-right composition — no reversal, no accumulation buffer.</p>
     *
     * @param x         the element's absolute x, in the space {@code target} is currently in
     * @param y         the element's absolute y
     * @param width     the element's width, for resolving percentage translations
     * @param height    the element's height, likewise
     * @param originPxX {@code transform-origin-x} resolved to pixels, relative to the element's own box
     * @param originPxY {@code transform-origin-y} resolved to pixels
     * @return {@code target}, for chaining
     */
    public Matrix4f applyTo(Matrix4f target, float x, float y, float width, float height,
                            float originPxX, float originPxY) {
        if (ops.isEmpty()) return target;
        float px = x + originPxX;
        float py = y + originPxY;
        target.translate(px, py, 0f);
        for (Op op : ops) {
            switch (op.kind()) {
                case TRANSLATE -> target.translate(op.lx().resolve(width), op.ly().resolve(height), 0f);
                case SCALE -> target.scale(op.fx(), op.fy(), 1f);
                case ROTATE -> target.rotateZ(op.fx());
                case SKEW -> target.mul(shear(op.fx(), op.fy()));
                // CSS's axes are JOML's: x right, y down, z toward the viewer, positive turns the same way
                case TRANSLATE_Z -> target.translate(0f, 0f, op.fx());
                case SCALE_Z -> target.scale(1f, 1f, op.fx());
                case ROTATE_X -> target.rotateX(op.fx());
                case ROTATE_Y -> target.rotateY(op.fx());
                case ROTATE_AXIS -> target.rotate(op.fx(), op.lx().value, op.ly().value, op.fy());
                case PERSPECTIVE -> perspective(target, op.fx());
                case MATRIX_3D -> {
                    float[] cells = new float[16];
                    for (int i = 0; i < 16; i++) cells[i] = op.cells().get(i);
                    target.mul(new Matrix4f().set(cells));
                }
            }
        }
        target.translate(-px, -py, 0f);
        return target;
    }

    /** Post-multiplies the view from {@code distance} pixels away; nothing where it is 0. */
    public static void perspective(Matrix4f target, float distance) {
        if (distance != 0f) target.mul(new Matrix4f().m23(-1f / Math.max(1f, distance)));
    }

    /**
     * CSS's {@code skew(ax, ay)} matrix: {@code [1 tan(ax); tan(ay) 1]}.
     *
     * <p>Written out by hand because JOML has no 2D shear. Note the cross assignment, and that JOML
     * indices are {@code m<column><row>}: {@code ax} — the angle "along X" — goes in {@code m10}, the
     * cell that feeds <b>x</b> from y, so {@code x' = x + tan(ax)·y}. Transposing the two produces a
     * shear that looks plausible and is wrong, which is why there is a test for it.</p>
     */
    private static Matrix4f shear(float radiansX, float radiansY) {
        Matrix4f m = new Matrix4f();
        m.m10((float) Math.tan(radiansX));
        m.m01((float) Math.tan(radiansY));
        return m;
    }

    /** Value equality — the cascade uses it to skip invalidating a whole subtree's matrices when
     * nothing actually changed. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transform other)) return false;
        return ops.equals(other.ops);
    }

    @Override
    public int hashCode() {
        return ops.hashCode();
    }

    /** Whether sixteen numbers move nothing out of the plane, so six of them say it all. */
    private static boolean flat(List<Float> c) {
        return c.get(2) == 0f && c.get(3) == 0f && c.get(6) == 0f && c.get(7) == 0f && c.get(8) == 0f && c.get(9) == 0f
                && c.get(10) == 1f && c.get(11) == 0f && c.get(14) == 0f && c.get(15) == 1f;
    }

    @Override
    public String toString() {
        if (ops.isEmpty()) return "none";
        StringBuilder sb = new StringBuilder();
        for (Op op : ops) {
            if (sb.length() > 0) sb.append(' ');
            switch (op.kind()) {
                case TRANSLATE -> sb.append("translate(").append(op.lx()).append(", ").append(op.ly()).append(')');
                case SCALE -> sb.append("scale(").append(op.fx()).append(", ").append(op.fy()).append(')');
                case ROTATE -> sb.append("rotate(").append(op.fx()).append("rad)");
                case SKEW -> {
                    if (op.skewAs() == SkewAs.SKEW_X) sb.append("skewX(").append(op.fx()).append("rad)");
                    else if (op.skewAs() == SkewAs.SKEW_Y) sb.append("skewY(").append(op.fy()).append("rad)");
                    else sb.append("skew(").append(op.fx()).append("rad, ").append(op.fy()).append("rad)");
                }
                case TRANSLATE_Z -> sb.append("translateZ(").append(op.fx()).append("px)");
                case SCALE_Z -> sb.append("scaleZ(").append(op.fx()).append(')');
                case ROTATE_X -> sb.append("rotateX(").append(op.fx()).append("rad)");
                case ROTATE_Y -> sb.append("rotateY(").append(op.fx()).append("rad)");
                case ROTATE_AXIS -> sb.append("rotate3d(").append(op.lx().value).append(", ").append(op.ly().value)
                        .append(", ").append(op.fy()).append(", ").append(op.fx()).append("rad)");
                case PERSPECTIVE -> sb.append("perspective(").append(op.fx() == 0f ? "none" : op.fx() + "px").append(')');
                case MATRIX_3D -> {
                    boolean flat = flat(op.cells());
                    sb.append(flat ? "matrix(" : "matrix3d(");
                    for (int i = 0, written = 0; i < 16; i++) {
                        // A flat one's six: the x, y and translation of its first, second and last columns
                        if (flat && (i % 4 > 1 || i / 4 == 2)) continue;
                        sb.append(written++ == 0 ? "" : ", ").append(op.cells().get(i));
                    }
                    sb.append(')');
                }
            }
        }
        return sb.toString();
    }
}
